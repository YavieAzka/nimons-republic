package bananarep.gui.game;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.Player;
import bananarep.model.board.ResourceType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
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

    private final HBox root;

    // Labels yang perlu diupdate
    private Label woodCount, brickCount, wheatCount, oreCount, bananaCount, cardCountLabel;
    private Label timerLabel, phaseLabel, statusLabel, activePlayerLabel;
    private Circle activePlayerDot;

    // Buttons
    public Button rollDiceButton, tradeButton, buildRoadButton;
    public Button buildWatchtowerButton, upgradeLabButton, buyCardButton, endTurnButton;
    
    private ImageView roadIconIv, watchtowerIconIv, labIconIv;

    public GameBottomBar() {
        root = new HBox(12);
        root.setPadding(new Insets(12, 20, 12, 20));
        root.setAlignment(Pos.CENTER_LEFT);
        root.setStyle(
            "-fx-background-color: " + PANEL_BG + ";" +
            "-fx-border-color: " + BORDER_COL + ";" +
            "-fx-border-width: 2 0 0 0;"
        );

        HBox resourceBar = buildResourceBar();
        HBox spacerL = new HBox(); HBox.setHgrow(spacerL, Priority.ALWAYS);
        VBox centerInfo  = buildCenterInfo();
        HBox spacerR = new HBox(); HBox.setHgrow(spacerR, Priority.ALWAYS);
        HBox actionButtons = buildActionButtons();

        root.getChildren().addAll(resourceBar, spacerL, centerInfo, spacerR, actionButtons);
    }

    public HBox getRoot() { return root; }

    // ── Resource Bar ──────────────────────────────────────

    private HBox buildResourceBar() {
        HBox bar = new HBox(6);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(6, 12, 6, 12));
        bar.setStyle(
            "-fx-background-color: rgba(255,255,255,0.7);" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: " + BORDER_COL + ";" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1.5;"
        );

        String[][] res = {
            {"/assets/icons/resources/Wood.png",  "0"},
            {"/assets/icons/resources/Brick.png", "0"},
            {"/assets/icons/resources/Wheat.png", "0"},
            {"/assets/icons/resources/Rock.png",  "0"},
            {"/assets/icons/resources/Banana.png","0"},
        };

        Label[] counts = new Label[5];
        for (int i = 0; i < res.length; i++) {
            VBox cell = new VBox(2);
            cell.setAlignment(Pos.CENTER);
            ImageView iv = loadIcon(res[i][0], 28);
            counts[i] = new Label(res[i][1]);
            counts[i].setFont(FontLoader.interBold(13));
            counts[i].setTextFill(Color.web(TEXT_DARK));
            cell.getChildren().addAll(iv, counts[i]);
            bar.getChildren().add(cell);
            if (i < res.length - 1) {
                Label sep = new Label("|");
                sep.setTextFill(Color.web(BORDER_COL));
                bar.getChildren().add(sep);
            }
        }
        woodCount = counts[0]; brickCount = counts[1]; wheatCount = counts[2];
        oreCount  = counts[3]; bananaCount = counts[4];

        // Cards
        VBox cardCell = new VBox(2);
        cardCell.setAlignment(Pos.CENTER);
        ImageView cardIv = loadIcon("/assets/icons/others/CardIcon.png", 28);
        cardCountLabel = new Label("0");
        cardCountLabel.setFont(FontLoader.interBold(13));
        cardCountLabel.setTextFill(Color.web(TEXT_DARK));
        cardCell.getChildren().addAll(cardIv, cardCountLabel);
        Label sep = new Label("|");
        sep.setTextFill(Color.web(BORDER_COL));
        bar.getChildren().addAll(sep, cardCell);

        return bar;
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

        box.getChildren().addAll(
            rollDiceButton, tradeButton, buildRoadButton,
            buildWatchtowerButton, upgradeLabButton, buyCardButton,
            endTurnButton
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