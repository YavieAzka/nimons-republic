package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.components.DialogButton;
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

public class DiscardDialogController {

    private final Pane overlayHost;
    private final RobberManager robberManager;
    private final Player player;
    private final int diceRoll;
    private final DiscardCallback onConfirm;
    private final int requiredDiscard;
    private final Map<ResourceType, Integer> discardMap = new EnumMap<>(ResourceType.class);

    private DialogButton counterLabel;
    private DialogButton confirmBtn;
    private StackPane overlayPane;

    @FunctionalInterface
    public interface DiscardCallback {
        void onDiscard(Map<ResourceType, Integer> discardMap);
    }

    public DiscardDialogController(Pane overlayHost,
            RobberManager robberManager,
            Player player,
            int diceRoll,
            DiscardCallback onConfirm) {
        this.overlayHost = overlayHost;
        this.robberManager = robberManager;
        this.player = player;
        this.diceRoll = diceRoll;
        this.onConfirm = onConfirm;
        this.requiredDiscard = player.getTotalResourceCount() / 2;
        for (ResourceType r : ResourceType.values())
            discardMap.put(r, 0);
    }

    public void show() {
        overlayPane = buildOverlay();
        overlayHost.getChildren().add(overlayPane);
        animateIn(overlayPane);
    }

    public void hide() {
        if (overlayPane != null)
            animateOut(overlayPane, () -> overlayHost.getChildren().remove(overlayPane));
    }

    private StackPane buildOverlay() {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.60);");

        VBox dialog = new VBox(0);
        dialog.setMaxWidth(780);
        // Kunci: dialog hanya sebesar kontennya, tidak stretch ke parent
        dialog.setMaxHeight(Region.USE_PREF_SIZE);
        dialog.setStyle(
                "-fx-background-color: #FEFCE8;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 3;" +
                        "-fx-border-radius: 16;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.45), 28, 0, 0, 8);");

        dialog.getChildren().addAll(buildHeader(), buildBody(), buildFooter());

        StackPane.setAlignment(dialog, Pos.CENTER);
        // StackPane.setMargin(dialog, new Insets(20, 0, 20, 0));
        overlay.getChildren().add(dialog);
        return overlay;
    }

    private HBox buildHeader() {
        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 24, 14, 24));
        header.setStyle(
                "-fx-background-color: " + BananaTheme.HEADER_BG_HEX + ";" + "-fx-background-radius: 13 13 0 0;");

        Node warn = loadIcon("/assets/icons/others/HandLimitExceedHeader.png", 38);

        javafx.scene.text.Text title = new javafx.scene.text.Text("Hand Limit Exceeded!");
        title.setFont(FontLoader.pixel(26));
        title.setFill(Color.web(BananaTheme.GOLD_HEX));
        title.setStyle("-fx-stroke: #A07810; -fx-stroke-width: 0.8px;");

        header.getChildren().addAll(warn, title);
        return header;
    }

    private VBox buildBody() {
        VBox body = new VBox(16);
        body.setAlignment(Pos.CENTER);
        body.setPadding(new Insets(16, 24, 12, 24));

        int total = player.getTotalResourceCount();
        Label desc = new Label(
                "A " + diceRoll + " was rolled. You have " + total + " cards. You must discard " + requiredDiscard);
        desc.setFont(FontLoader.interBold(14));
        desc.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        desc.setAlignment(Pos.CENTER);
        desc.setMaxWidth(Double.MAX_VALUE);

        body.getChildren().addAll(desc, buildResourceRow());
        return body;
    }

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
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 6, 0, 0, 2);");

        Node icon = loadResourceIcon(type, 48);
        StackPane iconBox = new StackPane(icon);

        Label name = new Label(type.name().charAt(0) + type.name().substring(1).toLowerCase());
        name.setFont(FontLoader.pixel(12));
        name.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        VBox holdBox = new VBox(2);
        holdBox.setAlignment(Pos.CENTER);
        holdBox.setStyle(
                "-fx-background-color: #C8A030;" +
                        "-fx-background-radius: 6;" +
                        "-fx-padding: 4 10 4 10;");
        Label holdLabel = new Label("Hold:");
        holdLabel.setFont(FontLoader.pixel(9));
        holdLabel.setTextFill(Color.WHITE);
        Label holdCount = new Label(String.valueOf(owned - discardMap.get(type)));
        holdCount.setFont(FontLoader.pixel(18));
        holdCount.setTextFill(Color.WHITE);
        holdBox.getChildren().addAll(holdLabel, holdCount);

        tile.getChildren().addAll(iconBox, name, holdBox, buildStepper(type, owned, holdCount));
        return tile;
    }

    private HBox buildStepper(ResourceType type, int owned, Label holdCountLabel) {
        HBox stepper = new HBox(6);
        stepper.setAlignment(Pos.CENTER);

        Label minus = new Label("−");
        minus.setFont(FontLoader.pixel(16));
        minus.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        Label countLabel = new Label(discardMap.get(type) + "x");
        countLabel.setFont(FontLoader.inter(12));
        countLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        countLabel.setMinWidth(26);
        countLabel.setAlignment(Pos.CENTER);

        Label plus = new Label("+");
        plus.setFont(FontLoader.pixel(16));
        plus.setTextFill(Color.web(BananaTheme.BROWN_HEX));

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
        int total = discardMap.values().stream().mapToInt(Integer::intValue).sum();
        boolean canMinus = current > 0;
        boolean canPlus = current < owned && total < requiredDiscard;

        minus.setStyle(
                "-fx-background-color: " + (canMinus ? "rgba(0,0,0,0.10)" : "rgba(0,0,0,0.04)") + ";" +
                        "-fx-background-radius: 4;" +
                        "-fx-padding: 1 7 1 7;" +
                        "-fx-opacity: " + (canMinus ? "1.0" : "0.35") + ";" +
                        "-fx-cursor: " + (canMinus ? "hand" : "default") + ";");
        plus.setStyle(
                "-fx-background-color: " + (canPlus ? "rgba(0,0,0,0.10)" : "rgba(0,0,0,0.04)") + ";" +
                        "-fx-background-radius: 4;" +
                        "-fx-padding: 1 7 1 7;" +
                        "-fx-opacity: " + (canPlus ? "1.0" : "0.35") + ";" +
                        "-fx-cursor: " + (canPlus ? "hand" : "default") + ";");
    }

    private HBox buildFooter() {
        HBox footer = new HBox(14);
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(12, 24, 16, 24));

        counterLabel = new DialogButton("0 / " + requiredDiscard + " Selected");
        counterLabel.setPrefWidth(200);
        counterLabel.setMouseTransparent(true);

        confirmBtn = new DialogButton("CONFIRM DISCARD");
        confirmBtn.setPrefWidth(240);
        confirmBtn.setDisable(true);
        confirmBtn.setOnAction(e -> {
            hide();
            if (onConfirm != null)
                onConfirm.onDiscard(new EnumMap<>(discardMap));
        });

        footer.getChildren().addAll(counterLabel, confirmBtn);
        return footer;
    }

    private void refreshCounter() {
        int total = discardMap.values().stream().mapToInt(Integer::intValue).sum();
        if (counterLabel != null) {
            counterLabel.setText(total + " / " + requiredDiscard + " Selected");
            counterLabel.applyStyle(false);
        }
        if (confirmBtn != null)
            confirmBtn.setDisable(total != requiredDiscard);
    }

    private Node loadResourceIcon(ResourceType type, double size) {
        String path = switch (type) {
            case WOOD -> "/assets/icons/resources/Wood.png";
            case BRICK -> "/assets/icons/resources/Brick.png";
            case WHEAT -> "/assets/icons/resources/Wheat.png";
            case ORE -> "/assets/icons/resources/Rock.png";
            case BANANA -> "/assets/icons/resources/Banana.png";
        };
        return loadIcon(path, size);
    }

    private Node loadIcon(String path, double size) {
        try {
            var stream = getClass().getResourceAsStream(path);
            if (stream != null) {
                ImageView iv = new ImageView(new Image(stream));
                iv.setFitWidth(size);
                iv.setFitHeight(size);
                iv.setPreserveRatio(true);
                return iv;
            }
        } catch (Exception ignored) {
        }
        Label fb = new Label("📦");
        fb.setStyle("-fx-font-size: " + size * 0.7 + ";");
        return fb;
    }

    private void animateIn(StackPane overlay) {
        overlay.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(200), overlay);
        ft.setToValue(1);
        ft.play();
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
        ft.setOnFinished(e -> {
            if (after != null)
                after.run();
        });
        ft.play();
    }
}