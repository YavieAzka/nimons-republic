package bananarep.gui.utils;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

public final class AnimationUtils {

    private AnimationUtils() {
    }

    // Fade in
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

    // Fade in + scale up dengan bounce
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
            st.setInterpolator(Interpolator.SPLINE(0.34, 0.98, 0.64, 1.0));
            st.play();
        }
    }

    // Fade in + slide dari atas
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

    // Fade out, lalu jalankan callback.
    public static void animateOut(StackPane overlay, Runnable after) {
        FadeTransition ft = new FadeTransition(Duration.millis(140), overlay);
        ft.setToValue(0);
        ft.setOnFinished(e -> {
            if (after != null)
                after.run();
        });
        ft.play();
    }

    // Fade in sederhana pada node apapun.
    public static void fadeIn(Node node, int durationMs) {
        node.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(durationMs), node);
        ft.setToValue(1);
        ft.play();
    }

    // Fade out sederhana pada node apapun.
    public static void fadeOut(Node node, int durationMs, Runnable after) {
        FadeTransition ft = new FadeTransition(Duration.millis(durationMs), node);
        ft.setToValue(0);
        ft.setOnFinished(e -> {
            if (after != null)
                after.run();
        });
        ft.play();
    }
}