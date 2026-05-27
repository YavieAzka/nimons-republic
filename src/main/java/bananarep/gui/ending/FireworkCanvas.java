package bananarep.gui.ending;

import bananarep.gui.animation.FireworkBurst;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Full-screen transparent Canvas for fireworks ending screen.
 */
public class FireworkCanvas extends Canvas {

    private final List<FireworkBurst> bursts = new ArrayList<>();

    private long lastNano  = -1;
    private int  frameCount = 0;

    private static final int LAUNCH_INTERVAL = 15; // frame antar launch baru (lebih cepat)

    public FireworkCanvas(double w, double h) {
        super(w, h);
        setMouseTransparent(true);

        // Launch some bursts immediately
        for (int i = 0; i < 4; i++) spawnBurst();
    }

    /**
     * Called every frame from EndingScreen.tick(long now).
     * @param now nanoseconds from AnimationTimer
     */
    public void tick(long now) {
        // Calculate delta time
        double delta = 0;
        if (lastNano > 0) {
            delta = (now - lastNano) / 1_000_000_000.0;
            // Clamp delta
            if (delta > 0.1) delta = 0.1;
        }
        lastNano = now;

        frameCount++;
        if (frameCount % LAUNCH_INTERVAL == 0) spawnBurst();

        GraphicsContext gc = getGraphicsContext2D();
        gc.clearRect(0, 0, getWidth(), getHeight());

        // Update and render all bursts
        double finalDelta = delta;
        bursts.removeIf(b -> !b.update(finalDelta));
        bursts.forEach(b -> b.draw(gc));
    }

    private void spawnBurst() {
        bursts.add(new FireworkBurst(getWidth(), getHeight()));
    }

    public void clear() {
        getGraphicsContext2D().clearRect(0, 0, getWidth(), getHeight());
        bursts.clear();
        frameCount = 0;
        lastNano   = -1;
    }
}
