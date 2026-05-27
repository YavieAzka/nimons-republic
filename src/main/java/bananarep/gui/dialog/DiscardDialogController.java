package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.components.BananaButton;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.Player;
import bananarep.manager.RobberManager;
import bananarep.model.board.ResourceType;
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

import java.util.EnumMap;
import java.util.Map;

/**
 * Dialog "Hand Limit Exceeded" — muncul saat dadu 7 dan pemain punya >7 resource.
 * Pemain harus memilih tepat floor(total/2) resource untuk dibuang.
 *
 * Cara pakai:
 *   DiscardDialogController dialog = new DiscardDialogController(
 *       overlayPane, robberManager, player,
 *       onConfirm
 *   );
 *   dialog.show();
 */
public class DiscardDialogController {

    private final Pane          overlayHost;
    private final RobberManager robberManager;
    private final Player        player;
    private final DiscardCallback onConfirm;

    // jumlah resource yang harus dibuang
    private final int requiredDiscard;

    // State counter per resource
    private final Map<ResourceType, Integer> discardMap = new EnumMap<>(ResourceType.class);

    // Label dinamis
    private Label counterLabel;
    private BananaButton confirmBtn;

    private StackPane overlayPane;

    @FunctionalInterface
    public interface DiscardCallback {
        void onDiscard(Map<ResourceType, Integer> discardMap);
    }

    public DiscardDialogController(Pane overlayHost,
                                   RobberManager robberManager,
                                   Player player,
                                   DiscardCallback onConfirm) {
        this.overlayHost     = overlayHost;
        this.robberManager   = robberManager;
        this.player          = player;
        this.onConfirm       = onConfirm;
        this.requiredDiscard = player.getTotalResourceCount() / 2;

        for (ResourceType r : ResourceType.values()) {
            discardMap.put(r, 0);
        }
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
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.60);");

        VBox dialog = new VBox(0);
        dialog.setMaxWidth(780);
        dialog.setStyle(
            "-fx-background-color: #FEFCE8;" +
            "-fx-background-radius: 16;" +
            "-fx-border-color: #E8C840;" +
            "-fx-border-width: 3;" +
            "-fx-border-radius: 16;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.45), 28, 0, 0, 8);"
        );

        dialog.getChildren().addAll(
            buildHeader(),
            buildBody(),
            buildFooter()
        );

        overlay.getChildren().add(dialog);
        // Dialog ini TIDAK bisa ditutup dengan klik backdrop — pemain wajib discard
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

        // Warning icon (triangle ⚠)
        Label warn = new Label("⚠");
        warn.setStyle("-fx-font-size: 30;");

        Label title = new Label("Hand Limit Exceeded!");
        title.setFont(FontLoader.pixel(20));
        title.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        header.getChildren().addAll(warn, title);
        return header;
    }

    // ── Body ──────────────────────────────────────────────────────────────────

    private VBox buildBody() {
        VBox body = new VBox(16);
        body.setPadding(new Insets(20, 24, 8, 24));

        int total = player.getTotalResourceCount();
        Label desc = new Label(
            "A 7 was rolled. You have " + total + " cards. You must discard " + requiredDiscard
        );
        desc.setFont(FontLoader.interBold(14));
        desc.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        desc.setAlignment(Pos.CENTER);
        desc.setMaxWidth(Double.MAX_VALUE);

        HBox resourceRow = buildResourceRow();

        body.getChildren().addAll(desc, resourceRow);
        return body;
    }

    // ── Resource Row ──────────────────────────────────────────────────────────

    private HBox buildResourceRow() {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER);
        row.setPadding(new Insets(8, 0, 8, 0));

        for (ResourceType type : ResourceType.values()) {
            int owned = player.getResourceCount(type);
            row.getChildren().add(buildResourceTile(type, owned));
        }
        return row;
    }

    private VBox buildResourceTile(ResourceType type, int owned) {
        VBox tile = new VBox(8);
        tile.setAlignment(Pos.TOP_CENTER);
        tile.setMinWidth(118);
        tile.setMaxWidth(118);
        tile.setPadding(new Insets(12, 8, 10, 8));
        tile.setStyle(
            "-fx-background-color: " + BananaTheme.GOLD_HEX + ";" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #C8A830;" +
            "-fx-border-width: 2;" +
            "-fx-border-radius: 10;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 6, 0, 0, 2);"
        );

        Node icon = loadResourceIcon(type, 48);
        StackPane iconBox = new StackPane(icon);

        Label name = new Label(type.name().charAt(0) + type.name().substring(1).toLowerCase());
        name.setFont(FontLoader.pixel(12));
        name.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        // "Hold: X" box
        VBox holdBox = new VBox(2);
        holdBox.setAlignment(Pos.CENTER);
        holdBox.setStyle(
            "-fx-background-color: #C8A030;" +
            "-fx-background-radius: 6;" +
            "-fx-padding: 4 10 4 10;"
        );
        Label holdLabel = new Label("Hold:");
        holdLabel.setFont(FontLoader.pixel(9));
        holdLabel.setTextFill(Color.WHITE);
        // Hitung hold = owned - discard[type]
        Label holdCount = new Label(String.valueOf(owned - discardMap.get(type)));
        holdCount.setFont(FontLoader.pixel(18));
        holdCount.setTextFill(Color.WHITE);
        holdBox.getChildren().addAll(holdLabel, holdCount);

        // Stepper: [-]  Nx  [+]
        HBox stepper = buildStepper(type, owned, holdCount);

        tile.getChildren().addAll(iconBox, name, holdBox, stepper);
        return tile;
    }

    private HBox buildStepper(ResourceType type, int owned, Label holdCountLabel) {
        HBox stepper = new HBox(6);
        stepper.setAlignment(Pos.CENTER);

        Label minus = new Label("−");
        minus.setFont(FontLoader.pixel(16));
        minus.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        minus.setStyle(
            "-fx-background-color: rgba(0,0,0,0.08);" +
            "-fx-background-radius: 4;" +
            "-fx-padding: 1 7 1 7;" +
            "-fx-cursor: hand;"
        );

        Label countLabel = new Label(discardMap.get(type) + "x");
        countLabel.setFont(FontLoader.inter(12));
        countLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        countLabel.setMinWidth(26);
        countLabel.setAlignment(Pos.CENTER);

        Label plus = new Label("+");
        plus.setFont(FontLoader.pixel(16));
        plus.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        plus.setStyle(
            "-fx-background-color: rgba(0,0,0,0.08);" +
            "-fx-background-radius: 4;" +
            "-fx-padding: 1 7 1 7;" +
            "-fx-cursor: hand;"
        );

        // Disable minus jika sudah 0
        updateStepperStyle(minus, plus, type, owned);

        minus.setOnMouseClicked(e -> {
            int current = discardMap.get(type);
            if (current > 0) {
                discardMap.put(type, current - 1);
                countLabel.setText(discardMap.get(type) + "x");
                holdCountLabel.setText(String.valueOf(owned - discardMap.get(type)));
                updateStepperStyle(minus, plus, type, owned);
                refreshCounter();
            }
        });

        plus.setOnMouseClicked(e -> {
            int current = discardMap.get(type);
            int totalSelected = discardMap.values().stream().mapToInt(Integer::intValue).sum();
            if (current < owned && totalSelected < requiredDiscard) {
                discardMap.put(type, current + 1);
                countLabel.setText(discardMap.get(type) + "x");
                holdCountLabel.setText(String.valueOf(owned - discardMap.get(type)));
                updateStepperStyle(minus, plus, type, owned);
                refreshCounter();
            }
        });

        stepper.getChildren().addAll(minus, countLabel, plus);
        return stepper;
    }

    private void updateStepperStyle(Label minus, Label plus, ResourceType type, int owned) {
        int current = discardMap.get(type);
        int total   = discardMap.values().stream().mapToInt(Integer::intValue).sum();

        boolean canMinus = current > 0;
        boolean canPlus  = current < owned && total < requiredDiscard;

        minus.setStyle(
            "-fx-background-color: " + (canMinus ? "rgba(0,0,0,0.10)" : "rgba(0,0,0,0.04)") + ";" +
            "-fx-background-radius: 4;" +
            "-fx-padding: 1 7 1 7;" +
            "-fx-opacity: " + (canMinus ? "1.0" : "0.35") + ";" +
            "-fx-cursor: " + (canMinus ? "hand" : "default") + ";"
        );
        plus.setStyle(
            "-fx-background-color: " + (canPlus ? "rgba(0,0,0,0.10)" : "rgba(0,0,0,0.04)") + ";" +
            "-fx-background-radius: 4;" +
            "-fx-padding: 1 7 1 7;" +
            "-fx-opacity: " + (canPlus ? "1.0" : "0.35") + ";" +
            "-fx-cursor: " + (canPlus ? "hand" : "default") + ";"
        );
    }

    // ── Footer ────────────────────────────────────────────────────────────────

    private HBox buildFooter() {
        HBox footer = new HBox(14);
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(16, 24, 20, 24));

        // Counter label
        counterLabel = new Label("0 / " + requiredDiscard + " Selected");
        counterLabel.setFont(FontLoader.pixel(13));
        counterLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        counterLabel.setStyle(
            "-fx-background-color: rgba(255,255,255,0.7);" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: #D4B870;" +
            "-fx-border-width: 2;" +
            "-fx-border-radius: 8;" +
            "-fx-padding: 8 16 8 16;"
        );
        counterLabel.setPrefWidth(200);
        counterLabel.setAlignment(Pos.CENTER);

        confirmBtn = new BananaButton("Confirm Discard");
        confirmBtn.setPrefWidth(240);
        confirmBtn.setDisable(true);
        confirmBtn.setOnAction(e -> {
            hide();
            if (onConfirm != null) onConfirm.onDiscard(new EnumMap<>(discardMap));
        });

        footer.getChildren().addAll(counterLabel, confirmBtn);
        return footer;
    }

    // ── Update Counter ────────────────────────────────────────────────────────

    private void refreshCounter() {
        int total = discardMap.values().stream().mapToInt(Integer::intValue).sum();
        if (counterLabel != null) {
            counterLabel.setText(total + " / " + requiredDiscard + " Selected");
            boolean done = total == requiredDiscard;
            counterLabel.setStyle(
                "-fx-background-color: " + (done ? "#C8F0A0" : "rgba(255,255,255,0.7)") + ";" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: " + (done ? "#70B040" : "#D4B870") + ";" +
                "-fx-border-width: 2;" +
                "-fx-border-radius: 8;" +
                "-fx-padding: 8 16 8 16;"
            );
        }
        if (confirmBtn != null) {
            confirmBtn.setDisable(total != requiredDiscard);
        }

        // Refresh semua stepper styles
        refreshAllSteppers();
    }

    private void refreshAllSteppers() {
        // Paksa re-render dengan update style minus/plus setiap tile
        // Diimplementasikan lewat re-create tile tidak diperlukan — stepper update
        // sudah dilakukan di handler masing-masing
    }

    // ── Image Helpers ─────────────────────────────────────────────────────────

    private Node loadResourceIcon(ResourceType type, double size) {
        String path = switch (type) {
            case WOOD   -> "/assets/icons/resources/Wood.png";
            case BRICK  -> "/assets/icons/resources/Brick.png";
            case WHEAT  -> "/assets/icons/resources/Wheat.png";
            case ORE    -> "/assets/icons/resources/Rock.png";
            case BANANA -> "/assets/icons/resources/Banana.png";
        };
        return loadIcon(path, size);
    }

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
        Label fb = new Label("📦");
        fb.setStyle("-fx-font-size: " + size * 0.7 + ";");
        return fb;
    }

    // ── Animations ────────────────────────────────────────────────────────────

    private void animateIn(StackPane overlay) {
        overlay.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(200), overlay);
        ft.setToValue(1); ft.play();
        VBox dialog = (VBox) overlay.getChildren().get(0);
        dialog.setTranslateY(-15);
        TranslateTransition tt = new TranslateTransition(Duration.millis(250), dialog);
        tt.setToY(0);
        tt.setInterpolator(Interpolator.SPLINE(0.34, 1.0, 0.64, 1.0));
        tt.play();
    }

    private void animateOut(StackPane overlay, Runnable after) {
        FadeTransition ft = new FadeTransition(Duration.millis(150), overlay);
        ft.setToValue(0);
        ft.setOnFinished(e -> { if (after != null) after.run(); });
        ft.play();
    }
}
