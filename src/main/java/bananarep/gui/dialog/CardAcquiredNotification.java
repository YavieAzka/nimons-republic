package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import bananarep.gui.utils.AnimationUtils;
import bananarep.gui.utils.ImageUtils;
import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.util.Duration;

public class CardAcquiredNotification {

    private final Pane overlayHost;
    private final String cardName;
    private final String cardDesc;
    private final String imgPath;
    private StackPane overlayPane;

    public CardAcquiredNotification(Pane overlayHost, String cardName, String cardDesc, String imgPath) {
        this.overlayHost = overlayHost;
        this.cardName = cardName;
        this.cardDesc = cardDesc;
        this.imgPath = imgPath;
    }

    public void show() {
        overlayPane = buildOverlay();
        overlayHost.getChildren().add(overlayPane);
        AnimationUtils.animateIn(overlayPane);

        // Auto-dismiss setelah 2.5 detik
        PauseTransition pause = new PauseTransition(Duration.seconds(2.5));
        pause.setOnFinished(e -> hide());
        pause.play();

        // Klik untuk dismiss lebih cepat
        overlayPane.setOnMouseClicked(e -> hide());
    }

    public void hide() {
        if (overlayPane != null)
            AnimationUtils.animateOut(overlayPane, () -> overlayHost.getChildren().remove(overlayPane));
    }

    private StackPane buildOverlay() {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.45);");
        overlay.setAlignment(Pos.CENTER);

        VBox dialog = new VBox(12);
        dialog.setMaxWidth(320);
        dialog.setAlignment(Pos.CENTER);
        dialog.setPadding(new Insets(24));
        dialog.setMaxHeight(Region.USE_PREF_SIZE);
        dialog.setStyle(
                "-fx-background-color: #FEFCE8;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 3;" +
                        "-fx-border-radius: 16;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 24, 0, 0, 6);");

        // Header
        Label title = new Label("Kartu Baru!");
        title.setFont(FontLoader.pixel(16));
        title.setStyle("-fx-text-fill: " + BananaTheme.BROWN_HEX + ";");

        // Gambar kartu
        StackPane cardImg = new StackPane();
        cardImg.setPrefSize(120, 70);
        cardImg.setStyle("-fx-background-color: " + getCardBgColor() + "; -fx-background-radius: 8;");
        try {
            var stream = getClass().getResourceAsStream(imgPath);
            if (stream != null) {
                ImageView iv = new ImageView(new Image(stream));
                iv.setFitWidth(120);
                iv.setFitHeight(70);
                iv.setPreserveRatio(true);
                cardImg.getChildren().add(iv);
            }
        } catch (Exception ignored) {
        }

        // Nama kartu
        Label name = new Label(cardName);
        name.setFont(FontLoader.pixel(14));
        name.setStyle("-fx-text-fill: " + BananaTheme.BROWN_HEX + ";");
        name.setAlignment(Pos.CENTER);

        // Deskripsi
        Label desc = new Label(cardDesc);
        desc.setFont(FontLoader.inter(11));
        desc.setWrapText(true);
        desc.setMaxWidth(270);
        desc.setStyle("-fx-text-fill: " + BananaTheme.BROWN_HEX + "; -fx-text-alignment: center;");
        desc.setAlignment(Pos.CENTER);

        // Hint dismiss
        Label hint = new Label("Klik untuk tutup");
        hint.setFont(FontLoader.inter(9));
        hint.setStyle("-fx-text-fill: #A89870;");

        dialog.getChildren().addAll(title, cardImg, name, desc, hint);
        overlay.getChildren().add(dialog);
        return overlay;
    }

    private String getCardBgColor() {
        return switch (cardName) {
            case "Knight" -> "#EDE8FF";
            case "Road Building" -> "#F5E8D8";
            case "Monopoly" -> "#E8F0F8";
            case "Victory Point" -> "#FFF8DC";
            case "Largest Army" -> "#D4E8D4";
            case "Longest Road" -> "#D4E8D4";
            default -> "#F5F0E8";
        };
    }
}