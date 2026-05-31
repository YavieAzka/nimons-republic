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
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

/**
 * Handover screen for passing the local device between players during a trade.
 */
public class TradeHandoverController {

    private final Pane overlayHost;
    private final Player nextPlayer;
    private final Player fromPlayer;
    private final String titleText;
    private final String hintText;
    private final String buttonText;
    private final Runnable onReady;

    private StackPane overlayPane;

    public TradeHandoverController(Pane overlayHost, Player nextPlayer, Player fromPlayer,
                                   String titleText, String hintText, String buttonText, Runnable onReady) {
        this.overlayHost = overlayHost;
        this.nextPlayer = nextPlayer;
        this.fromPlayer = fromPlayer;
        this.titleText = titleText;
        this.hintText = hintText;
        this.buttonText = buttonText;
        this.onReady = onReady;
    }

    public void show() {
        overlayPane = buildOverlay();
        overlayHost.getChildren().add(overlayPane);
        AnimationUtils.animateInBounce(overlayPane);
    }

    public void hide() {
        if (overlayPane != null) {
            AnimationUtils.animateOut(overlayPane,
                    () -> overlayHost.getChildren().remove(overlayPane));
        }
    }

    private StackPane buildOverlay() {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.78);");

        VBox dialog = new VBox(24);
        dialog.setAlignment(Pos.CENTER);
        dialog.setPadding(new Insets(40, 60, 36, 60));
        dialog.setMaxWidth(480);
        DialogUtils.applyDialogStyle(dialog);

        dialog.getChildren().addAll(
                buildAvatar(),
                buildTextBlock(),
                buildReadyButton());

        StackPane.setAlignment(dialog, Pos.CENTER);
        overlay.getChildren().add(dialog);
        return overlay;
    }

    private Node buildAvatar() {
        String path = switch (nextPlayer.getColor()) {
            case RED -> "/assets/minions/RedMinion.png";
            case BLUE -> "/assets/minions/BlueMinion.png";
            case GREEN -> "/assets/minions/GreenMinion.png";
            case YELLOW -> "/assets/minions/YellowMinion.png";
            default -> "/assets/minions/BlueMinion.png";
        };

        Node icon = ImageUtils.loadIcon(getClass(), path, 110);

        String borderHex = switch (nextPlayer.getColor()) {
            case RED -> "#F4A0A0";
            case BLUE -> "#A0B8F0";
            case GREEN -> "#A0D4A0";
            case YELLOW -> "#F0D870";
            default -> "#C0C0C0";
        };

        StackPane avatarBox = new StackPane(icon);
        avatarBox.setPrefSize(130, 130);
        avatarBox.setMaxSize(130, 130);
        avatarBox.setAlignment(Pos.CENTER);
        avatarBox.setStyle(
                "-fx-background-color: " + borderHex + ";" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 3;" +
                        "-fx-border-radius: 16;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.25), 12, 0, 0, 4);");
        return avatarBox;
    }

    private Node buildTextBlock() {
        VBox box = new VBox(8);
        box.setAlignment(Pos.CENTER);

        Label title = new Label(titleText);
        title.setFont(FontLoader.pixelBold(18));
        title.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        title.setWrapText(true);
        title.setMaxWidth(380);
        title.setAlignment(Pos.CENTER);
        title.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        Label waiting = new Label("Waiting for " + nextPlayer.getName() + "...");
        waiting.setFont(FontLoader.inter(13));
        waiting.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        waiting.setStyle("-fx-font-style: italic;");

        box.getChildren().addAll(title, waiting);
        return box;
    }

    private Node buildReadyButton() {
        VBox wrapper = new VBox(12);
        wrapper.setAlignment(Pos.CENTER);

        bananarep.gui.components.BananaButton btn = new bananarep.gui.components.BananaButton(buttonText);
        btn.setPrefWidth(320);
        btn.setOnAction(e -> {
            hide();
            if (onReady != null)
                onReady.run();
        });

        Label hint = new Label(hintText);
        hint.setFont(FontLoader.pixel(8));
        hint.setTextFill(Color.web("#9A8060"));

        Region sep = new Region();
        sep.setPrefHeight(1);
        sep.setMaxWidth(320);
        sep.setStyle("-fx-background-color: " + BananaTheme.GOLD_DARK_HEX + "; -fx-opacity: 0.3;");

        wrapper.getChildren().addAll(btn, sep, hint);
        return wrapper;
    }
}
