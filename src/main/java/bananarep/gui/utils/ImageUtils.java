package bananarep.gui.utils;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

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
}