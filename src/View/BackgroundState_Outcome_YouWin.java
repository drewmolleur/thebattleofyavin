package View;

import Controller.Main;

import java.awt.*;

public class BackgroundState_Outcome_YouWin implements BackgroundState {

    AnimatedImage image = AnimatedImage.loadCutscene(getClass().getResource("youWin.gif"));

    public BackgroundState_Outcome_YouWin() {
        new CountDown_CockpitFade(13.2); // when "YOU WIN" is fully shown
    }

    @Override
    public void render(Graphics2D g2) {
        image.draw(g2, 0, 0);
    }

    @Override
    public void goNext(MyCanvas canvas) {
        Main.fadeOutSound(Main.theMission, 1000); // it is longer than this scene
        canvas.backgroundState = new BackgroundState_StartMenu_Dashboard();
    }
}
