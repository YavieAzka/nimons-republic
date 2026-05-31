package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.components.BananaButton;
import bananarep.gui.theme.BananaTheme;
import bananarep.gui.utils.AnimationUtils;
import bananarep.gui.utils.ImageUtils;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

/**
 * Centered modal notification dialog to show trade results (Accepted, Rejected, Failed).
 */
public class TradeResultNotification {

    private final Pane overlayHost;
    private final String titleText;
    private final String detailText;
    private final Runnable onComplete;

    private StackPane overlayPane;

    public TradeResultNotification(Pane overlayHost, String titleText, String detailText, Runnable onComplete) {
        this.overlayHost = overlayHost;
        this.titleText = titleText;
        this.detailText = detailText;
        this.onComplete = onComplete;
    }

    public void show() {
        overlayPane = buildOverlay();
        overlayHost.getChildren().add(overlayPane);
        AnimationUtils.animateIn(overlayPane);
    }

    public void hide() {
        if (overlayPane != null) {
            AnimationUtils.animateOut(overlayPane, () -> {
                overlayHost.getChildren().remove(overlayPane);
                if (onComplete != null) {
                    onComplete.run();
                }
            });
        }
    }

    private StackPane buildOverlay() {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.55);");
        overlay.setAlignment(Pos.CENTER);

        VBox dialog = new VBox(20);
        dialog.setMaxWidth(380);
        dialog.setAlignment(Pos.CENTER);
        dialog.setPadding(new Insets(28, 24, 24, 24));
        DialogUtils.applyDialogStyle(dialog);

        // Icon
        String iconPath = titleText.contains("Successful") ? "/assets/icons/others/UnlockedLock.png" : "/assets/icons/others/LockedLock.png";
        String backupEmoji = titleText.contains("Successful") ? "🎉" : "❌";
        Node icon = ImageUtils.loadIcon(getClass(), iconPath, 54, backupEmoji);

        // Title
        Label title = new Label(titleText);
        title.setFont(FontLoader.pixelBold(18));
        title.setTextFill(Color.web(titleText.contains("Successful") ? "#385723" : BananaTheme.BROWN_HEX));

        // Details
        Label detail = new Label(detailText);
        detail.setFont(FontLoader.inter(12));
        detail.setWrapText(true);
        detail.setMaxWidth(320);
        detail.setStyle("-fx-text-alignment: center; -fx-text-fill: " + BananaTheme.BROWN_HEX + ";");
        detail.setAlignment(Pos.CENTER);

        // OK Button
        BananaButton btn = new BananaButton("OK", 120, 36, 6);
        btn.setOnAction(e -> hide());

        dialog.getChildren().addAll(icon, title, detail, btn);
        overlay.getChildren().add(dialog);
        return overlay;
    }
}
