package View;

import Controller.Main;
import Model.Vader.Vader;
import Model.VaderBlaster.VaderBlaster;

import java.util.ArrayList;
import java.util.Timer;
import java.util.TimerTask;

public class CountDown_VaderBlaster {

    Timer timer;

    public CountDown_VaderBlaster(int seconds) {
        timer = new Timer();
        timer.schedule(new CountDownTask(), seconds*500);
    }

    class CountDownTask extends TimerTask {
        public void run() {
            Main.runOnGameThread(() -> {
                if (!Main.win.canvas.inBattle()) return;
                for (var enemy : new ArrayList<>(Main.gameData.enemyObjects)) {
                    if (enemy instanceof Vader) {
                        Main.gameData.enemyObjects.add(new VaderBlaster(0,0, (Vader) enemy));
                    }
                }
            });
            timer.cancel();
        }
    }
}
