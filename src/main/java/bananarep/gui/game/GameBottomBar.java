package bananarep.gui.game;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.Player;
import bananarep.model.board.ResourceType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/**
 * Bottom bar GameScreen: resource bar, timer, action buttons.
 */
public class GameBottomBar {

    private static final String PANEL_BG   = "#FDF6E3";
    private static final String BORDER_COL = "#C8A83A";
    private static final String TEXT_DARK  = "#3B2B0F";

    private final StackPane stackRoot;
    private final HBox root;
    private final Pane botOverlay;

    // Labels yang perlu diupdate
    private Label woodCount, brickCount, wheatCount, oreCount, bananaCount, cardCountLabel;
    private Label timerLabel, phaseLabel, statusLabel, activePlayerLabel;
    private Circle activePlayerDot;

    // Buttons
    public Button rollDiceButton, tradeButton, buildRoadButton;
    public Button buildWatchtowerButton, upgradeLabButton, buyCardButton, endTurnButton;
    public Button settingsButton;
    
    private ImageView roadIconIv, watchtowerIconIv, labIconIv;

    public GameBottomBar() {
        stackRoot = new StackPane();
        
        root = new HBox(12);
        root.setPadding(new Insets(12, 20, 12, 20));
        root.setAlignment(Pos.CENTER_LEFT);
        root.setStyle(
            "-fx-background-color: " + PANEL_BG + ";" +
            "-fx-border-color: " + BORDER_COL + ";" +
            "-fx-border-width: 2 0 0 0;"
        );

        botOverlay = new Pane();
        botOverlay.setStyle("-fx-background-color: rgba(0, 0, 0, 0.3); -fx-background-radius: 5;");
        botOverlay.setVisible(false);
        botOverlay.setMouseTransparent(false); // Blocks clicks

        HBox resourceBar = buildResourceBar();
        HBox spacerL = new HBox(); HBox.setHgrow(spacerL, Priority.ALWAYS);
        VBox centerInfo  = buildCenterInfo();
        HBox spacerR = new HBox(); HBox.setHgrow(spacerR, Priority.ALWAYS);
        HBox actionButtons = buildActionButtons();

        root.getChildren().addAll(resourceBar, spacerL, centerInfo, spacerR, actionButtons);
        
        stackRoot.getChildren().addAll(root, botOverlay);
        
        setupTooltips();
    }

    private void setupTooltips() {
        addBuildTooltip(buildRoadButton, "Build Transport Pipe", 
            new ResourceCost(1, 1, 0, 0, 0));
        addBuildTooltip(buildWatchtowerButton, "Build Watchtower", 
            new ResourceCost(1, 1, 1, 0, 1));
        addBuildTooltip(upgradeLabButton, "Upgrade to Laboratory", 
            new ResourceCost(0, 0, 2, 3, 0));
        addBuildTooltip(buyCardButton, "Buy Experiment Card", 
            new ResourceCost(0, 0, 1, 1, 1));
    }

    private static class ResourceCost {
        int wood, brick, wheat, ore, banana;
        ResourceCost(int w, int br, int wh, int o, int ba) {
            this.wood = w; this.brick = br; this.wheat = wh; this.ore = o; this.banana = ba;
        }
    }

    private void addBuildTooltip(Button btn, String title, ResourceCost cost) {
        Tooltip tt = new Tooltip();
        VBox box = new VBox(8);
        box.setPadding(new Insets(10));
        box.setStyle("-fx-background-color: #3B2B0F; -fx-background-radius: 8; -fx-border-color: #C8A83A; -fx-border-width: 2; -fx-border-radius: 8;");
        
        Label titleLbl = new Label(title);
        titleLbl.setFont(FontLoader.interBold(13));
        titleLbl.setTextFill(Color.web(BananaTheme.GOLD_HEX));
        
        HBox costRow = new HBox(12);
        costRow.setAlignment(Pos.CENTER_LEFT);
        
        if (cost.wood > 0) costRow.getChildren().add(miniRes("/assets/icons/resources/Wood.png", cost.wood));
        if (cost.brick > 0) costRow.getChildren().add(miniRes("/assets/icons/resources/Brick.png", cost.brick));
        if (cost.wheat > 0) costRow.getChildren().add(miniRes("/assets/icons/resources/Wheat.png", cost.wheat));
        if (cost.ore > 0) costRow.getChildren().add(miniRes("/assets/icons/resources/Rock.png", cost.ore));
        if (cost.banana > 0) costRow.getChildren().add(miniRes("/assets/icons/resources/Banana.png", cost.banana));
        
        box.getChildren().addAll(titleLbl, costRow);
        tt.setGraphic(box);
        tt.setShowDelay(javafx.util.Duration.millis(100));
        tt.setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        btn.setTooltip(tt);
    }

    private HBox miniRes(String iconPath, int amount) {
        ImageView iv = loadIcon(iconPath, 18);
        Label lbl = new Label("x" + amount);
        lbl.setFont(FontLoader.interBold(13));
        lbl.setTextFill(Color.WHITE);
        HBox hb = new HBox(4, iv, lbl);
        hb.setAlignment(Pos.CENTER_LEFT);
        return hb;
    }

    public StackPane getRoot() { return stackRoot; }

    public void setBotTurn(boolean isBot) {
        botOverlay.setVisible(isBot);
        if (isBot) {
            disableAllActionButtons();
            statusLabel.setText("Bot is thinking...");
        } else {
            // Restore status label or clear it
            if (statusLabel.getText().equals("Bot is thinking...")) {
                statusLabel.setText("Your turn!");
            }
        }
    }

    // ── Resource Bar ──────────────────────────────────────

    private HBox buildResourceBar() {
        HBox bar = new HBox(8);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 15, 8, 15));
        bar.setStyle(
            "-fx-background-color: #E8D090;" +
            "-fx-background-radius: 12;" +
            "-fx-border-color: #B8956A;" +
            "-fx-border-radius: 12;" +
            "-fx-border-width: 1.5;"
        );

        String[] iconPaths = {
            "/assets/icons/resources/Wood.png",
            "/assets/icons/resources/Brick.png",
            "/assets/icons/resources/Wheat.png",
            "/assets/icons/resources/Rock.png",
            "/assets/icons/resources/Banana.png",
        };
        String[] labels = {"WOOD", "BRICK", "WHEAT", "ORE", "BANANA"};
        String[] sqFills = {"#EDE0C4", "#F0D4B4", "#F5EDD6", "#E8E8F0", "#FFF5CC"};
        String[] sqBorders = {"#B8956A", "#C87840", "#D4B84A", "#A0A0B0", "#E8C840"};
        String[] badgeColors = {"#8B6340", "#A05020", "#A08020", "#707090", "#C8A000"};

        Label[] countRefs = new Label[5];

        for (int i = 0; i < iconPaths.length; i++) {
            Label[] ref = new Label[1];
            javafx.scene.layout.StackPane square = buildSquareWithRef(
                iconPaths[i], sqFills[i], sqBorders[i], badgeColors[i], 0, ref
            );
            countRefs[i] = ref[0];

            Label nameLabel = new Label(labels[i]);
            nameLabel.setFont(FontLoader.pixel(7));
            nameLabel.setTextFill(Color.web(TEXT_DARK));

            VBox cell = new VBox(2, square, nameLabel);
            cell.setAlignment(Pos.CENTER);
            bar.getChildren().add(cell);
        }

        woodCount = countRefs[0];
        brickCount = countRefs[1];
        wheatCount = countRefs[2];
        oreCount = countRefs[3];
        bananaCount = countRefs[4];

        return bar;
    }

    private javafx.scene.layout.StackPane buildSquareWithRef(String iconPath,
                                                             String squareFill, String borderColor,
                                                             String badgeColor,
                                                             int count, Label[] labelOut) {
        final double SIZE = 36;
        final double BADGE_R = 9;

        javafx.scene.shape.Rectangle bg = new javafx.scene.shape.Rectangle(SIZE, SIZE);
        bg.setArcWidth(8); bg.setArcHeight(8);
        bg.setFill(Color.web(squareFill));
        bg.setStroke(Color.web(borderColor));
        bg.setStrokeWidth(1.8);

        ImageView iconNode = loadIcon(iconPath, 22);
        javafx.scene.layout.StackPane.setAlignment(iconNode, Pos.CENTER);

        Circle badgeCircle = new Circle(BADGE_R, Color.web(badgeColor));
        badgeCircle.setStroke(Color.web(PANEL_BG));
        badgeCircle.setStrokeWidth(1.2);

        Label badgeLabel = new Label(String.valueOf(count));
        badgeLabel.setFont(FontLoader.interBold(10));
        badgeLabel.setStyle("-fx-text-fill: white;");
        if (labelOut != null) labelOut[0] = badgeLabel;

        javafx.scene.layout.StackPane badge = new javafx.scene.layout.StackPane(badgeCircle, badgeLabel);
        badge.setPrefSize(BADGE_R * 2, BADGE_R * 2);
        badge.setMaxSize(BADGE_R * 2, BADGE_R * 2);
        badge.setAlignment(Pos.CENTER);
        javafx.scene.layout.StackPane.setAlignment(badge, Pos.TOP_RIGHT);
        badge.setTranslateX(7);
        badge.setTranslateY(-7);

        javafx.scene.layout.StackPane square = new javafx.scene.layout.StackPane();
        square.setPrefSize(SIZE, SIZE);
        square.setMaxSize(SIZE, SIZE);
        square.getChildren().addAll(bg, iconNode, badge);
        return square;
    }

    // ── Center Info (turn + timer) ─────────────────────────

    private VBox buildCenterInfo() {
        VBox center = new VBox(4);
        center.setAlignment(Pos.CENTER);

        HBox turnRow = new HBox(10);
        turnRow.setAlignment(Pos.CENTER);

        activePlayerDot = new Circle(8, Color.web(BananaTheme.GOLD_HEX));
        activePlayerLabel = new Label("Your Turn");
        activePlayerLabel.setFont(FontLoader.pixel(13));
        activePlayerLabel.setTextFill(Color.web(TEXT_DARK));

        HBox timerBox = new HBox(4);
        timerBox.setAlignment(Pos.CENTER);
        timerBox.setPadding(new Insets(4, 14, 4, 14));
        timerBox.setStyle(
            "-fx-background-color: " + BananaTheme.BROWN_HEX + ";" +
            "-fx-background-radius: 20;"
        );
        timerLabel = new Label("01:30");
        timerLabel.setFont(FontLoader.interBold(22));
        timerLabel.setTextFill(Color.web(BananaTheme.GOLD_HEX));
        timerBox.getChildren().add(timerLabel);

        turnRow.getChildren().addAll(activePlayerDot, activePlayerLabel, timerBox);

        phaseLabel = new Label("SETUP");
        phaseLabel.setFont(FontLoader.pixel(9));
        phaseLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        statusLabel = new Label("Roll the dice");
        statusLabel.setFont(FontLoader.inter(10));
        statusLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        statusLabel.setStyle("-fx-font-style: italic;");

        center.getChildren().addAll(turnRow, phaseLabel, statusLabel);
        return center;
    }

    // ── Action Buttons ────────────────────────────────────

    private HBox buildActionButtons() {
        HBox box = new HBox(8);
        box.setAlignment(Pos.CENTER_RIGHT);

        // Alih-alih mengirim warna HEX, kita kirimkan nama class spesifiknya
        rollDiceButton        = actionBtn("🎲", "ROLL",     "roll-button", true);
        tradeButton           = actionBtn("🔄", "TRADE",    "trade-button", false);
        
        roadIconIv = loadIcon("/assets/icons/others/RoadIcon.png", 24);
        buildRoadButton       = actionBtn(roadIconIv, "ROAD",     "road-button", false);
        
        watchtowerIconIv = loadIcon("/assets/buildings/watchtower/RedWatchtower.png", 24);
        buildWatchtowerButton = actionBtn(watchtowerIconIv, "WATCH",    "watch-button", false);
        
        labIconIv = loadIcon("/assets/buildings/laboratory/RedLab.png", 24);
        upgradeLabButton      = actionBtn(labIconIv, "LAB",      "lab-button", false);
        
        buyCardButton         = actionBtn("🃏", "CARD",     "card-button", false);
        endTurnButton         = actionBtn("▶", "END TURN", "end-turn-button", false);

        settingsButton        = actionBtn("⚙", "SETTING", "settings-button", true);

        box.getChildren().addAll(
            rollDiceButton, tradeButton, buildRoadButton,
            buildWatchtowerButton, upgradeLabButton, buyCardButton,
            endTurnButton, settingsButton
        );
        return box;
    }

    private Button actionBtn(String icon, String text, String specificClass, boolean enabled) {
        Button btn = new Button(icon + "\n" + text);
        return styleActionBtn(btn, specificClass, enabled);
    }

    private Button actionBtn(javafx.scene.Node graphic, String text, String specificClass, boolean enabled) {
        VBox content = new VBox(2, graphic, new Label(text));
        content.setAlignment(Pos.CENTER);
        ((Label)content.getChildren().get(1)).setFont(FontLoader.pixel(8));
        
        Button btn = new Button();
        btn.setGraphic(content);
        return styleActionBtn(btn, specificClass, enabled);
    }

    private Button styleActionBtn(Button btn, String specificClass, boolean enabled) {
        btn.setFont(FontLoader.pixel(8));
        btn.setDisable(!enabled);
        btn.setPrefSize(62, 56);
        btn.getStyleClass().addAll("action-button", specificClass);
        return btn;
    }

    // ── Public update methods ──────────────────────────────

    public void updateTimerLabel(String text, Color color) {
        timerLabel.setText(text);
        timerLabel.setTextFill(color);
    }

    public void setPhase(String phase)   { phaseLabel.setText(phase); }
    public void setStatus(String status) { statusLabel.setText(status); }

    public void setActivePlayer(String name, Color color) {
        activePlayerLabel.setText(name + "'s Turn");
        activePlayerDot.setFill(color);
        
        if (roadIconIv != null) {
            bananarep.gui.utils.ImageUtils.applyColorTint(roadIconIv, color);
        }
        if (watchtowerIconIv != null) {
            bananarep.gui.utils.ImageUtils.applyColorTint(watchtowerIconIv, color);
        }
        if (labIconIv != null) {
            bananarep.gui.utils.ImageUtils.applyColorTint(labIconIv, color);
        }
    }

    public void updateResourceHUD(Player p) {
        if (p == null) return;
        woodCount.setText(String.valueOf(p.getResourceCount(ResourceType.WOOD)));
        brickCount.setText(String.valueOf(p.getResourceCount(ResourceType.BRICK)));
        wheatCount.setText(String.valueOf(p.getResourceCount(ResourceType.WHEAT)));
        oreCount.setText(String.valueOf(p.getResourceCount(ResourceType.ORE)));
        bananaCount.setText(String.valueOf(p.getResourceCount(ResourceType.BANANA)));
        
        try {
            int cards = p.getExperimentCardsInHand().size();
            cardCountLabel.setText(String.valueOf(cards));
        } catch (Exception ignored) {}
    }

    public void updateButtonStates(boolean rollDone) {
        rollDiceButton.setDisable(rollDone);
        tradeButton.setDisable(!rollDone);
        buildRoadButton.setDisable(!rollDone);
        buildWatchtowerButton.setDisable(!rollDone);
        upgradeLabButton.setDisable(!rollDone);
        buyCardButton.setDisable(!rollDone);
        endTurnButton.setDisable(!rollDone);
    }

    /**
     * Update build buttons based on whether the player can afford them.
     */
    public void updateBuildButtons(boolean canRoad, boolean canSettlement, boolean canCity, boolean canBuyCard) {
        // Only update if it's the right phase (roll is done)
        if (rollDiceButton.isDisable()) {
            buildRoadButton.setDisable(!canRoad);
            buildWatchtowerButton.setDisable(!canSettlement);
            upgradeLabButton.setDisable(!canCity);
            // Buy card button is always enabled to allow viewing hand
            buyCardButton.setDisable(false);
        }
    }

    public void enableBuildAndTradeButtons() {
        rollDiceButton.setDisable(true);
        tradeButton.setDisable(false);
        buildRoadButton.setDisable(false);
        buildWatchtowerButton.setDisable(false);
        upgradeLabButton.setDisable(false);
        buyCardButton.setDisable(false);
        endTurnButton.setDisable(false);
        setPhase("BUILD / TRADE");
    }

    // ── Helpers ───────────────────────────────────────────

    private ImageView loadIcon(String path, double size) {
        try {
            var s = GameBottomBar.class.getResourceAsStream(path);
            if (s != null) {
                ImageView iv = new ImageView(new Image(s));
                iv.setFitWidth(size); iv.setFitHeight(size);
                return iv;
            }
        } catch (Exception ignored) {}
        return new ImageView();
    }

    public void disableAllActionButtons() {
        rollDiceButton.setDisable(true);
        tradeButton.setDisable(true);
        buildRoadButton.setDisable(true);
        buildWatchtowerButton.setDisable(true);
        upgradeLabButton.setDisable(true);
        buyCardButton.setDisable(true);
        endTurnButton.setDisable(true);
    }
}