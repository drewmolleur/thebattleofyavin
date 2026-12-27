package View;

import Controller.Main;

import java.util.Timer;
import java.util.TimerTask;

/** Fades out the cockpit sound over three seconds, once the closing words are on screen. */
public class CountDown_CockpitFade {

    Timer timer;

    public CountDown_CockpitFade(double seconds) {
        timer = new Timer();
        timer.schedule(new CountDownTask(), Math.round(seconds*1000));
    }

    class CountDownTask extends TimerTask {
        public void run() {
            Main.fadeOutSound(Main.xWingNoise, 3000);
            timer.cancel();
        }
    }
}
