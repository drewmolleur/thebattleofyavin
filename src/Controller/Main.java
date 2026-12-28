package Controller;

import Model.*;
import Model.Vader.Vader;
import Model.tieFighter.tieFighter;
import View.CountDown;
import View.GameFonts;
import View.MyCanvas;
import View.MyWindow;
import javax.sound.sampled.*;
import javax.swing.*;
import java.awt.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {

    public static MyWindow win;
    public static GameData gameData;
    public static PlayerInputEventQueue playerInputEventQueue;
    public static Clip themeSong, backUp, onStart, r2, theMission, offenseDone, tieFighterDone, xWingMissile, xWingNoise, vaderNoise, startButtonNoise, tieFighterBlaster, repair;
    public static boolean running = false;
    public static int INDEX_MOUSE_POINTER = 0;
    public static int INDEX_SHOOTER = 1;
    // Frames drawn per second; set from the screen at startup. Override with -Dyavin.fps=<rate>.
    public static int FPS = Integer.getInteger("yavin.fps", 60);
    // Movement in this game is defined per update (pixels per step), so the
    // update rate *is* the game speed. Rendering stays at FPS regardless.
    // Override with -Dyavin.speed=<updates per second>.
    public static int UPDATES_PER_SECOND = Integer.getInteger("yavin.speed", 30);
    private static final long launchedAt = System.currentTimeMillis();
    public static int lightSaber = 6;

    public static void main(String[] args) {
        final long launched = launchedAt;

        // INITIALIZE AUDIO ELEMENTS
        try {
            onStart = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("onStart.wav" ));
            onStart.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            backUp = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("backUp.wav" ));
            backUp.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            themeSong = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("themeSong.wav" ));
            themeSong.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            r2 = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("r2.wav" ));
            r2.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            theMission = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("theMission.wav" ));
            theMission.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            offenseDone = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("offenseDone.wav" ));
            offenseDone.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            tieFighterDone = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("tieFighterDone.wav" ));
            tieFighterDone.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            xWingMissile = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("xWingMissile.wav" ));
            xWingMissile.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            xWingNoise = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("xWingNoise.wav" ));
            xWingNoise.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            vaderNoise = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("vaderNoise.wav" ));
            vaderNoise.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            startButtonNoise = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("startButtonNoise.wav" ));
            startButtonNoise.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            tieFighterBlaster = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("tieFighterBlaster.wav" ));
            tieFighterBlaster.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        try {
            repair = AudioSystem.getClip();
            AudioInputStream inputStream = AudioSystem.getAudioInputStream(
                    Main.class.getResourceAsStream("repair.wav" ));
            repair.open(inputStream);
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }

        System.out.println("startup: sounds loaded after " + (System.currentTimeMillis() - launched) + " ms");

        // INITIALIZE GAME WINDOW
        win = new MyWindow();
        win.init();
        win.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        win.setResizable(false);
        win.setVisible(true);
        matchScreenRefreshRate();
        System.out.println("startup: window shown after " + (System.currentTimeMillis() - launched) + " ms");
        new CountDown(3);
        gameData = new GameData();
        playerInputEventQueue = new PlayerInputEventQueue();
        onStart.start();
        System.out.println("startup: intro sound started after " + (System.currentTimeMillis() - launched) + " ms");
        startScreen();
        initGame();
        gameLoop();
    }

    static void startScreen(){
        System.out.println("\n STAR WARS: The Battle Of Yavin \n Drew Molleur    |    Fall 2019");
        Font font = GameFonts.title(40);
        gameData.friendObjects.add(new Text("OBJECT ORIENTED SOFTWARE DESIGN & CONSTRUCTION - DR.SUNG - FALL 2019", 150, 775, Color.WHITE, font));
        boolean firstFrame = true;
        while (!running) {
            runGameThreadTasks();
            Main.win.canvas.render();
            if (firstFrame) {
                System.out.println("startup: first frame drawn after " + (System.currentTimeMillis() - launchedAt) + " ms");
                firstFrame = false;
            }
            sleepUntilNextFrame();
        }
    }

    public static void initGame() {
        gameData.clear();
        gameData.fixedObjects.add(new MousePointer(0, 0));
        int x = MyCanvas.GAME_WIDTH / 2;
        int y = MyCanvas.GAME_HEIGHT - 100;
        gameData.fixedObjects.add(new Shooter(x, y));
        addTieFighterWithListener(100,100);
        addTieFighterWithListener(1200,200);
        addTieFighterWithListener(500,300);
        addTieFighterWithListener(900,400);
        addTieFighterWithListener(200,500);
        addTieFighterWithListener(300,600);
    }

    public static void addTieFighterWithListener(final float x, final float y) {
        var tieFighter = new tieFighter(x,y);
        gameData.enemyObjects.add(tieFighter);
    }

    public static void addVaderWithListener(final float x, final float y) {
        var vader = new Vader(x,y);
        gameData.enemyObjects.add(vader);
    }

    static void gameLoop() {
        running = true;
        long updateInterval = 1_000_000_000L / UPDATES_PER_SECOND;
        long nextUpdate = System.nanoTime();
        while (running) {
            long startTime = System.currentTimeMillis();
            long now = System.nanoTime();
            if (now - nextUpdate > 5 * updateInterval) {
                nextUpdate = now; // stalled (e.g. loading a scene): don't try to catch up
            }
            runGameThreadTasks();
            String stateBefore = win.canvas.backgroundState.getClass().getSimpleName();
            while (now >= nextUpdate) {
                playerInputEventQueue.processInputEvents();
                processCollisions();
                gameData.update();
                nextUpdate += updateInterval;
            }
            long updateMillis = System.currentTimeMillis() - startTime;
            if (updateMillis > 150) {
                View.FrameStats.stall("game update took " + updateMillis + " ms in " + stateBefore
                        + " (now " + win.canvas.backgroundState.getClass().getSimpleName() + ")");
            }
            // Draw the figures part-way between the last update and the next one.
            long lastUpdate = nextUpdate - updateInterval;
            float alpha = Math.max(0f, Math.min(1f, (System.nanoTime() - lastUpdate) / (float) updateInterval));
            gameData.interpolatePositions(alpha);
            try {
                win.canvas.render();
            } finally {
                gameData.restorePositions();
            }
            sleepUntilNextFrame();
        }
    }

    private static final ConcurrentLinkedQueue<Runnable> gameThreadTasks = new ConcurrentLinkedQueue<>();

    /**
     * Runs a task on the game thread before the next frame. The countdowns fire
     * on their own threads; changing scenes or adding figures from there could
     * collide with the game thread updating or drawing the same figures.
     */
    public static void runOnGameThread(Runnable task) {
        gameThreadTasks.add(task);
    }

    private static void runGameThreadTasks() {
        Runnable task;
        while ((task = gameThreadTasks.poll()) != null) {
            try {
                task.run();
            } catch (RuntimeException e) {
                e.printStackTrace(); // e.g. a shot from a fighter that is already gone
            }
        }
    }

    private static final ExecutorService soundThread = Executors.newSingleThreadExecutor(task -> {
        Thread t = new Thread(task, "sound-effects");
        t.setDaemon(true);
        return t;
    });

    /**
     * Plays a sound effect from its beginning. Clip.start() alone carries on
     * from where the clip last stopped, so a finished clip stays silent. Done
     * off the game thread because stopping a clip can take a moment.
     */
    public static void playSound(Clip clip) {
        soundThread.execute(() -> {
            clip.stop();
            clip.setFramePosition(0);
            clip.start();
        });
    }

    /** Fades a playing sound to silence over the given time, then stops it. */
    public static void fadeOutSound(Clip clip, int millis) {
        // Its own thread: on the sound thread, it would hold up other effects.
        Thread fade = new Thread(() -> {
            if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                clip.stop();
                return;
            }
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float normal = gain.getValue();
            long start = System.nanoTime();
            double left; // share of the loudness left, 1 down to 0
            try {
                while (clip.isRunning() && (left = 1 - (System.nanoTime() - start) / (millis * 1e6)) > 0) {
                    gain.setValue(Math.max(gain.getMinimum(), normal + (float) (20 * Math.log10(left))));
                    Thread.sleep(15);
                }
            } catch (InterruptedException e) {
                // stop right away
            }
            clip.stop();
            gain.setValue(normal);
        }, "sound-fade");
        fade.setDaemon(true);
        fade.start();
    }

    private static long nextFrameNanos = System.nanoTime();

    /**
     * Waits until the next frame is due. Frames are due at fixed times, so a
     * late wake-up does not push back the ones after it. Thread.sleep can
     * overshoot by a millisecond or so; the last stretch is a busy wait.
     */
    static void sleepUntilNextFrame() {
        long now = System.nanoTime();
        nextFrameNanos += 1_000_000_000L / FPS;
        if (nextFrameNanos < now) {
            nextFrameNanos = now; // running late: don't rush the following frames
            return;
        }
        long sleepMillis = (nextFrameNanos - now) / 1_000_000L - 2;
        try {
            if (sleepMillis > 0) Thread.sleep(sleepMillis);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        while (System.nanoTime() < nextFrameNanos) {
            Thread.onSpinWait();
        }
    }

    /** Draws at the screen's refresh rate, within 60 to 120 frames per second. */
    static void matchScreenRefreshRate() {
        if (Integer.getInteger("yavin.fps") == null) {
            int refreshRate = win.getGraphicsConfiguration().getDevice().getDisplayMode().getRefreshRate();
            FPS = Math.max(60, Math.min(120, refreshRate));
        }
        System.out.println("startup: drawing " + FPS + " frames per second");
    }

    static void processCollisions() {
        if (!win.canvas.inBattle()) {
            return; // no damage while a cutscene is playing
        }
        var shooter = (Shooter) Main.gameData.fixedObjects.get(Main.INDEX_SHOOTER);
        for (var enemy : Main.gameData.enemyObjects) {
            if (shooter.collideWith(enemy)) {
                ++shooter.hitCount;
                --lightSaber;
                ++enemy.hitCount;
            }
        }
        for (var friend : Main.gameData.friendObjects) {
            for (var enemy : Main.gameData.enemyObjects) {
                if (friend.collideWith(enemy)) {
                    ++friend.hitCount;
                    ++enemy.hitCount;
                }
            }
        }
    }
}

