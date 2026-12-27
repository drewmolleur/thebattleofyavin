package View;

import Controller.Main;

import java.util.Timer;
import java.util.TimerTask;

public class CountDown {

    Timer timer;

    public CountDown(double seconds) {
        timer = new Timer();
        timer.schedule(new CountDownTask(), Math.round(seconds*1000));
    }

    class CountDownTask extends TimerTask {
        public void run() {
            //System.out.println("Countdown Initiated");
            Main.runOnGameThread(() -> Main.win.canvas.backgroundState.goNext(Main.win.canvas));
            timer.cancel();
        }
    }
}
