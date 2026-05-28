package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;

public final class DialogUtils {

    private DialogUtils() {
    }

    // Image Helper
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

    public static Node loadIcon(Class<?> caller, String path, double size) {
        return loadIcon(caller, path, size, "🃏");
    }

    // Header Builder
    public static HBox buildHeader(Node icon, String titleText, double fontSize) {
        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 24, 14, 24));
        header.setStyle(
                "-fx-background-color: " + BananaTheme.HEADER_BG_HEX + ";" +
                        "-fx-background-radius: 13 13 0 0;");

        javafx.scene.text.Text title = new javafx.scene.text.Text(titleText);
        title.setFont(FontLoader.pixel(fontSize));
        title.setFill(Color.web(BananaTheme.GOLD_HEX));
        title.setStyle("-fx-stroke: #A07810; -fx-stroke-width: 0.8px;");

        header.getChildren().addAll(icon, title);
        return header;
    }

    public static HBox buildHeader(Node icon, String titleText) {
        return buildHeader(icon, titleText, 26);
    }

    // Overlay Builder
    public static StackPane buildOverlay(VBox dialog, Runnable onClose, double alpha) {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0," + alpha + ");");
        StackPane.setAlignment(dialog, Pos.CENTER);
        overlay.getChildren().add(dialog);

        if (onClose != null) {
            overlay.setOnMouseClicked(e -> {
                if (e.getTarget() == overlay)
                    onClose.run();
            });
        }
        return overlay;
    }

    // Overload
    public static StackPane buildOverlay(VBox dialog, Runnable onClose) {
        return buildOverlay(dialog, onClose, 0.55);
    }

    // Apply style standar ke dialog VBox (background, border, shadow).
    public static void applyDialogStyle(VBox dialog) {
        dialog.setStyle(
                "-fx-background-color: #FEFCE8;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 3;" +
                        "-fx-border-radius: 16;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 28, 0, 0, 8);");
        dialog.setMaxHeight(Region.USE_PREF_SIZE);
    }

    // ANIMATIONS

    // Animasi masuk: fade in + scale up dari 0.92.
    public static void animateIn(StackPane overlay) {
        overlay.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(180), overlay);
        ft.setToValue(1);
        ft.play();

        if (!overlay.getChildren().isEmpty()) {
            Node dialog = overlay.getChildren().get(0);
            dialog.setScaleX(0.92);
            dialog.setScaleY(0.92);
            ScaleTransition st = new ScaleTransition(Duration.millis(200), dialog);
            st.setToX(1);
            st.setToY(1);
            st.setInterpolator(Interpolator.SPLINE(0.34, 1.0, 0.64, 1.0));
            st.play();
        }
    }

    // Animasi masuk dengan bounce — untuk victory dialog.
    public static void animateInBounce(StackPane overlay) {
        overlay.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(250), overlay);
        ft.setToValue(1);
        ft.play();

        if (!overlay.getChildren().isEmpty()) {
            Node dialog = overlay.getChildren().get(0);
            dialog.setScaleX(0.88);
            dialog.setScaleY(0.88);
            ScaleTransition st = new ScaleTransition(Duration.millis(350), dialog);
            st.setToX(1);
            st.setToY(1);
            st.setInterpolator(Interpolator.SPLINE(0.34, 1.56, 0.64, 1.0));
            st.play();
        }
    }

    // Animasi masuk dari atas — untuk discard dialog.
    public static void animateInFromTop(StackPane overlay) {
        overlay.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(200), overlay);
        ft.setToValue(1);
        ft.play();

        if (!overlay.getChildren().isEmpty()) {
            Node dialog = overlay.getChildren().get(0);
            dialog.setTranslateY(-15);
            TranslateTransition tt = new TranslateTransition(Duration.millis(250), dialog);
            tt.setToY(0);
            tt.setInterpolator(Interpolator.SPLINE(0.34, 1.0, 0.64, 1.0));
            tt.play();
        }
    }

    // Animasi keluar: fade out
    public static void animateOut(StackPane overlay, Runnable after) {
        FadeTransition ft = new FadeTransition(Duration.millis(140), overlay);
        ft.setToValue(0);
        ft.setOnFinished(e -> {
            if (after != null)
                after.run();
        });
        ft.play();
    }
}