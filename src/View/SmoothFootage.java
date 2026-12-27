package View;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Plays the 60 fps footage made by tools/make-smooth-footage.sh: a file of
 * JPEG images one after another. Frames are decoded ahead of time on
 * background threads into a small set of reused images.
 *
 * {@link #draw} must always be called from the same thread (the game thread).
 */
final class SmoothFootage {

    private static final int FILE_FPS = 60;
    /** Frames decoded ahead: 0.4 seconds, to ride out moments when the Mac is busy. */
    private static final int BUFFERS = 24;
    /** Stop reading when nobody has drawn the footage for this long. */
    private static final long IDLE_STOP_NANOS = 2_000_000_000L;

    private static final ExecutorService DECODERS = Executors.newFixedThreadPool(3, task -> {
        Thread t = new Thread(task, "footage-decoder");
        t.setDaemon(true);
        return t;
    });
    private static final ThreadLocal<ImageReader> JPEG = ThreadLocal.withInitial(
            () -> ImageIO.getImageReadersByFormatName("jpeg").next());

    /** Marks the end of footage that does not loop. */
    private static final Future<BufferedImage> END = java.util.concurrent.CompletableFuture.completedFuture(null);

    private final URL location;
    private final boolean loops;
    private final long frameNanos;
    private InputStream in;

    private final BlockingQueue<BufferedImage> free = new ArrayBlockingQueue<>(BUFFERS);
    private final BlockingQueue<Future<BufferedImage>> decoded = new ArrayBlockingQueue<>(BUFFERS + 1);
    private volatile boolean reachedEnd;
    private int buffersMade; // used only by the reader thread
    private Thread reader;
    private volatile long lastDrawNanos = System.nanoTime();

    // Used only by the drawing thread.
    private BufferedImage current;
    private long nextFrameDue;

    /** Returns a player for the footage, or null if the file does not exist. */
    static SmoothFootage open(URL gif, boolean loops, double speed) {
        try {
            URL location = new URL(gif.toString().replaceAll("\\.gif$", ".mjpg"));
            return new SmoothFootage(location, location.openStream(), loops, speed);
        } catch (IOException e) {
            return null;
        }
    }

    private SmoothFootage(URL location, InputStream in, boolean loops, double speed) {
        this.location = location;
        this.in = new BufferedInputStream(in, 1 << 16);
        this.loops = loops;
        // The files were made at half the GIFs' stored speed.
        this.frameNanos = Math.round(1e9 / FILE_FPS * 0.5 / speed);
        ensureReading();
    }

    void draw(Graphics2D g2, int x, int y) {
        long now = System.nanoTime();
        lastDrawNanos = now;
        ensureReading();
        if (current == null) {
            // First draw: the opening frame is at most a few milliseconds away.
            advance(true);
            nextFrameDue = now + frameNanos;
        }
        // When decoding falls behind, this skips frames to get back on time.
        // The footage must keep its speed: scenes are timed to its length.
        while (now >= nextFrameDue && advance(false)) {
            nextFrameDue += frameNanos;
        }
        if (now - nextFrameDue > 1_000_000_000L) {
            nextFrameDue = now; // not drawn for a while: carry on from here
        }
        if (current != null) {
            g2.drawImage(current, x, y, null);
        }
    }

    /** Moves on to the next decoded frame. Returns false if there is none yet. */
    private boolean advance(boolean wait) {
        try {
            Future<BufferedImage> next = wait ? decoded.poll(2, TimeUnit.SECONDS) : decoded.peek();
            if (next == null || next == END || (!wait && !next.isDone())) {
                return false;
            }
            if (!wait) {
                decoded.remove();
            }
            BufferedImage image = next.get();
            if (current != null) {
                free.add(current);
            }
            current = image;
            FrameStats.backgroundFrameDone();
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException e) {
            System.err.println("SmoothFootage: bad frame in " + location + ": " + e.getCause());
            return false;
        }
    }

    private synchronized void ensureReading() {
        if (reachedEnd || (reader != null && reader.isAlive())) {
            return;
        }
        reader = new Thread(this::read, "footage-reader");
        reader.setDaemon(true);
        reader.start();
    }

    private void read() {
        try {
            while (true) {
                BufferedImage target = nextBuffer();
                if (target == null) {
                    if (System.nanoTime() - lastDrawNanos > IDLE_STOP_NANOS) {
                        return; // the scene moved on; draw() starts us again
                    }
                    continue;
                }
                byte[] jpeg = nextJpeg();
                if (jpeg == null && loops) {
                    in.close();
                    in = new BufferedInputStream(location.openStream(), 1 << 16);
                    jpeg = nextJpeg();
                }
                if (jpeg == null) {
                    reachedEnd = true;
                    in.close();
                    decoded.put(END);
                    return;
                }
                byte[] data = jpeg;
                decoded.put(DECODERS.submit(() -> decode(data, target)));
            }
        } catch (IOException e) {
            System.err.println("SmoothFootage: cannot read " + location + ": " + e.getMessage());
            reachedEnd = true;
        } catch (InterruptedException e) {
            // stopping
        }
    }

    /** An image to decode into: a new one until all are made, then one that has been shown. */
    private BufferedImage nextBuffer() throws InterruptedException {
        BufferedImage image = free.poll();
        if (image == null && buffersMade < BUFFERS) {
            buffersMade++;
            return new BufferedImage(MyCanvas.GAME_WIDTH, MyCanvas.GAME_HEIGHT, BufferedImage.TYPE_3BYTE_BGR);
        }
        return image != null ? image : free.poll(500, TimeUnit.MILLISECONDS);
    }

    private static BufferedImage decode(byte[] jpeg, BufferedImage target) throws IOException {
        ImageReader r = JPEG.get();
        r.setInput(new MemoryCacheImageInputStream(new ByteArrayInputStream(jpeg)), true, true);
        ImageReadParam param = r.getDefaultReadParam();
        param.setDestination(target);
        return r.read(0, param);
    }

    /** Reads up to and including the next end-of-image marker (FF D9); null at the end of the file. */
    private byte[] nextJpeg() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(1 << 18);
        int previous = 0;
        int b;
        while ((b = in.read()) >= 0) {
            out.write(b);
            if (previous == 0xFF && b == 0xD9) {
                return out.toByteArray();
            }
            previous = b;
        }
        return null;
    }
}
