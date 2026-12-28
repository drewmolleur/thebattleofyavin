package View;

import Controller.Main;

import java.awt.*;

import static View.MyWindow.repairButton;

public class BackgroundState_2dGameplay_Repair implements BackgroundState {

    AnimatedImage image = AnimatedImage.loadCutscene(getClass().getResource("repair.gif"));

    private final BackgroundState stage;

    /** @param stage the stage to go back to after the repair */
    public BackgroundState_2dGameplay_Repair(BackgroundState stage) {
        this.stage = stage;
    }

    @Override
    public void render(Graphics2D g2) {
        image.draw(g2, 0, 0);
    }

    @Override
    public void goNext(MyCanvas canvas) {
        Main.fadeOutSound(Main.repair, 1000); // it is longer than this scene
        repairButton.setEnabled(false);
        canvas.backgroundState = stage;
    }
}
