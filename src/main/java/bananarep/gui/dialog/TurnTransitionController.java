package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import bananarep.gui.utils.AnimationUtils;
import bananarep.gui.utils.ImageUtils;
import bananarep.interfaces.Player;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

public class TurnTransitionController {

    private final Pane overlayHost;
    private final Player nextPlayer;
    private final Runnable onReady;

    private StackPane overlayPane;

    public TurnTransitionController(Pane overlayHost, Player nextPlayer, Runnable onReady) {
        this.overlayHost = overlayHost;
        this.nextPlayer  = nextPlayer;
        this.onReady     = onReady;
    }

    public void show() {
        overlayPane = buildOverlay();
        overlayHost.getChildren().add(overlayPane);
        AnimationUtils.animateInBounce(overlayPane);
    }

    public void hide() {
        if (overlayPane != null)
            AnimationUtils.animateOut(overlayPane,
                    () -> overlayHost.getChildren().remove(overlayPane));
    }

    // ================================================================
    // Build
    // ================================================================

    private StackPane buildOverlay() {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.78);");

        VBox dialog = new VBox(20);
        dialog.setAlignment(Pos.CENTER);
        dialog.setPadding(new Insets(40, 60, 36, 60));
        dialog.setMaxWidth(480);
        DialogUtils.applyDialogStyle(dialog);

        dialog.getChildren().addAll(
                buildAvatar(),
                buildTextBlock(),
                buildReadyButton()
        );

        StackPane.setAlignment(dialog, Pos.CENTER);
        overlay.getChildren().add(dialog);
        return overlay;
    }

    // ── Avatar ────────────────────────────────────────────

    private Node buildAvatar() {
        String path = switch (nextPlayer.getColor()) {
            case RED    -> "/assets/minions/RedMinion.png";
            case BLUE   -> "/assets/minions/BlueMinion.png";
            case GREEN  -> "/assets/minions/GreenMinion.png";
            case YELLOW -> "/assets/minions/YellowMinion.png";
            default     -> "/assets/minions/BlueMinion.png";
        };

        Node icon = ImageUtils.loadIcon(getClass(), path, 120);

        // Bounding box dengan warna pastel sesuai warna pemain
        String borderHex = switch (nextPlayer.getColor()) {
            case RED    -> "#F4A0A0";
            case BLUE   -> "#A0B8F0";
            case GREEN  -> "#A0D4A0";
            case YELLOW -> "#F0D870";
            default     -> "#C0C0C0";
        };

        StackPane avatarBox = new StackPane(icon);
        avatarBox.setPrefSize(140, 140);
        avatarBox.setMaxSize(140, 140);
        avatarBox.setAlignment(Pos.CENTER);
        avatarBox.setStyle(
                "-fx-background-color: " + borderHex + ";" +
                "-fx-background-radius: 16;" +
                "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                "-fx-border-width: 3;" +
                "-fx-border-radius: 16;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.25), 12, 0, 0, 4);"
        );
        return avatarBox;
    }

    // ── Text block ────────────────────────────────────────

    private Node buildTextBlock() {
        VBox box = new VBox(8);
        box.setAlignment(Pos.CENTER);

        Label turnComplete = new Label("Turn Complete.");
        turnComplete.setFont(FontLoader.pixel(22));
        turnComplete.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        Label waiting = new Label("Waiting for " + nextPlayer.getName());
        waiting.setFont(FontLoader.inter(13));
        waiting.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        waiting.setStyle("-fx-font-style: italic;");

        box.getChildren().addAll(turnComplete, waiting);
        return box;
    }

    // ── Button ────────────────────────────────────────────

    private Node buildReadyButton() {
        VBox wrapper = new VBox(12);
        wrapper.setAlignment(Pos.CENTER);

        bananarep.gui.components.BananaButton btn =
                new bananarep.gui.components.BananaButton("I AM READY. START MY TURN >");
        btn.setPrefWidth(320);
        btn.setOnAction(e -> {
            hide();
            if (onReady != null) onReady.run();
        });

        Label hint = new Label("PASS THE DEVICE TO THE NEXT PLAYER");
        hint.setFont(FontLoader.pixel(8));
        hint.setTextFill(Color.web("#9A8060"));

        // Separator di atas hint
        Region sep = new Region();
        sep.setPrefHeight(1);
        sep.setMaxWidth(320);
        sep.setStyle("-fx-background-color: " + BananaTheme.GOLD_DARK_HEX + "; -fx-opacity: 0.3;");

        wrapper.getChildren().addAll(btn, sep, hint);
        return wrapper;
    }
}