package bananarep.gui.base;

import javafx.animation.AnimationTimer;
import javafx.scene.Parent;

public abstract class AnimatedScreen extends BaseScreen {
    private AnimationTimer timer;

    public AnimatedScreen(Parent root) {
        super(root);
        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                tick(now);
            }
        };
    }

    public void start() {
        timer.start();
    }

    public void stop() {
        timer.stop();
    }

    protected abstract void tick(long now);
}
