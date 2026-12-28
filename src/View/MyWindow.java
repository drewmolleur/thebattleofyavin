package View;

import Controller.KeyEventListener;
import Controller.Main;
import Controller.MouseEventListener;

import javax.swing.*;
import java.awt.*;

import static Controller.Main.*;

public class MyWindow extends JFrame {

    public MyCanvas canvas;
    public static JButton startButton, helpButton, quitButton, repairButton, backUpButton, useTheForceButton;

    public void init() {

        // INITIALIZE GAME WINDOW
        canvas = new MyCanvas();
        setTitle("STAR WARS: The Battle Of Yavin");
        // If Swing or the OS ever shows the bare window between paints, show black, not white.
        setBackground(Color.BLACK);
        var cp = getContentPane();
        cp.setBackground(Color.BLACK);
        MouseEventListener listener = new MouseEventListener();
        KeyEventListener keyEventListener = new KeyEventListener();
        canvas.addMouseListener(listener);
        canvas.addMouseMotionListener(listener);
        canvas.addKeyListener(keyEventListener);
        canvas.setFocusable(true);
        cp.add(BorderLayout.CENTER, canvas);

        // INITIALIZE BUTTONS
        helpButton = new JButton("PREPARE FOR MISSION");
        helpButton.setPreferredSize(new Dimension(260, 50));
        helpButton.setEnabled(false);
        startButton = new JButton("START GAME");
        startButton.setPreferredSize(new Dimension(260, 50));
        startButton.setEnabled(false);
        quitButton = new JButton("QUIT GAME");
        quitButton.setPreferredSize(new Dimension(260, 50));
        quitButton.setEnabled(false);
        repairButton = new JButton("REPAIR X-WING");
        repairButton.setPreferredSize(new Dimension(260, 50));
        repairButton.setVisible(false);
        backUpButton = new JButton("REQUEST BACK-UP");
        backUpButton.setPreferredSize(new Dimension(260, 50));
        backUpButton.setVisible(false);
        useTheForceButton = new JButton("USE THE [BRUTE] FORCE");
        useTheForceButton.setPreferredSize(new Dimension(260, 50));
        useTheForceButton.setVisible(false);
        for (JButton button : new JButton[]{helpButton, startButton, quitButton, repairButton, backUpButton, useTheForceButton}) {
            button.setFont(GameFonts.button(13));
        }
        JPanel buttonPanel = new JPanel();
        buttonPanel.setFocusable(false);
        buttonPanel.setBackground(Color.darkGray);
        buttonPanel.add(helpButton);
        buttonPanel.add(startButton);
        buttonPanel.add(quitButton);
        buttonPanel.add(repairButton);
        buttonPanel.add(backUpButton);
        buttonPanel.add(useTheForceButton);
        cp.add(BorderLayout.SOUTH, buttonPanel);

        // SIZE THE WINDOW TO THE SCREEN
        // The canvas wants its full 1920x816. On a smaller screen shrink it,
        // keeping the aspect ratio, so nothing is cut off; the canvas scales
        // the game image to fit and converts mouse positions back.
        pack();
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int extraWidth = getWidth() - canvas.getWidth();      // window borders
        int extraHeight = getHeight() - canvas.getHeight();   // title bar + button panel
        double scale = Math.min(1.0, Math.min(
                (screen.width - extraWidth) / (double) MyCanvas.GAME_WIDTH,
                (screen.height - extraHeight) / (double) MyCanvas.GAME_HEIGHT));
        canvas.setPreferredSize(new Dimension(
                (int) Math.floor(MyCanvas.GAME_WIDTH * scale),
                (int) Math.floor(MyCanvas.GAME_HEIGHT * scale)));
        pack();
        setLocation(screen.x + (screen.width - getWidth()) / 2, screen.y + (screen.height - getHeight()) / 2);

        // BUTTON FUNCTIONALITY
        startButton.addActionListener(e -> {
            System.out.println( System.lineSeparator() +
                    "Stage One: OFFENSE" +  System.lineSeparator() +
                    "Destroy all tie fighters in under 20 seconds to advance to the next stage." );
            if (!Main.running) {
                Main.running = true;
                onStart.stop();
                xWingNoise.start();
                startButtonNoise.start();
                themeSong.start();
                canvas.requestFocus();
                startButton.setVisible(true);
                startButton.setEnabled(false);
                helpButton.setVisible(true);
                helpButton.setEnabled(false);
                repairButton.setVisible(true);
                repairButton.setEnabled(false);
                backUpButton.setVisible(true);
                backUpButton.setEnabled(false);
                useTheForceButton.setVisible(true);
                useTheForceButton.setEnabled(false);
                canvas.backgroundState.goNext(canvas);
                new CountDown(16.1); // CHANGE BACKGROUND STATE when begin.gif ends
            }
        });
        helpButton.addActionListener(e -> {
            if (!Main.running) {
                System.out.println( System.lineSeparator() +
                                "Stage One: OFFENSE" +  System.lineSeparator() +
                                "Destroy the Tie Fighters" + System.lineSeparator() + System.lineSeparator() +
                                "Stage Two: DEFENSE" + System.lineSeparator() +
                                "Evade Darth Vader" + System.lineSeparator() + System.lineSeparator() +
                                "Stage Three: THE MISSION" + System.lineSeparator() +
                                "Destroy the Death Star");
                Main.r2.start();
                startButton.requestFocusInWindow();
                helpButton.setEnabled(false);
                startButton.setEnabled(true);
                canvas.backgroundState = new BackgroundState_StartMenu_Help();
            }
        });
        quitButton.addActionListener(e -> {
            if (!Main.running) {
                System.exit(0);
            } else System.exit(0);
        });
        repairButton.addActionListener(e -> {
            if (Main.running && canvas.inBattle()) {
                repairButton.setEnabled(false);
                Main.playSound(Main.repair);
                canvas.backgroundState = new BackgroundState_2dGameplay_Repair(canvas.backgroundState);
                new CountDown(6); // when repair.gif ends
                lightSaber=6;
            }
        });
        backUpButton.addActionListener(e -> {
            // Can also light up during a repair; it works once that is over.
            if (Main.running && canvas.backgroundState instanceof BackgroundState_2dGameplay_Defense) {
                Main.backUp.start();
                canvas.backgroundState.goNext(canvas);
                new CountDown(13.2); // when backUp.gif ends
                new CountDown_DisableButton(15);
                backUpButton.setEnabled(false);
                repairButton.setEnabled(false);
            }
        });
        useTheForceButton.addActionListener(e -> {
            if (Main.running) {
                Main.theMission.start();
                System.out.println("YOU WIN! Remember: The Force Will Be With You... Always!");
                new CountDown(19); // when youWin.gif ends
                new CountDown_ShowButtons(19);
                CountDown_DisableButton.timer.cancel();
                CountDown_UseTheForce.timer.cancel();
                canvas.backgroundState.goNext(canvas);
                useTheForceButton.setEnabled(false);
                quitButton.setVisible(true);
                quitButton.setEnabled(true);
                startButton.setVisible(false);
                startButton.setEnabled(false);
                helpButton.setVisible(false);
                helpButton.setEnabled(false);
                repairButton.setVisible(false);
                repairButton.setEnabled(false);
                backUpButton.setVisible(false);
                backUpButton.setEnabled(false);
                useTheForceButton.setVisible(false);
                useTheForceButton.setEnabled(false);
            }
        });
    }
}