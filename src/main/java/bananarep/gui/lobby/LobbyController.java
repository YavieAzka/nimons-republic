package bananarep.gui.lobby;

import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.Set;

import bananarep.gui.SceneManager;
import bananarep.gui.assets.FontLoader;
import bananarep.gui.components.BananaButton;
import bananarep.gui.game.GameScreen;
import bananarep.interfaces.MapGeneratorPlugin;
import bananarep.interfaces.Player;
import bananarep.interfaces.PlayerStrategy;
import bananarep.model.player.PlayerColor;
import bananarep.plugin.BotPluginLoader;
import bananarep.plugin.MapPluginLoader;
import bananarep.plugin.PluginLoadException;
import javafx.animation.RotateTransition;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeType;
import javafx.stage.FileChooser;
import javafx.util.Duration;

public class LobbyController implements Initializable {

    // ── FXML nodes ───────────────────────────────────────────────────
    @FXML private AnchorPane rootPane;
    @FXML private StackPane  bgPane;
    @FXML private VBox       mainLayout;
    @FXML private HBox titleRow;

    // Session panel
    @FXML private VBox      sessionPanel;
    @FXML private Label     sessionTitle, numPlayersLabel, playersNameLabel;
    @FXML private ComboBox<String> playerCountCombo;

    @FXML private HBox player1Row, player2Row, player3Row, player4Row;
    @FXML private TextField player1Name, player2Name, player3Name, player4Name;
    @FXML private HBox p1ColorBox, p2ColorBox, p3ColorBox, p4ColorBox;
    @FXML private HBox p1ToggleBox, p2ToggleBox, p3ToggleBox, p4ToggleBox;
    @FXML private Label p1Index, p2Index, p3Index, p4Index;

    // Plugin panel
    @FXML private VBox  pluginPanel;
    @FXML private Label pluginTitle, envDataLabel, autoLabel, pluginSummaryLabel;
    @FXML private HBox  mapPluginContainer, botPluginContainer;
    @FXML private VBox  actionButtonsBox;

    // Dynamic Separator Lines from FXML
    @FXML private javafx.scene.shape.Line sessionLine;
    @FXML private javafx.scene.shape.Line pluginLine;
    @FXML private javafx.scene.shape.Line summaryLine;

    // ── State ────────────────────────────────────────────────────────
    private final String[] playerTypes  = {"HUMAN", "HUMAN", "HUMAN", "OFF"};
    private final String[] selectedColors = {"RED", "BLUE", "GREEN", "YELLOW"};
    private final BananaButton[] typeToggles = new BananaButton[4];

    private MapGeneratorPlugin loadedMapPlugin = null;
    private PlayerStrategy     loadedBotPlugin = null;
    private int playerCount = 3;

    private Label mapStatusLabel, mapPlusLabel, mapTitleLabel;
    private Label botStatusLabel, botPlusLabel, botTitleLabel;
    private HBox  mapPluginBox,   botPluginBox;

    // ── Colors ───────────────────────────────────────────────────────
    private static final String[] COLOR_HEX  = {"#E15252","#3B7FD4","#43A047","#E4A813"};
    private static final String[] COLOR_NAMES = {"RED","BLUE","GREEN","YELLOW"};

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        attachCss();
        buildBackground();
        buildTitle();
        stylePanel(sessionPanel);
        stylePanel(pluginPanel);
        styleLabels();
        buildPlayerCountCombo();
        buildAllPlayerRows();
        buildPluginButtons();
        buildActionButtons();
        updateSummaryLabel();
        
        mainLayout.setSpacing(24);
        mainLayout.setAlignment(javafx.geometry.Pos.TOP_CENTER);
        mainLayout.setStyle("-fx-background-color: transparent;");

        // Dynamic Line Bindings: Automatically resizes dividers when panels stretch
        sessionLine.endXProperty().bind(sessionPanel.widthProperty().subtract(80));
        pluginLine.endXProperty().bind(pluginPanel.widthProperty().subtract(72));
        summaryLine.endXProperty().bind(pluginPanel.widthProperty().subtract(72));
    }

    private void attachCss() {
        rootPane.sceneProperty().addListener((obs, old, scene) -> {
            if (scene != null) {
                String css = Objects.requireNonNull(getClass().getResource("/css/style.css")).toExternalForm();
                if (!scene.getStylesheets().contains(css))
                    scene.getStylesheets().add(css);
            }
        });
    }

    private void buildBackground() {
        try {
            ImageView bg = new ImageView(new Image(
                Objects.requireNonNull(getClass().getResourceAsStream("/assets/background/LobbyScreen.png"))
            ));
            bg.fitWidthProperty().bind(rootPane.widthProperty());
            bg.fitHeightProperty().bind(rootPane.heightProperty());
            bg.setPreserveRatio(false);
            bgPane.getChildren().add(bg);
        } catch (Exception e) {
            bgPane.setStyle("-fx-background-color: #D3EEFF;");
        }
    }

    private void buildTitle() {
        Image bananaImg = null;
        try {
            var stream = getClass().getResourceAsStream("/assets/icons/others/BananaTitle.png");
            if (stream != null) bananaImg = new Image(stream);
        } catch (Exception ignored) {}

        javafx.scene.Node bananaL, bananaR;
        if (bananaImg != null) {
            ImageView ivL = new ImageView(bananaImg);
            ivL.setFitWidth(110); ivL.setFitHeight(110); 
            ivL.setScaleX(-1);
            ivL.setPreserveRatio(true);
            ivL.setSmooth(true);
            bananaL = ivL;
            
            ImageView ivR = new ImageView(bananaImg);
            ivR.setFitWidth(110); ivR.setFitHeight(110); 
            ivR.setPreserveRatio(true);
            ivR.setSmooth(true);
            bananaR = ivR;
        } else {
            Label lEmoji = new Label("🍌"); lEmoji.setStyle("-fx-font-size: 80;"); bananaL = lEmoji;
            Label rEmoji = new Label("🍌"); rEmoji.setStyle("-fx-font-size: 80;"); bananaR = rEmoji;
        }

        javafx.scene.text.Text title = new javafx.scene.text.Text("GAME LOBBY");
        title.setFont(FontLoader.pixelBold(90)); 
        title.setFill(Color.web("#FFD966"));
        title.setStroke(Color.web("#D4A017"));
        title.setStrokeWidth(4);
        title.setStrokeType(StrokeType.OUTSIDE);
        title.setEffect(new DropShadow(BlurType.THREE_PASS_BOX, Color.web("#8B6914"), 6, 0, 4, 4));

        titleRow.getChildren().clear();
        titleRow.getChildren().addAll(bananaL, title, bananaR);
        titleRow.setSpacing(25);
        titleRow.setAlignment(Pos.CENTER);
        titleRow.setPadding(new Insets(35, 0, 5, 0));

        wiggle(bananaL, 0);
        wiggle(bananaR, 400);
    }

    private void wiggle(javafx.scene.Node node, int delayMs) {
        RotateTransition rt = new RotateTransition(Duration.millis(900), node);
        rt.setFromAngle(-12);
        rt.setToAngle(12);
        rt.setCycleCount(javafx.animation.Animation.INDEFINITE);
        rt.setAutoReverse(true);
        rt.setInterpolator(javafx.animation.Interpolator.EASE_BOTH);

        if (delayMs > 0) {
            javafx.animation.PauseTransition pt = new javafx.animation.PauseTransition(Duration.millis(delayMs));
            pt.setOnFinished(e -> rt.play());
            pt.play();
        } else {
            rt.play();
        }
    }

    private void stylePanel(VBox panel) {
        panel.setStyle(
            "-fx-background-color: #FFF9E6;" +
            "-fx-background-radius: 18px;" +
            "-fx-border-color: #C19A44;" +
            "-fx-border-width: 4px;" +
            "-fx-border-radius: 16px;" +
            "-fx-padding: 30px;" +
            "-fx-effect: dropshadow(three-pass-box,rgba(0,0,0,0.1),0,6,0,0);"
        );
    }

    private void styleLabels() {
        for (Label l : new Label[]{sessionTitle, pluginTitle}) {
            l.setFont(FontLoader.interBold(30));
            l.setStyle("-fx-text-fill: #7A5200;");
        }
        for (Label l : new Label[]{numPlayersLabel, playersNameLabel, envDataLabel, autoLabel}) {
            l.setFont(FontLoader.interBold(18));
            l.setStyle("-fx-text-fill: #7A5200;");
        }
        for (Label l : new Label[]{p1Index, p2Index, p3Index, p4Index}) {
            l.setFont(FontLoader.inter(18));
            l.setStyle("-fx-text-fill: #A08242;");
        }
        
        pluginSummaryLabel.setFont(FontLoader.inter(14));
        pluginSummaryLabel.setStyle("-fx-text-fill: #8B6914;");

        for (TextField tf : new TextField[]{player1Name, player2Name, player3Name, player4Name}) {
            tf.setFont(FontLoader.inter(18));
            tf.setPadding(new Insets(4, 8, 4, 2));
            tf.setStyle("-fx-background-color: transparent; -fx-text-fill: #705315; -fx-prompt-text-fill: #C6B592;");
        }

        for (HBox row : new HBox[]{player1Row, player2Row, player3Row, player4Row}) {
            row.setStyle(
                "-fx-background-color: #FFF9E6;" +
                "-fx-background-radius: 12px;" +
                "-fx-border-color: #C19A44;" +
                "-fx-border-width: 2.5px;" +
                "-fx-border-radius: 10px;" +
                "-fx-padding: 8 12 8 16;"
            );
        }
    }

    private void buildPlayerCountCombo() {
        playerCountCombo.getItems().addAll("3 PLAYERS", "4 PLAYERS");
        playerCountCombo.setValue("3 PLAYERS");
        playerCountCombo.setStyle(
            "-fx-font-family: 'Inter';" +
            "-fx-font-size: 18px;" +
            "-fx-font-weight: bold;" +
            "-fx-background-color: #FFF9E6;" +
            "-fx-border-color: #C19A44;" +
            "-fx-border-width: 2.5px;" +
            "-fx-border-radius: 10px;" +
            "-fx-background-radius: 12px;" +
            "-fx-text-fill: #705315;" +
            "-fx-padding: 4 12 4 12;"
        );
        playerCountCombo.setOnAction(e -> {
            playerCount = playerCountCombo.getValue().startsWith("4") ? 4 : 3;
            updatePlayerRows();
            updateSummaryLabel();
        });
    }

    private void buildAllPlayerRows() {
        buildColorDots(p1ColorBox, 0);
        buildColorDots(p2ColorBox, 1);
        buildColorDots(p3ColorBox, 2);
        buildColorDots(p4ColorBox, 3);

        buildTypeToggle(p1ToggleBox, 0, "HUMAN");
        buildTypeToggle(p2ToggleBox, 1, "HUMAN");
        buildTypeToggle(p3ToggleBox, 2, "HUMAN");
        buildTypeToggle(p4ToggleBox, 3, "OFF");

        updatePlayerRows();
    }

    private void buildColorDots(HBox box, int playerIdx) {
        box.getChildren().clear();
        for (int i = 0; i < 4; i++) {
            Circle dot = new Circle(10);
            dot.setFill(Color.web(COLOR_HEX[i]));
            dot.setStroke(Color.web("#705315"));
            dot.setStrokeType(StrokeType.CENTERED);
            dot.setStrokeWidth(1.5);

            final int colorIdx = i;
            final int pIdx = playerIdx;

            dot.setCursor(javafx.scene.Cursor.HAND);
            dot.setOnMouseClicked(e -> handleColorPick(pIdx, colorIdx, box));

            if (i == playerIdx) {
                applyDotSelected(dot, true);
            }
            box.getChildren().add(dot);
        }
    }

    private void applyDotSelected(Circle dot, boolean selected) {
        if (selected) {
            dot.setStroke(Color.web("#222222"));
            dot.setStrokeWidth(2.5);
        } else {
            dot.setStroke(Color.web("#C19A44"));
            dot.setStrokeWidth(1.5);
        }
    }

    private void handleColorPick(int playerIdx, int colorIdx, HBox box) {
        selectedColors[playerIdx] = COLOR_NAMES[colorIdx];
        for (int i = 0; i < box.getChildren().size(); i++) {
            applyDotSelected((Circle) box.getChildren().get(i), i == colorIdx);
        }
    }

    private void buildTypeToggle(HBox box, int playerIdx, String initialType) {
        playerTypes[playerIdx] = initialType;

        BananaButton toggle = new BananaButton(initialType, 110, 34, 6, 2.0);
        applyToggleStyle(toggle, initialType);

        toggle.setOnAction(e -> {
            if ("OFF".equals(playerTypes[playerIdx])) return;
            
            if ("HUMAN".equals(playerTypes[playerIdx])) {
                // Ingin pindah ke BOT, cek apakah bot jar sudah di-load
                if (loadedBotPlugin == null) {
                    showError("Bot Unavailable", "Please load a Bot Plugin (.jar) first before enabling AI players!");
                    return;
                }
                playerTypes[playerIdx] = "BOT";
            } else {
                playerTypes[playerIdx] = "HUMAN";
            }
            
            String next = playerTypes[playerIdx];
            toggle.setText(next);
            applyToggleStyle(toggle, next);
            updateSummaryLabel();
        });

        typeToggles[playerIdx] = toggle;
        box.getChildren().setAll(toggle);
    }

    private void applyToggleStyle(BananaButton btn, String type) {
        btn.setFontSize(13);
        
        switch (type) {
            case "HUMAN" -> {
                btn.setColors("#D3F3DB", "#C2EBCB", "#438A52");
                btn.setBorderColor("#55A868");
            }
            case "BOT" -> {
                btn.setColors("#F7DFDF", "#F2D0D0", "#AC5858");
                btn.setBorderColor("#D08787");
            }
            case "OFF" -> {
                btn.setColors("transparent", "transparent", "#C6B592");
                btn.setBorderColor("#C19A44");
                btn.setStyle(btn.getStyle() + "-fx-border-style: dashed;");
            }
        }
    }

    private void updatePlayerRows() {
        boolean four = (playerCount == 4);
        
        setRowEnabled(player1Row, p1ColorBox, typeToggles[0], true);
        setRowEnabled(player2Row, p2ColorBox, typeToggles[1], true);
        setRowEnabled(player3Row, p3ColorBox, typeToggles[2], true);
        setRowEnabled(player4Row, p4ColorBox, typeToggles[3], four);
        player4Name.setDisable(!four);

        if (!four) {
            playerTypes[3] = "OFF";
            if (typeToggles[3] != null) {
                typeToggles[3].setText("OFF");
                applyToggleStyle(typeToggles[3], "OFF");
            }
            player4Row.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-background-radius: 12px;" +
                "-fx-border-color: #C19A44;" +
                "-fx-border-width: 2.5px;" +
                "-fx-border-radius: 10px;" +
                "-fx-border-style: dashed;" +
                "-fx-padding: 8 12 8 16;"
            );
        } else {
            if ("OFF".equals(playerTypes[3])) {
                playerTypes[3] = "HUMAN";
                if (typeToggles[3] != null) {
                    typeToggles[3].setText("HUMAN");
                    applyToggleStyle(typeToggles[3], "HUMAN");
                }
            }
            player4Row.setStyle(
                "-fx-background-color: #FFF9E6;" +
                "-fx-background-radius: 12px;" +
                "-fx-border-color: #C19A44;" +
                "-fx-border-width: 2.5px;" +
                "-fx-border-radius: 10px;" +
                "-fx-border-style: solid;" +
                "-fx-padding: 8 12 8 16;"
            );
        }
    }

    private void setRowEnabled(HBox row, HBox colorBox, BananaButton toggle, boolean enabled) {
        row.setOpacity(enabled ? 1.0 : 0.5);
        colorBox.setDisable(!enabled);
        if (toggle != null) toggle.setDisable(!enabled);
    }

    private void buildPluginButtons() {
        mapPluginBox = buildPluginBox(
            "/assets/icons/others/map.png",
            "Map Generator Plugin",
            "No .jar loaded – using fixed map",
            false,
            ref -> { mapTitleLabel = ref[0]; mapStatusLabel = ref[1]; mapPlusLabel = ref[2]; }
        );
        mapPluginBox.setCursor(javafx.scene.Cursor.HAND);
        mapPluginBox.setOnMouseClicked(e -> handleLoadMapPlugin());
        mapPluginContainer.getChildren().setAll(mapPluginBox);
        HBox.setHgrow(mapPluginContainer, Priority.ALWAYS);

        botPluginBox = buildPluginBox(
            "/assets/icons/others/robot.png",
            "Load Bot Plugin",
            "No .jar loaded – can't use bot",
            false,
            ref -> { botTitleLabel = ref[0]; botStatusLabel = ref[1]; botPlusLabel = ref[2]; }
        );
        botPluginBox.setCursor(javafx.scene.Cursor.HAND);
        botPluginBox.setOnMouseClicked(e -> handleLoadBotPlugin());
        botPluginContainer.getChildren().setAll(botPluginBox);
        HBox.setHgrow(botPluginContainer, Priority.ALWAYS);
    }

    private HBox buildPluginBox(String iconPath, String title, String subtitle,
                                 boolean loaded, java.util.function.Consumer<Label[]> refOut) {
        HBox box = new HBox(16);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(14, 22, 14, 22));
        
        box.setMaxWidth(Double.MAX_VALUE); 
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setPrefHeight(88);
        applyPluginBoxStyle(box, loaded);

        ImageView icon = loadSvgIcon(iconPath, 44, 44);
        StackPane iconWrap = new StackPane(icon);
        iconWrap.setMinSize(44, 44);
        applyIconTint(icon, loaded);

        Label titleLabel = new Label(title);
        titleLabel.setFont(FontLoader.interBold(18));
        titleLabel.setStyle("-fx-text-fill: " + (loaded ? "#517E2C;" : "#7A5200;"));

        Label statusLabel = new Label(subtitle);
        statusLabel.setFont(FontLoader.inter(14));
        statusLabel.setStyle("-fx-text-fill: " + (loaded ? "#517E2C;" : "#A08242;"));

        VBox textBox = new VBox(2, titleLabel, statusLabel);
        HBox.setHgrow(textBox, Priority.ALWAYS);

        Label plusLabel = new Label();
        ImageView plusIcon = loadSvgIcon(loaded ? "/assets/icons/others/Check.png" : "/assets/icons/others/Plus.png", 26, 26);
        if (loaded) bananarep.gui.utils.ImageUtils.applyGreenTintSilhouette(plusIcon);
        else bananarep.gui.utils.ImageUtils.applyBrownTintSilhouette(plusIcon);
        plusLabel.setGraphic(plusIcon);

        box.getChildren().addAll(iconWrap, textBox, plusLabel);

        if (refOut != null) refOut.accept(new Label[]{titleLabel, statusLabel, plusLabel});
        return box;
    }

    private void applyPluginBoxStyle(HBox box, boolean loaded) {
        if (loaded) {
            box.setStyle(
                "-fx-background-color: #F1F9EC;" +
                "-fx-background-radius: 12px;" +
                "-fx-border-color: #558B2F;" +
                "-fx-border-width: 2.5px;" +
                "-fx-border-radius: 10px;" +
                "-fx-border-style: solid;"
            );
        } else {
            box.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-background-radius: 12px;" +
                "-fx-border-color: #C19A44;" +
                "-fx-border-width: 2.5px;" +
                "-fx-border-radius: 10px;" +
                "-fx-border-style: dashed;"
            );
        }
    }

    private void applyIconTint(ImageView icon, boolean loaded) {
        if (loaded) {
            bananarep.gui.utils.ImageUtils.applyGreenTintSilhouette(icon);
        } else {
            bananarep.gui.utils.ImageUtils.applyBrownTintSilhouette(icon);
        }
    }

    private ImageView loadSvgIcon(String path, double w, double h) {
        try {
            var stream = getClass().getResourceAsStream(path);
            if (stream == null) throw new IllegalArgumentException("Asset missing: " + path);
            ImageView iv = new ImageView(new Image(stream));
            iv.setFitWidth(w);
            iv.setFitHeight(h);
            iv.setPreserveRatio(true);
            iv.setSmooth(true);
            return iv;
        } catch (Exception e) {
            return new ImageView();
        }
    }

    @FXML
    private void handleLoadMapPlugin() {
        File jar = openJarChooser("Load Map Generator Plugin");
        if (jar == null) return;
        try {
            String className = askClassName("Map Generator class name:");
            if (className == null || className.isBlank()) return;

            loadedMapPlugin = new MapPluginLoader().load(jar.getAbsolutePath(), className);
            setPluginLoaded(mapPluginBox, mapTitleLabel, mapStatusLabel, mapPlusLabel, "Loaded – using plugin map", true, "/assets/icons/others/map.png");
        } catch (PluginLoadException ex) {
            showError("Map Plugin Error", ex.getMessage());
        }
        updateSummaryLabel();
    }

    @FXML
    private void handleLoadBotPlugin() {
        File jar = openJarChooser("Load Bot Strategy Plugin");
        if (jar == null) return;
        try {
            String className = askClassName("Bot Strategy class name:");
            if (className == null || className.isBlank()) return;

            loadedBotPlugin = new BotPluginLoader().load(jar.getAbsolutePath(), className);
            setPluginLoaded(botPluginBox, botTitleLabel, botStatusLabel, botPlusLabel, "Loaded – strategy active", true, "/assets/icons/others/robot.png");
        } catch (PluginLoadException ex) {
            showError("Bot Plugin Error", ex.getMessage());
        }
        updateSummaryLabel();
    }

    private void setPluginLoaded(HBox box, Label titleLabel, Label statusLabel, Label plusLabel,
                                  String statusText, boolean loaded, String iconPath) {
        applyPluginBoxStyle(box, loaded);
        statusLabel.setText(statusText);
        
        titleLabel.setStyle("-fx-text-fill: #517E2C;");
        statusLabel.setStyle("-fx-text-fill: #517E2C;");

        if (!box.getChildren().isEmpty() && box.getChildren().get(0) instanceof StackPane sp) {
            if (!sp.getChildren().isEmpty() && sp.getChildren().get(0) instanceof ImageView iv) {
                applyIconTint(iv, loaded);
            }
        }
        ImageView checkIcon = loadSvgIcon("/assets/icons/others/Check.png", 26, 26);
        bananarep.gui.utils.ImageUtils.applyGreenTintSilhouette(checkIcon);
        plusLabel.setGraphic(checkIcon);
    }

    private void buildActionButtons() {
        actionButtonsBox.getChildren().clear();
        actionButtonsBox.setSpacing(16); 

        BananaButton sailBtn = new BananaButton("SET SAIL", Double.MAX_VALUE, 64, 8, 3.0);
        sailBtn.getStyleClass().add("banana-btn");
        sailBtn.setFontSize(22);
        sailBtn.setMaxWidth(Double.MAX_VALUE);
        
        ImageView sailIcon = loadSvgIcon("/assets/icons/others/boat.png", 26, 26);
        if (sailIcon != null) {
            bananarep.gui.utils.ImageUtils.applyBrownTintSilhouette(sailIcon);
            sailBtn.setGraphic(sailIcon);
            sailBtn.setGraphicTextGap(14);
        }
        sailBtn.setOnAction(e -> handleStartGame());

        BananaButton menuBtn = new BananaButton("MAIN MENU", Double.MAX_VALUE, 64, 8, 3.0);
        menuBtn.getStyleClass().add("banana-btn");
        menuBtn.setFontSize(22);
        menuBtn.setMaxWidth(Double.MAX_VALUE);
        
        ImageView menuIcon = loadSvgIcon("/assets/icons/others/left-arrow.png", 22, 22);
        if (menuIcon != null) {
            bananarep.gui.utils.ImageUtils.applyBrownTintSilhouette(menuIcon);
            menuBtn.setGraphic(menuIcon);
            menuBtn.setGraphicTextGap(14);
        }
        menuBtn.setOnAction(e -> handleBack());

        actionButtonsBox.getChildren().addAll(sailBtn, menuBtn);
    }

    @FXML
    public void handleStartGame() {
        System.out.println("[LobbyController] SET SAIL clicked!");
        Set<String> names = new HashSet<>();
        Set<String> colors = new HashSet<>();

        for (int i = 0; i < playerCount; i++) {
            TextField f = getNameField(i + 1);
            if (f == null || f.getText().isBlank()) {
                showError("Setup Incomplete", "Player " + (i + 1) + " must have a name!");
                return;
            }
            String name = f.getText().trim();
            if (names.contains(name)) {
                showError("Duplicate Name", "Name '" + name + "' is used by multiple players!");
                return;
            }
            names.add(name);

            String color = selectedColors[i];
            if (colors.contains(color)) {
                showError("Duplicate Color", "Multiple players selected " + color + "!");
                return;
            }
            colors.add(color);
        }

        List<Player> players = new ArrayList<>();
        for (int i = 1; i <= playerCount; i++) {
            players.add(createPlayer(i));
        }

        bananarep.model.board.Board board = (loadedMapPlugin != null) 
            ? loadedMapPlugin.generateBoard()
            : new bananarep.model.board.StandardMapGenerator().generateBoard();

        GameScreen gameScreen = new GameScreen(players, board);
        SceneManager.getInstance().setScreen(SceneManager.Screen.GAME, gameScreen);
        SceneManager.getInstance().navigate(SceneManager.Screen.GAME);
    }

    private Player createPlayer(int index) {
        TextField field = getNameField(index);
        String name = field.getText().trim();
        PlayerColor color = PlayerColor.valueOf(selectedColors[index - 1]);
        String type = playerTypes[index - 1];

        if ("BOT".equals(type)) {
            PlayerStrategy strategy = loadedBotPlugin;
            if (strategy == null) {
                // Try to load GreedyBot.jar as default if it exists
                try {
                    File greedyJar = new File("src/Data/GreedyBot.jar");
                    if (greedyJar.exists()) {
                        strategy = new BotPluginLoader().load(greedyJar.getAbsolutePath(), "bananarep.GreedyBotStrategy");
                        System.out.println("[Lobby] Loaded GreedyBot.jar automatically for " + name);
                    }
                } catch (Exception e) {
                    System.err.println("[Lobby] Failed to auto-load GreedyBot.jar: " + e.getMessage());
                }
            }
            if (strategy == null) {
                strategy = new bananarep.model.player.DefaultBotStrategy();
            }
            return new bananarep.model.player.BotPlayer(name, color, strategy);
        } else {
            return new bananarep.model.player.HumanPlayer(name, color);
        }
    }

    @FXML
    public void handleBack() {
        System.out.println("[LobbyController] MAIN MENU clicked!");
        javafx.application.Platform.runLater(() -> {
            try {
                bananarep.gui.SceneManager.getInstance().navigate(bananarep.gui.SceneManager.Screen.MAIN_MENU);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void updateSummaryLabel() {
        long bots = 0;
        for (int i = 0; i < playerCount; i++)
            if ("BOT".equals(playerTypes[i])) bots++;
        String mapMode = loadedMapPlugin != null ? "PLUGIN" : "FIXED";
        pluginSummaryLabel.setText(
            "MAP: " + mapMode + " | PLAYERS: " + playerCount + " | BOTS: " + bots
        );
    }

    private File openJarChooser(String title) {
        FileChooser fc = new FileChooser();
        fc.setTitle(title);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JAR Files", "*.jar"));
        return fc.showOpenDialog(rootPane.getScene().getWindow());
    }

    private String askClassName(String prompt) {
        TextInputDialog d = new TextInputDialog();
        d.setTitle("Plugin Class Name");
        d.setHeaderText(null);
        d.setContentText(prompt);
        return d.showAndWait().orElse(null);
    }

    private void showError(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    private TextField getNameField(int n) {
        return switch (n) {
            case 1 -> player1Name; case 2 -> player2Name;
            case 3 -> player3Name; case 4 -> player4Name;
            default -> null;
        };
    }

    public MapGeneratorPlugin getLoadedMapPlugin() { return loadedMapPlugin; }
    public PlayerStrategy     getLoadedBotPlugin() { return loadedBotPlugin; }
    public int                getPlayerCount()     { return playerCount; }
    public String[]           getPlayerTypes()     { return playerTypes.clone(); }
    public String[]           getSelectedColors()  { return selectedColors.clone(); }
    public String getPlayerName(int n) {
        TextField f = getNameField(n);
        return (f == null || f.getText().isBlank()) ? "Player " + n : f.getText();
    }
}
