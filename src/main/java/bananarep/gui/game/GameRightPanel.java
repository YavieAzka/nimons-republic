package bananarep.gui.game;

import java.util.List;
import java.util.Map;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.Player;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/**
 * Panel kanan GameScreen: Activity Log, Bank, Player Cards.
 */
public class GameRightPanel {

    private static final String PANEL_BG   = "#FDF6E3";
    private static final String PANEL_DARK = "#2a3a5c";
    private static final String BORDER_COL = "#C8A83A";
    private static final String TEXT_DARK  = "#3B2B0F";

    private final VBox root;
    private VBox activityLog;
    private VBox playerCardsContainer;


    private Label stateInstructionLabel;
    private Label stateDiceLabel;
    private javafx.scene.control.Button setManualDiceButton;

    public GameRightPanel() {
        root = new VBox(12);
        root.setPrefWidth(380);
        root.setMinWidth(340);
        root.setMaxWidth(420);
        root.setPadding(new Insets(16));
        root.setStyle("-fx-background-color: " + PANEL_DARK + ";");

        // 1. Buat Kartu Indikator State Dadu
        VBox stateBox = buildGameStateCard();

        VBox logBox   = buildCard("ACTIVITY LOG", buildActivityLog());
        VBox bankBox  = buildCard("BANK", buildBankPanel());
        Label playersTitle = panelTitle("PLAYERS");
        playerCardsContainer = new VBox(8);

        VBox spacer = new VBox();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        // 2. PASTIKAN stateBox DIMASUKKAN KE DALAM root PALING AWAL
        root.getChildren().addAll(stateBox, logBox, bankBox, playersTitle, playerCardsContainer, spacer);
    }

    public VBox getRoot() { return root; }

    
    // ── Activity Log ──────────────────────────────────────

    private VBox buildActivityLog() {
        activityLog = new VBox(4);
        activityLog.setPadding(new Insets(4));

        ScrollPane scroll = new ScrollPane(activityLog);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(140);
        scroll.setMaxHeight(140);
        scroll.setStyle(
            "-fx-background: transparent;" +
            "-fx-background-color: transparent;" +
            "-fx-border-color: transparent;"
        );

        return new VBox(scroll);
    }

    public void addLog(String text, Color color) {
        Label l = new Label("• " + text);
        l.setFont(FontLoader.inter(10));
            
        String hexColor = String.format("#%02X%02X%02X",
            (int) (color.getRed() * 255),
            (int) (color.getGreen() * 255),
            (int) (color.getBlue() * 255));
            
        // Paksa warna menggunakan setStyle agar tidak tertimpa CSS global yang membuatnya putih
        l.setStyle("-fx-text-fill: " + hexColor + "; -fx-font-weight: bold;");
        l.setWrapText(true);
        
        Platform.runLater(() -> {
            activityLog.getChildren().add(0, l);
            if (activityLog.getChildren().size() > 20)
                activityLog.getChildren().remove(20, activityLog.getChildren().size());
        });
    }

    // ── Bank ──────────────────────────────────────────────

    private GridPane buildBankPanel() {
        GridPane grid = new GridPane();
        grid.setHgap(8); grid.setVgap(6);
        grid.setPadding(new Insets(8));

        String[][] resources = {
            {"/assets/icons/resources/Wood.png",  "Wood",   "19"},
            {"/assets/icons/resources/Brick.png", "Brick",  "19"},
            {"/assets/icons/resources/Wheat.png", "Wheat",  "19"},
            {"/assets/icons/resources/Rock.png",  "Ore",    "19"},
            {"/assets/icons/resources/Banana.png","Banana", "19"},
        };
        for (int i = 0; i < resources.length; i++) {
            ImageView iv = loadIcon(resources[i][0], 20);
            Label name  = new Label(resources[i][1]);
            name.setFont(FontLoader.pixel(9));
            name.setTextFill(Color.web(TEXT_DARK));
            Label count = new Label(resources[i][2]);
            count.setFont(FontLoader.interBold(12));
            count.setTextFill(Color.web(BananaTheme.GOLD_DARK_HEX));
            grid.add(iv, i, 0); grid.add(name, i, 1); grid.add(count, i, 2);
        }
        return grid;
    }

    // ── Player Cards ──────────────────────────────────────

    public void updatePlayerCards(List<Player> players, Player activePlayer, Map<String, Image> minionImages,
                                   GameBoardRenderer renderer) {
        playerCardsContainer.getChildren().clear();
        for (Player p : players) {
            playerCardsContainer.getChildren().add(
                buildPlayerCard(p, activePlayer, minionImages, renderer)
            );
        }
    }

    private HBox buildPlayerCard(Player p, Player activePlayer, Map<String, Image> minionImages,
                                  GameBoardRenderer renderer) {
        HBox card = new HBox(10);
        card.setPadding(new Insets(8, 12, 8, 12));
        card.setAlignment(Pos.CENTER_LEFT);
        
        // Cek apakah pemain ini adalah pemain yang sedang mendapat giliran
        boolean isActive = (activePlayer != null && activePlayer.getName().equals(p.getName()));

        if (isActive) {
            // Gaya untuk pemain aktif (Di-highlight Oranye/Kuning Terang)
            card.setStyle(
                "-fx-background-color: #FFF2C0;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E67E22;" + // Oranye terang
                "-fx-border-radius: 8;" +
                "-fx-border-width: 2.5;" + // Border lebih tebal
                "-fx-effect: dropshadow(three-pass-box, rgba(230,126,34,0.4), 8, 0, 0, 0);" // Efek glow
            );
        } else {
            // Gaya normal (Default)
            card.setStyle(
                "-fx-background-color: " + PANEL_BG + ";" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: " + BORDER_COL + ";" +
                "-fx-border-radius: 8;" +
                "-fx-border-width: 1.5;"
            );
        }

        javafx.scene.Node avatar;
        Image minionImg = minionImages != null ? minionImages.get(p.getColor().name()) : null;
        if (minionImg != null) {
            ImageView iv = new ImageView(minionImg);
            iv.setFitWidth(36); iv.setFitHeight(36);
            avatar = iv;
        } else {
            avatar = new Circle(18, renderer.playerColor(p));
        }

        VBox info = new VBox(2);
        Label name = new Label(p.getName());
        name.setFont(FontLoader.pixel(10));
        // Jika aktif, teks nama juga dibuat lebih mencolok
        name.setTextFill(Color.web(isActive ? "#E67E22" : TEXT_DARK));
        if (isActive) name.setStyle("-fx-font-weight: bold;");

        HBox vpRow = new HBox(4);
        vpRow.setAlignment(Pos.CENTER_LEFT);
        ImageView vpIcon = loadIcon("/assets/icons/others/VictoryPoints.png", 14);
        Label vpLabel = new Label("VP: ?"); // TODO: scoreManager.getScore(p)
        vpLabel.setFont(FontLoader.interBold(11));
        vpLabel.setTextFill(Color.web(BananaTheme.GOLD_DARK_HEX));
        vpRow.getChildren().addAll(vpIcon, vpLabel);

        info.getChildren().addAll(name, vpRow);
        card.getChildren().addAll(avatar, info);
        return card;
    }

    // ── Helpers ───────────────────────────────────────────

    private VBox buildCard(String title, javafx.scene.Node content) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(10, 12, 10, 12));
        card.setStyle(
            "-fx-background-color: " + PANEL_BG + ";" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: " + BORDER_COL + ";" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1.5;"
        );
        card.getChildren().addAll(panelTitle(title), content);
        return card;
    }

    private Label panelTitle(String text) {
        Label l = new Label(text);
        l.setFont(FontLoader.pixel(9));
        l.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        return l;
    }

    private ImageView loadIcon(String path, double size) {
        try {
            var s = GameRightPanel.class.getResourceAsStream(path);
            if (s != null) {
                ImageView iv = new ImageView(new Image(s));
                iv.setFitWidth(size); iv.setFitHeight(size);
                return iv;
            }
        } catch (Exception ignored) {}
        return new ImageView();
    }

    private VBox buildGameStateCard() {
        stateInstructionLabel = new Label("Menunggu permainan dimulai...");
        stateInstructionLabel.setFont(FontLoader.interBold(12));
        // Paksa warna dengan CSS inline agar tidak jadi putih
        stateInstructionLabel.setStyle("-fx-text-fill: " + TEXT_DARK + ";");
        stateInstructionLabel.setWrapText(true);

        stateDiceLabel = new Label("");
        stateDiceLabel.setFont(FontLoader.pixel(28)); 
        // Warna dadu oranye terang
        stateDiceLabel.setStyle("-fx-text-fill: #E67E22; -fx-font-weight: bold;"); 
        stateDiceLabel.setAlignment(Pos.CENTER);
        stateDiceLabel.setMaxWidth(Double.MAX_VALUE);

        setManualDiceButton = new javafx.scene.control.Button("SET MANUAL");
        setManualDiceButton.setFont(FontLoader.pixel(8));
        setManualDiceButton.getStyleClass().add("action-button");
        setManualDiceButton.setStyle("-fx-padding: 4 8 4 8; -fx-font-size: 10px;");

        VBox content = new VBox(8);
        content.setAlignment(Pos.CENTER);
        content.getChildren().addAll(stateInstructionLabel, stateDiceLabel, setManualDiceButton);

        return buildCard("CURRENT STATE", content);
    }

    public void setGameInstruction(String text) {
        if (stateInstructionLabel != null) {
            Platform.runLater(() -> stateInstructionLabel.setText(text));
        }
    }

    public void setDiceAnimation(String text) {
        if (stateDiceLabel != null) {
            Platform.runLater(() -> stateDiceLabel.setText(text));
        }
    }

    public javafx.scene.control.Button getSetManualDiceButton() {
        return setManualDiceButton;
    }
}