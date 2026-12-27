package View;

import Controller.Main;

import java.awt.*;

public class BackgroundState_Transition_BackUp implements BackgroundState {

    AnimatedImage image = AnimatedImage.loadCutscene(getClass().getResource("backUp.gif"));

    @Override
    public void render(Graphics2D g2) {
        image.draw(g2, 0, 0);
    }

    @Override
    public void goNext(MyCanvas canvas) {
        Main.fadeOutSound(Main.backUp, 1000); // it is longer than this scene
        canvas.backgroundState = new BackgroundState_3dGameplay_UseTheForce();
    }
}
