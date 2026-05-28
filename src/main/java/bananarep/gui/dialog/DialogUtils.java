package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

public final class DialogUtils {

    private DialogUtils() {
    }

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
}