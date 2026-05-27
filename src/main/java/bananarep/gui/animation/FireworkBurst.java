package bananarep.gui.animation;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.WritableImage;
import javafx.scene.media.AudioClip;
import javafx.scene.paint.Color;

/**
 * Firework burst using procedural particles.
 */
public class FireworkBurst {

    private static final String ROCKET_SHEET = "/assets/fireworks/Rocket_Blue.png-sheet.png";
    private static final String EXPLOSION_SOUND_PATH = "/assets/sounds/Firework.wav";
    private static final AudioClip EXPLOSION_SOUND;
    private static final Random RNG = new Random();

    static {
        AudioClip sound = null;
        try {
            // Log JavaFX Media status
            System.out.println("[FireworkBurst] Checking audio system...");
            
            var resource = FireworkBurst.class.getResource(EXPLOSION_SOUND_PATH);
            if (resource != null) {
                String url = resource.toExternalForm();
                System.out.println("[FireworkBurst] Attempting to load sound: " + url);
                sound = new AudioClip(url);
                System.out.println("[FireworkBurst] Sound loaded successfully.");
            } else {
                System.err.println("[FireworkBurst] ERROR: Sound file NOT FOUND at: " + EXPLOSION_SOUND_PATH);
                System.err.println("[FireworkBurst] Please check if 'src/main/resources" + EXPLOSION_SOUND_PATH + "' exists.");
            }
        } catch (Exception e) {
            System.err.println("[FireworkBurst] ERROR: Could not initialize sound system.");
            System.err.println("[FireworkBurst] Possible cause: Missing libavcodec/FFmpeg on system or WSL audio issues.");
            e.printStackTrace();
        }
        EXPLOSION_SOUND = sound;
    }

    private static void playExplosionSound() {
        if (EXPLOSION_SOUND != null) {
            try {
                EXPLOSION_SOUND.play();
            } catch (Exception e) {
                System.err.println("[FireworkBurst] Playback failed: " + e.getMessage());
            }
        }
    }

    private static final double FPS = 60.0;
    private static final double FRAME_DURATION = 1.0 / FPS;

    private final double targetX, targetY;
    private double currentY;
    private final double rocketSpeed;

    private boolean exploded = false;
    private boolean done     = false;

    private final List<WritableImage> rocketFrames;
    private int    currentFrame  = 0;
    private double frameTimer    = 0;

    private final List<Particle> particles = new ArrayList<>();
    private final Color color;

    private static final double ROCKET_SIZE = 48;

    public FireworkBurst(double sceneW, double sceneH) {
        targetX      = 150 + RNG.nextDouble() * (sceneW - 300);
        targetY      = 80  + RNG.nextDouble() * (sceneH * 0.4);
        currentY     = sceneH + ROCKET_SIZE;
        rocketSpeed  = 22 + RNG.nextDouble() * 12;

        // Random vibrant color
        this.color = Color.hsb(RNG.nextDouble() * 360, 0.8, 1.0);

        var cache = SpriteSheetCache.getInstance();
        rocketFrames = cache.get(ROCKET_SHEET, 32, 32).getFrames();
    }

    public boolean update(double deltaSeconds) {
        if (done) return false;

        if (!exploded) {
            currentY -= rocketSpeed;
            frameTimer += deltaSeconds;
            if (frameTimer >= FRAME_DURATION) {
                frameTimer -= FRAME_DURATION;
                currentFrame = (currentFrame + 1) % rocketFrames.size();
            }

            if (currentY <= targetY) {
                explode();
            }
        } else {
            particles.removeIf(p -> !p.update(deltaSeconds));
            if (particles.isEmpty()) done = true;
        }

        return !done;
    }

    private void explode() {
        exploded = true;
        playExplosionSound();

        int count = 60 + RNG.nextInt(40);
        for (int i = 0; i < count; i++) {
            double angle = RNG.nextDouble() * Math.PI * 2;
            double speed = 2 + RNG.nextDouble() * 6;
            particles.add(new Particle(targetX, targetY, 
                Math.cos(angle) * speed * 40, 
                Math.sin(angle) * speed * 40, 
                color));
        }
    }

    public void draw(GraphicsContext gc) {
        if (done) return;

        if (!exploded) {
            WritableImage frame = rocketFrames.isEmpty() ? null : rocketFrames.get(currentFrame % rocketFrames.size());
            if (frame != null) {
                gc.drawImage(frame, targetX - ROCKET_SIZE / 2, currentY - ROCKET_SIZE / 2, ROCKET_SIZE, ROCKET_SIZE);
            }
        } else {
            for (Particle p : particles) p.draw(gc);
        }
    }

    public boolean isDone() { return done; }

    /** Inner Particle class for procedural sparks */
    private static class Particle {
        double x, y, vx, vy;
        double life = 1.0;
        double fade;
        Color color;

        Particle(double x, double y, double vx, double vy, Color color) {
            this.x = x; this.y = y; this.vx = vx; this.vy = vy;
            this.color = color;
            this.fade = 0.4 + RNG.nextDouble() * 0.6;
        }

        boolean update(double dt) {
            x += vx * dt;
            y += vy * dt;
            vy += 80 * dt; // Gravity
            vx *= 0.96;    // Air drag
            vy *= 0.96;
            life -= fade * dt;
            return life > 0;
        }

        void draw(GraphicsContext gc) {
            gc.setGlobalAlpha(life);
            gc.setFill(color);
            gc.fillOval(x - 2, y - 2, 4, 4);
            gc.setGlobalAlpha(1.0);
        }
    }
}
