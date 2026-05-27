package bananarep.gui.mainmenu;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.Random;

/**
 * A single drifting cloud on the main menu background.
 * Drawn onto the cloud Canvas every frame.
 */
public class CloudParticle {

    double x, y;
    double speed;
    double width, height;
    double opacity;

    private CloudParticle() {}

    /** Create a cloud with a random starting x (preloaded = can start anywhere). */
    public static CloudParticle random(int sceneW, int sceneH, Random rng, boolean preloaded) {
        CloudParticle c = new CloudParticle();
        c.width   = 80 + rng.nextDouble() * 140;
        c.height  = c.width * 0.35;
        c.speed   = 18 + rng.nextDouble() * 20; // pixels per second
        c.opacity = 0.65 + rng.nextDouble() * 0.2;
        c.y       = rng.nextDouble() * sceneH * 0.4;
        c.x       = preloaded ? (rng.nextDouble() * sceneW) : -c.width - 10;
        return c;
    }

    /**
     * Move cloud rightward; wrap to left edge when off-screen.
     * @param sceneW scene width in pixels
     */
    public void update(int sceneW) {
        // We track time via AnimationTimer ticks (~60/s) so approximate delta = 1/60s
        x += speed / 60.0;
        if (x > sceneW + width + 20) {
            x = -width - 20;
        }
    }

    public void draw(GraphicsContext gc) {
        gc.save();
        gc.setGlobalAlpha(opacity);
        gc.setFill(Color.rgb(255, 255, 255, 0.85));

        // Main body
        gc.fillRoundRect(x, y, width, height, height, height);

        // Puffy bumps on top
        double bumpW = width * 0.38, bumpH = bumpW;
        gc.fillOval(x + width * 0.15, y - bumpH * 0.55, bumpW, bumpH);
        gc.fillOval(x + width * 0.45, y - bumpH * 0.4, bumpW * 0.8, bumpH * 0.8);

        gc.restore();
    }
}
