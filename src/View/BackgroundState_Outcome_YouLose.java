package View;

import java.awt.*;

public class BackgroundState_Outcome_YouLose implements BackgroundState {

    AnimatedImage image = AnimatedImage.loadCutscene(getClass().getResource("youLose.gif"));

    public BackgroundState_Outcome_YouLose() {
        new CountDown_CockpitFade(4.15 / AnimatedImage.CUTSCENE_SPEED); // when "YOU LOSE" is fully shown
    }

    @Override
    public void render(Graphics2D g2) {
        image.draw(g2, 0, 0);
    }

    @Override
    public void goNext(MyCanvas canvas) {
        canvas.backgroundState = new BackgroundState_StartMenu_Dashboard();
    }
}
