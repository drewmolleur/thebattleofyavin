package View;

import Controller.Main;
import Model.Vader.Vader;
import Model.VaderBlaster.VaderBlaster;
import Model.tieFighter.tieFighter;
import Model.tieFighterBlaster.tieFighterBlaster;

import java.util.ArrayList;
import java.util.Timer;
import java.util.TimerTask;

public class CountDown_tieFighterBlaster {

    Timer timer;

    public CountDown_tieFighterBlaster(int seconds) {
        timer = new Timer();
        timer.schedule(new CountDownTask(), seconds*500);
    }

    class CountDownTask extends TimerTask {
        public void run() {
            Main.runOnGameThread(() -> {
                if (!Main.win.canvas.inBattle()) return;
                for (var enemy : new ArrayList<>(Main.gameData.enemyObjects)) {
                    if (enemy instanceof tieFighter) {
                        Main.gameData.enemyObjects.add(new tieFighterBlaster(0,0, (tieFighter) enemy));
                    }
                }
            });
            timer.cancel();
        }
    }
}
