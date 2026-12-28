import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.stream.IntStream;

/**
 * Used by make-smooth-footage.sh. Takes RIFE's 60 fps frames, except between
 * two film frames that nothing moves between: a cut, a flash, or a laser bolt
 * that is there for a single frame. RIFE would melt one into the other, so
 * the nearest film frame is used instead.
 *
 * Arguments: film frames folder, RIFE frames folder, output folder, "loop"
 * when the last film frame is a copy of the first or else "once", and any
 * ranges of film frames ("79-101") that RIFE gets wrong in other ways.
 */
public class PickFrames {

    /** Average brightness change (0-255) that can be a cut, if it also stands out from its neighbours. */
    private static final double CUT_BRIGHTNESS = 20;
    private static final double CUT_VS_NEIGHBOURS = 2.5;
    /** Percentage of the picture changing colour that counts as a flash or bolt. */
    private static final double FLASH_AREA = 1.5;
    private static final int FLASH_COLOUR_CHANGE = 50;

    private static final int W = 240, H = 102;

    public static void main(String[] args) throws Exception {
        File[] film = pngs(args[0]);
        File[] rife = pngs(args[1]);
        boolean loop = args[3].equals("loop");
        int steps = film.length - 1;

        int[][][] small = Arrays.stream(film).parallel().map(PickFrames::shrink).toArray(int[][][]::new);
        double[] brightness = new double[steps];
        double[] colour = new double[steps];
        for (int i = 0; i < steps; i++) {
            double sum = 0;
            int changed = 0;
            for (int k = 0; k < W * H; k++) {
                sum += Math.abs(small[i][0][k] - small[i + 1][0][k]);
                if (Math.abs(small[i][1][k] - small[i + 1][1][k]) + Math.abs(small[i][2][k] - small[i + 1][2][k]) > FLASH_COLOUR_CHANGE) {
                    changed++;
                }
            }
            brightness[i] = sum / (W * H);
            colour[i] = 100.0 * changed / (W * H);
        }

        boolean[] keepFilm = new boolean[steps];
        StringBuilder kept = new StringBuilder();
        for (int i = 0; i < steps; i++) {
            double[] near = IntStream.rangeClosed(Math.max(0, i - 4), Math.min(steps - 1, i + 4)).mapToDouble(j -> brightness[j]).sorted().toArray();
            boolean cut = brightness[i] > CUT_BRIGHTNESS && brightness[i] > CUT_VS_NEIGHBOURS * near[near.length / 2];
            keepFilm[i] = cut || colour[i] > FLASH_AREA || inRange(i, args);
            if (keepFilm[i]) {
                kept.append(' ').append(i);
            }
        }

        int written = 0, fromFilm = 0;
        for (int j = 0; j < rife.length; j++) {
            double position = (double) j * film.length / rife.length; // in film frames
            int i = (int) position;
            if (loop && i >= steps) {
                break; // the copy of the first frame: the clip starts over here
            }
            File source = rife[j];
            if (i < steps && keepFilm[i]) {
                source = film[position - i < 0.5 ? i : i + 1];
                fromFilm++;
            }
            Files.createLink(new File(args[2], String.format("%08d.png", ++written)).toPath(), source.toPath());
        }
        System.out.println("  " + written + " frames, " + fromFilm + " straight from the film; film steps kept:" + kept);
    }

    private static boolean inRange(int frame, String[] args) {
        for (int a = 4; a < args.length; a++) {
            String[] range = args[a].split("-");
            if (frame >= Integer.parseInt(range[0]) && frame <= Integer.parseInt(range[1])) {
                return true;
            }
        }
        return false;
    }

    private static File[] pngs(String folder) {
        File[] files = new File(folder).listFiles((dir, name) -> name.endsWith(".png"));
        Arrays.sort(files);
        return files;
    }

    /** Brightness, red minus green, and blue minus green of a small version of the picture. */
    private static int[][] shrink(File file) {
        BufferedImage image;
        try {
            image = ImageIO.read(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        int blockW = image.getWidth() / W, blockH = image.getHeight() / H;
        int[][] out = new int[3][W * H];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int r = 0, g = 0, b = 0, count = 0;
                for (int dy = 0; dy < blockH; dy += 2) {
                    for (int dx = 0; dx < blockW; dx += 2) {
                        int rgb = image.getRGB(x * blockW + dx, y * blockH + dy);
                        r += rgb >> 16 & 255;
                        g += rgb >> 8 & 255;
                        b += rgb & 255;
                        count++;
                    }
                }
                int k = y * W + x;
                out[0][k] = (3 * r + 6 * g + b) / (10 * count);
                out[1][k] = (r - g) / count;
                out[2][k] = (b - g) / count;
            }
        }
        return out;
    }
}
