package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.components.BananaButton;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.Player;
import bananarep.model.card.VictoryPointCard;
import bananarep.interfaces.ExperimentCard;
import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Dialog "YOU WON!!!" — muncul saat pemain mencapai 10 VP.
 * Menampilkan public VP, secret card VP, dan daftar kartu VP rahasia.
 *
 * Cara pakai:
 *   VictoryDialogController dialog = new VictoryDialogController(
 *       overlayPane, player, publicVP, onClaimVictory
 *   );
 *   dialog.show();
 */
public class VictoryDialogController {

    private final Pane     overlayHost;
    private final Player   player;
    private final int      publicVP;
    private final Runnable onClaimVictory;

    private StackPane overlayPane;

    public VictoryDialogController(Pane overlayHost,
                                   Player player,
                                   int publicVP,
                                   Runnable onClaimVictory) {
        this.overlayHost    = overlayHost;
        this.player         = player;
        this.publicVP       = publicVP;
        this.onClaimVictory = onClaimVictory;
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public void show() {
        overlayPane = buildOverlay();
        overlayHost.getChildren().add(overlayPane);
        animateIn(overlayPane);
    }

    public void hide() {
        if (overlayPane != null) {
            animateOut(overlayPane, () -> overlayHost.getChildren().remove(overlayPane));
        }
    }

    // ── Build UI ──────────────────────────────────────────────────────────────

    private StackPane buildOverlay() {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.65);");

        VBox dialog = new VBox(0);
        dialog.setMaxWidth(720);
        dialog.setStyle(
            "-fx-background-color: #FEFCE8;" +
            "-fx-background-radius: 16;" +
            "-fx-border-color: " + BananaTheme.GOLD_HEX + ";" +
            "-fx-border-width: 3;" +
            "-fx-border-radius: 16;" +
            "-fx-effect: dropshadow(gaussian, rgba(255,200,0,0.4), 40, 0, 0, 12);"
        );

        dialog.getChildren().addAll(
            buildHeader(),
            buildBody()
        );

        overlay.getChildren().add(dialog);
        return overlay;
    }

    // ── Header ────────────────────────────────────────────────────────────────

    private HBox buildHeader() {
        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 24, 14, 24));
        header.setStyle(
            "-fx-background-color: " + BananaTheme.GOLD_HEX + ";" +
            "-fx-background-radius: 13 13 0 0;"
        );

        Label star = new Label("★");
        star.setStyle("-fx-font-size: 30; -fx-text-fill: #8B6914;");

        Label title = new Label("YOU WON!!!");
        title.setFont(FontLoader.pixel(24));
        title.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        title.setStyle("-fx-effect: dropshadow(three-pass-box, #8B6914, 2, 0, 1, 2);");

        header.getChildren().addAll(star, title);
        return header;
    }

    // ── Body ──────────────────────────────────────────────────────────────────

    private VBox buildBody() {
        VBox body = new VBox(20);
        body.setPadding(new Insets(24, 28, 28, 28));

        // "You have reached 10 VP"
        int totalVP = publicVP + player.getSecretVictoryPoints();
        Label subtitle = new Label("You have reached " + totalVP + " Victory Points!");
        subtitle.setFont(FontLoader.interBold(16));
        subtitle.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        subtitle.setAlignment(Pos.CENTER);
        subtitle.setMaxWidth(Double.MAX_VALUE);

        // VP breakdown row
        HBox vpRow = buildVpBreakdown();

        // Secret cards section
        VBox secretSection = buildSecretCardsSection();

        // Claim Victory button
        BananaButton claimBtn = new BananaButton("Claim Victory");
        claimBtn.setPrefWidth(260);
        claimBtn.setStyle(
            "-fx-background-color: " + BananaTheme.GOLD_HEX + ";" +
            "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
            "-fx-border-width: 2;" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;" +
            "-fx-text-fill: " + BananaTheme.BROWN_HEX + ";" +
            "-fx-font-family: 'Pixelify Sans';" +
            "-fx-font-size: 13px;" +
            "-fx-padding: 12 28 12 28;"
        );
        claimBtn.setOnAction(e -> {
            hide();
            if (onClaimVictory != null) onClaimVictory.run();
        });

        HBox claimRow = new HBox(claimBtn);
        claimRow.setAlignment(Pos.CENTER_RIGHT);

        body.getChildren().addAll(subtitle, vpRow, secretSection, claimRow);
        return body;
    }

    // ── VP Breakdown ──────────────────────────────────────────────────────────

    private HBox buildVpBreakdown() {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER);

        VBox publicBox  = buildVpBox("PUBLIC POINTS",      publicVP);
        VBox secretBox  = buildVpBox("SECRET CARD POINTS", player.getSecretVictoryPoints());

        row.getChildren().addAll(publicBox, secretBox);
        return row;
    }

    private VBox buildVpBox(String label, int value) {
        VBox box = new VBox(6);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(16, 28, 16, 28));
        box.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #D4B870;" +
            "-fx-border-width: 2;" +
            "-fx-border-radius: 10;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 6, 0, 0, 2);"
        );

        Label lbl = new Label(label);
        lbl.setFont(FontLoader.pixel(11));
        lbl.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        Label val = new Label(String.valueOf(value));
        val.setFont(FontLoader.pixel(42));
        val.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        box.getChildren().addAll(lbl, val);
        return box;
    }

    // ── Secret Cards Section ──────────────────────────────────────────────────

    private VBox buildSecretCardsSection() {
        VBox section = new VBox(10);

        Label header = new Label("REVEAL SECRET CARDS");
        header.setFont(FontLoader.pixel(11));
        header.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        // Divider
        Region divider = new Region();
        divider.setMinHeight(1);
        divider.setStyle("-fx-background-color: #D4B870;");

        // Collect VP cards
        List<VictoryPointCard> vpCards = player.getExperimentCardsInHand().stream()
            .filter(c -> c instanceof VictoryPointCard)
            .map(c -> (VictoryPointCard) c)
            .collect(Collectors.toList());

        VBox cardList = new VBox(8);
        if (vpCards.isEmpty()) {
            Label none = new Label("(Tidak ada kartu VP rahasia)");
            none.setFont(FontLoader.inter(12));
            none.setTextFill(Color.web("#9A8060"));
            cardList.getChildren().add(none);
        } else {
            int totalSecretVP = vpCards.size(); // tiap VictoryPointCard = +1 VP
            for (int i = 0; i < vpCards.size(); i++) {
                cardList.getChildren().add(buildSecretCardRow(vpCards.get(i), totalSecretVP, i));
            }
        }

        section.getChildren().addAll(header, divider, cardList);
        return section;
    }

    private HBox buildSecretCardRow(VictoryPointCard card, int totalVP, int index) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 16, 12, 16));
        row.setStyle(
            "-fx-background-color: " + BananaTheme.GOLD_HEX + ";" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #C8A030;" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 10;"
        );

        Node icon = loadIcon("/assets/cards/SecretVP.png", 40);

        VBox info = new VBox(2);
        Label name = new Label("Secret Victory Point");
        name.setFont(FontLoader.interBold(13));
        name.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        Label desc = new Label("You have a total of " + totalVP + " additional VP");
        desc.setFont(FontLoader.inter(11));
        desc.setTextFill(Color.web("#7A6030"));
        info.getChildren().addAll(name, desc);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label vpLabel = new Label("+" + totalVP);
        vpLabel.setFont(FontLoader.pixel(22));
        vpLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        row.getChildren().addAll(icon, info, spacer, vpLabel);

        // Entrance animation
        row.setOpacity(0);
        PauseTransition delay = new PauseTransition(Duration.millis(300 + 100 * index));
        delay.setOnFinished(e -> {
            FadeTransition ft = new FadeTransition(Duration.millis(300), row);
            ft.setToValue(1); ft.play();
        });
        delay.play();

        return row;
    }

    // ── Image Helpers ─────────────────────────────────────────────────────────

    private Node loadIcon(String path, double size) {
        try {
            var stream = getClass().getResourceAsStream(path);
            if (stream != null) {
                ImageView iv = new ImageView(new Image(stream));
                iv.setFitWidth(size); iv.setFitHeight(size);
                iv.setPreserveRatio(true);
                return iv;
            }
        } catch (Exception ignored) {}
        Label fb = new Label("🏆");
        fb.setStyle("-fx-font-size: " + size * 0.7 + ";");
        return fb;
    }

    // ── Animations ────────────────────────────────────────────────────────────

    private void animateIn(StackPane overlay) {
        overlay.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(250), overlay);
        ft.setToValue(1); ft.play();

        VBox dialog = (VBox) overlay.getChildren().get(0);
        dialog.setScaleX(0.88); dialog.setScaleY(0.88);
        ScaleTransition st = new ScaleTransition(Duration.millis(350), dialog);
        st.setToX(1); st.setToY(1);
        st.setInterpolator(Interpolator.SPLINE(0.34, 1.56, 0.64, 1.0)); // slight bounce
        st.play();
    }

    private void animateOut(StackPane overlay, Runnable after) {
        FadeTransition ft = new FadeTransition(Duration.millis(180), overlay);
        ft.setToValue(0);
        ft.setOnFinished(e -> { if (after != null) after.run(); });
        ft.play();
    }
}
