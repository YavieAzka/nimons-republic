package bananarep.gui.utils;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.effect.ColorAdjust;

public final class ImageUtils {

    private ImageUtils() {
    }

    // Load icon dari resource path. Fallback ke emoji jika resource tidak
    // ditemukan.
    public static Node loadIcon(Class<?> caller, String path, double size, String fallback) {
        try {
            var stream = caller.getResourceAsStream(path);
            if (stream != null) {
                ImageView iv = new ImageView(new Image(stream));
                iv.setFitWidth(size);
                iv.setFitHeight(size);
                iv.setPreserveRatio(true);
                return iv;
            }
        } catch (Exception ignored) {
        }
        Label fb = new Label(fallback);
        fb.setStyle("-fx-font-size: " + (size * 0.7) + ";");
        return fb;
    }

    // Overload dengan fallback default
    public static Node loadIcon(Class<?> caller, String path, double size) {
        return loadIcon(caller, path, size, "🃏");
    }

    // Load ImageView dengan ukuran eksplisit (tidak preserve ratio).
    public static Node loadIconStretch(Class<?> caller, String path, double width, double height, String fallback) {
        try {
            var stream = caller.getResourceAsStream(path);
            if (stream != null) {
                ImageView iv = new ImageView(new Image(stream));
                iv.setFitWidth(width);
                iv.setFitHeight(height);
                iv.setPreserveRatio(false);
                return iv;
            }
        } catch (Exception ignored) {
        }
        Label fb = new Label(fallback);
        fb.setStyle("-fx-font-size: " + (Math.min(width, height) * 0.7) + ";");
        return fb;
    }

    /**
     * Vibrant Yellow-Orange for title logos.
     * Lower brightness to preserve detail in logo PNGs.
     */
    public static void applyGoldTint(ImageView iv) {
        ColorAdjust ca = new ColorAdjust();
        ca.setBrightness(0.4); 
        ca.setHue(0.10);       // Ripe Banana Yellow
        ca.setSaturation(0.9);
        iv.setEffect(ca);
    }

    /**
     * Theme Gold (#A37C00) for black silhouette icons (Map/Robot/Arrows).
     */
    public static void applyBrownTintSilhouette(ImageView iv) {
        applyColorTint(iv, "#A37C00");
    }

    /**
     * Theme Green (#3B6D11) for active black silhouette icons.
     */
    public static void applyGreenTintSilhouette(ImageView iv) {
        applyColorTint(iv, javafx.scene.paint.Color.web("#3B6D11"));
    }

    public static void applyColorTint(ImageView iv, javafx.scene.paint.Color color) {
        // Step 1: Turn black into white so Lighting can colorize it
        ColorAdjust brighten = new ColorAdjust();
        brighten.setBrightness(1.0); 
        
        // Step 2: Apply the color light
        javafx.scene.effect.Light.Distant light = new javafx.scene.effect.Light.Distant();
        light.setColor(color);
        
        javafx.scene.effect.Lighting lighting = new javafx.scene.effect.Lighting(light);
        lighting.setSurfaceScale(0.0);
        lighting.setSpecularConstant(0.0);
        lighting.setSpecularExponent(0.0);
        lighting.setDiffuseConstant(1.0);
        
        // Chain the effects
        lighting.setContentInput(brighten);
        iv.setEffect(lighting);
    }

    private static void applyColorTint(ImageView iv, String hexColor) {
        applyColorTint(iv, javafx.scene.paint.Color.web(hexColor));
    }
}