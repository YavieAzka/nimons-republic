package bananarep.gui.game;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import bananarep.gui.base.AnimatedScreen;
import bananarep.gui.theme.BananaTheme;
import bananarep.infra.GameEvent;
import bananarep.infra.GameEvent.EventType;
import bananarep.infra.GameEventBus;
import bananarep.infra.GameEventBus.SubscriptionToken;
import bananarep.infra.GameFacade;
import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;
import bananarep.model.board.ResourceType;
import bananarep.model.board.StandardMapGenerator;
import bananarep.model.board.TerrainType;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * Layar game utama — extends AnimatedScreen agar kompatibel dengan SceneManager.
 *
 * PENTING: Karena BaseScreen memanggil buildUI() dari constructor-nya,
 * semua field TIDAK BOLEH diinisialisasi sebagai field instance (= new ...).
 * Semua inisialisasi harus dilakukan di dalam buildUI().
 *
 * === Integrasi dengan LobbyController (TODO Orang 3) ===
 *   GameScreen gameScreen = new GameScreen(players, board);
 *   SceneManager.getInstance().setScreen(Screen.GAME, gameScreen);
 *   SceneManager.getInstance().navigate(Screen.GAME);
 */
public class GameScreen extends AnimatedScreen {

    // ── Data game — diset via setter sebelum buildUI() dipanggil ──
    // TIDAK boleh pakai = new ... di sini karena buildUI() dipanggil
    // dari super() sebelum field ini bisa diinisialisasi
    // ── Semua field di bawah diinisialisasi di dalam buildUI() ────
    private GameFacade   facade;
    private GameEventBus bus;
    private List<SubscriptionToken> tokens;
    private Board board;
    private List<Player> players;
    private Map<TerrainType, Image> terrainImages;

    // ── UI nodes ──────────────────────────────────────────────────
    private Canvas    boardCanvas;
    private StackPane boardContainer;
    private Label     activePlayerLabel;
    private Label     timerLabel;
    private Label     phaseLabel;
    private Label     statusLabel;
    private VBox      playerCardsContainer;
    private Label     woodCount, brickCount, wheatCount, oreCount, bananaCount;
    private Label     cardCountLabel, vpLabel;
    private Button    rollDiceButton, tradeButton, buildRoadButton;
    private Button    buildWatchtowerButton, upgradeLabButton, buyCardButton, endTurnButton;

    // ── Rendering ─────────────────────────────────────────────────
    private static final double HEX_SIZE_BASE           = 56.0;
    private static final double INTERSECTION_HIT_RADIUS = 14.0;
    private double hexSize      = HEX_SIZE_BASE;
    private double boardOriginX = 400;
    private double boardOriginY = 300;

    // ── Click mode ────────────────────────────────────────────────
    private enum ClickMode { NONE, PLACE_SETTLEMENT, PLACE_ROAD, MOVE_ROBBER }
    private ClickMode clickMode;

    // ── Warna pemain ──────────────────────────────────────────────
    private static final Map<String, Color> PLAYER_COLORS = new LinkedHashMap<>();
    static {
        PLAYER_COLORS.put("RED",    BananaTheme.PLAYER_RED);
        PLAYER_COLORS.put("BLUE",   BananaTheme.PLAYER_BLUE);
        PLAYER_COLORS.put("GREEN",  BananaTheme.PLAYER_GREEN);
        PLAYER_COLORS.put("YELLOW", BananaTheme.PLAYER_YELLOW);
    }

    // ── AnimationTimer ────────────────────────────────────────────
    private long lastRenderNanos = 0;
    private static final long RENDER_INTERVAL_NS = 16_000_000L;

    // ================================================================
    // Constructors
    // ================================================================

    /**
     * Constructor utama — dipanggil dari LobbyController (TODO Orang 3).
     */
    public GameScreen(List<Player> players, Board board) {
        super(new BorderPane());
        // Panggil setBoard setelah super() selesai
        javafx.application.Platform.runLater(() -> setBoard(players, board));
    }

    /**
     * Constructor dummy untuk testing tanpa LobbyController.
     * TODO (Orang 3): Hapus setelah LobbyController selesai.
     */
    public GameScreen() {
        super(new BorderPane());
        javafx.application.Platform.runLater(() ->
            setBoard(new ArrayList<>(), new StandardMapGenerator().generateBoard())
        );
    }

    public void setBoard(List<Player> players, Board board) {
        this.players = players;
        this.board   = board;
        System.out.println("[GameScreen] setBoard called, tiles=" + board.getAllTiles().size());
        recalculateLayout();
        renderBoard();
        updatePlayerCards();
    }

    // ================================================================
    // buildUI — dipanggil oleh BaseScreen constructor via super()
    // SEMUA inisialisasi field harus di sini
    // ================================================================

    @Override
    protected void buildUI() {
        // ── Inisiasi semua field di sini ──────────────────────────
        this.facade        = GameFacade.getInstance();
        this.bus           = GameEventBus.getInstance();
        this.tokens        = new ArrayList<>();
        this.terrainImages = new EnumMap<>(TerrainType.class);
        this.clickMode     = ClickMode.NONE;

        // Data game dari constructor (sudah diset sebelum super() dipanggil
        // karena field initPlayers/initBoard diset di child constructor body,
        // bukan di field initializer)

        // Bersihkan event lama
        this.bus.clearAll();

        // ── Build UI ──────────────────────────────────────────────
        loadImages();

        BorderPane root = (BorderPane) this.root;
        root.setTop(buildTopBar());
        root.setLeft(buildSidebar());
        root.setCenter(buildBoardArea());
        root.setRight(buildActionPanel());
        root.setStyle("-fx-background-color: " + BananaTheme.CREAM_HEX + ";");

        subscribeToEvents();
        

        
        // Fallback: coba render setelah layout selesai
        Platform.runLater(() -> {
            if (boardCanvas.getWidth() > 0) {
                recalculateLayout();
                renderBoard();
            }
            updatePlayerCards();
        });

        updateButtonStates(false);
        statusLabel.setText("Waiting for game to start...");
    }

    // ================================================================
    // Layout builders
    // ================================================================

    private HBox buildTopBar() {
        HBox bar = new HBox(24);
        bar.setAlignment(Pos.CENTER);
        bar.setPadding(new Insets(10, 24, 10, 24));
        bar.setMinHeight(52);
        bar.setStyle(
            "-fx-background-color: " + BananaTheme.BROWN_HEX + ";" +
            "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
            "-fx-border-width: 0 0 3 0;"
        );

        activePlayerLabel = new Label("Player's Turn");
        activePlayerLabel.setFont(Font.font("Inter", FontWeight.BOLD, 16));
        activePlayerLabel.setTextFill(BananaTheme.CREAM);

        HBox timerBox = new HBox(6);
        timerBox.setAlignment(Pos.CENTER);
        timerBox.setPadding(new Insets(4, 14, 4, 14));
        timerBox.setStyle(
            "-fx-background-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
            "-fx-background-radius: 20;"
        );
        timerLabel = new Label("90");
        timerLabel.setFont(Font.font("Inter", FontWeight.BOLD, 20));
        timerLabel.setTextFill(BananaTheme.GOLD);
        Label timerUnit = new Label("s");
        timerUnit.setTextFill(Color.web("#D4B483"));
        timerBox.getChildren().addAll(new Label("⏱"), timerLabel, timerUnit);

        HBox spacerL = new HBox(); HBox.setHgrow(spacerL, Priority.ALWAYS);
        HBox spacerR = new HBox(); HBox.setHgrow(spacerR, Priority.ALWAYS);

        phaseLabel = new Label("SETUP");
        phaseLabel.setFont(Font.font("Inter", FontWeight.BOLD, 13));
        phaseLabel.setTextFill(BananaTheme.GOLD);
        phaseLabel.setPadding(new Insets(4, 14, 4, 14));
        phaseLabel.setStyle(
            "-fx-background-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
            "-fx-background-radius: 4;"
        );

        bar.getChildren().addAll(activePlayerLabel, spacerL, timerBox, spacerR, phaseLabel);
        return bar;
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(10);
        sidebar.setPadding(new Insets(16));
        sidebar.setMinWidth(180); sidebar.setMaxWidth(180);
        sidebar.setStyle(
            "-fx-background-color: " + BananaTheme.CREAM_HEX + ";" +
            "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
            "-fx-border-width: 0 2 0 0;"
        );
        Label title = new Label("PLAYERS");
        title.setFont(Font.font("Inter", FontWeight.BOLD, 11));
        title.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        playerCardsContainer = new VBox(8);
        sidebar.getChildren().addAll(title, playerCardsContainer);
        return sidebar;
    }

    private StackPane buildBoardArea() {
        boardContainer = new StackPane();
        boardContainer.setStyle("-fx-background-color: #A8C5DA;");
        boardCanvas = new Canvas();

        javafx.scene.layout.AnchorPane overlay = new javafx.scene.layout.AnchorPane();
        overlay.setStyle("-fx-background-color: transparent;");

        boardContainer.widthProperty().addListener((obs, o, n) -> {
            System.out.println("[GameScreen] boardContainer width = " + n);
            onContainerResized();
        });
        boardContainer.heightProperty().addListener((obs, o, n) -> {
            System.out.println("[GameScreen] boardContainer height = " + n);
            onContainerResized();
        });

        overlay.setOnMouseClicked(event -> {
            if (board == null || clickMode == ClickMode.NONE) return;
            double mx = event.getX(), my = event.getY();
            switch (clickMode) {
                case PLACE_SETTLEMENT -> handleIntersectionClick(mx, my);
                case PLACE_ROAD       -> handlePathClick(mx, my);
                case MOVE_ROBBER      -> handleTileClick(mx, my);
                default               -> {}
            }
        });

        boardContainer.getChildren().addAll(boardCanvas, overlay);
        return boardContainer;
    }

    private VBox buildActionPanel() {
        VBox panel = new VBox(12);
        panel.setPadding(new Insets(16));
        panel.setMinWidth(210); panel.setMaxWidth(210);
        panel.setStyle(
            "-fx-background-color: " + BananaTheme.CREAM_HEX + ";" +
            "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
            "-fx-border-width: 0 0 0 2;"
        );

        Label resTitle = sectionLabel("RESOURCES");
        GridPane resourceGrid = buildResourceGrid();

        cardCountLabel = countLabel("?");
        vpLabel        = countLabel("?");
        HBox cardsRow = iconRow("/assets/icons/others/CardIcon.png",   "Cards:", cardCountLabel);
        HBox vpRow    = iconRow("/assets/icons/others/VictoryPoints.png", "VP:",  vpLabel);

        Label divider = new Label("──────────────");
        divider.setTextFill(Color.web(BananaTheme.GOLD_DARK_HEX));

        Label actTitle = sectionLabel("ACTIONS");

        rollDiceButton        = actionButton("🎲  ROLL DICE",   "#2E6B9E", "white",  true);
        tradeButton           = actionButton("🔄  TRADE",       null,      null,     false);
        buildRoadButton       = actionButton("🛣  BUILD ROAD",  null,      null,     false);
        buildWatchtowerButton = actionButton("🏠  WATCHTOWER",  null,      null,     false);
        upgradeLabButton      = actionButton("🏛  UPGRADE LAB", null,      null,     false);
        buyCardButton         = actionButton("🃏  BUY CARD",    null,      null,     false);

        VBox spacer = new VBox(); VBox.setVgrow(spacer, Priority.ALWAYS);

        endTurnButton = actionButton("END TURN  ▶", "#2E7D32", "white", false);

        statusLabel = new Label("Place your first Watchtower");
        statusLabel.setFont(Font.font("Inter", 11));
        statusLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        statusLabel.setWrapText(true);
        statusLabel.setStyle("-fx-font-style: italic;");

        rollDiceButton.setOnAction(e        -> handleRollDice());
        tradeButton.setOnAction(e           -> handleTrade());
        buildRoadButton.setOnAction(e       -> handleBuildRoad());
        buildWatchtowerButton.setOnAction(e -> handleBuildWatchtower());
        upgradeLabButton.setOnAction(e      -> handleUpgradeLab());
        buyCardButton.setOnAction(e         -> handleBuyCard());
        endTurnButton.setOnAction(e         -> handleEndTurn());

        panel.getChildren().addAll(
            resTitle, resourceGrid, cardsRow, vpRow,
            divider, actTitle,
            rollDiceButton, tradeButton, buildRoadButton,
            buildWatchtowerButton, upgradeLabButton, buyCardButton,
            spacer, endTurnButton, statusLabel
        );
        return panel;
    }

    private GridPane buildResourceGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(8); grid.setVgap(5);
        grid.setPadding(new Insets(10));
        grid.setStyle(
            "-fx-background-color: " + BananaTheme.HEADER_BG_HEX + ";" +
            "-fx-background-radius: 8;"
        );
        String[][] res = {
            {"/assets/icons/resources/Wood.png",  "Wood"},
            {"/assets/icons/resources/Brick.png", "Brick"},
            {"/assets/icons/resources/Wheat.png", "Wheat"},
            {"/assets/icons/resources/Rock.png",  "Ore"},
            {"/assets/icons/resources/Banana.png","Banana"},
        };
        Label[] counts = new Label[5];
        for (int i = 0; i < res.length; i++) {
            counts[i] = countLabel("0");
            ImageView iv = loadIcon(res[i][0], 22);
            Label name = new Label(res[i][1]);
            name.setFont(Font.font("Inter", 12));
            name.setTextFill(Color.web("#3B2B0F"));
            grid.add(iv, 0, i); grid.add(name, 1, i); grid.add(counts[i], 2, i);
        }
        woodCount = counts[0]; brickCount = counts[1]; wheatCount = counts[2];
        oreCount  = counts[3]; bananaCount = counts[4];
        ColumnConstraints c0 = new ColumnConstraints(28);
        ColumnConstraints c1 = new ColumnConstraints(); c1.setHgrow(Priority.ALWAYS);
        ColumnConstraints c2 = new ColumnConstraints(32);
        grid.getColumnConstraints().addAll(c0, c1, c2);
        return grid;
    }

    // ── Helper builders ──

    private HBox iconRow(String path, String labelText, Label valueLabel) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getChildren().addAll(loadIcon(path, 18), sectionLabel(labelText), valueLabel);
        return row;
    }

    private Label sectionLabel(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Inter", FontWeight.BOLD, 10));
        l.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        return l;
    }

    private Label countLabel(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Inter", FontWeight.BOLD, 14));
        l.setTextFill(Color.web("#7C3B00"));
        return l;
    }

    private Button actionButton(String text, String bg, String fg, boolean enabled) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setDisable(!enabled);
        btn.setFont(Font.font("Inter", FontWeight.BOLD, 12));
        String bgColor = bg != null ? bg : BananaTheme.GOLD_HEX;
        String fgColor = fg != null ? fg : BananaTheme.BROWN_HEX;
        btn.setStyle(
            "-fx-background-color: " + bgColor + ";" +
            "-fx-text-fill: " + fgColor + ";" +
            "-fx-padding: 8 12 8 12;" +
            "-fx-background-radius: 6; -fx-cursor: hand;"
        );
        return btn;
    }

    private ImageView loadIcon(String path, double size) {
        try {
            var stream = getClass().getResourceAsStream(path);
            if (stream != null) {
                ImageView iv = new ImageView(new Image(stream));
                iv.setFitWidth(size); iv.setFitHeight(size);
                return iv;
            }
        } catch (Exception ignored) {}
        return new ImageView();
    }

    // ================================================================
    // AnimationTimer
    // ================================================================

    @Override
    protected void tick(long now) {
        // TODO: tambahkan animasi GIF tile di sini nanti
    }

    @Override
    public void stop() {
        super.stop();
        if (tokens != null) bus.unsubscribeAll(tokens);
    }

    // ================================================================
    // Event Bus
    // ================================================================

    private void subscribeToEvents() {
        tokens.add(bus.subscribe(EventType.TURN_STARTED,      e -> Platform.runLater(() -> onTurnStarted(e))));
        tokens.add(bus.subscribe(EventType.TURN_ENDED,        e -> Platform.runLater(() -> onTurnEnded(e))));
        tokens.add(bus.subscribe(EventType.DICE_ROLLED,       e -> Platform.runLater(() -> onDiceRolled(e))));
        tokens.add(bus.subscribe(EventType.DICE_SEVEN_ROLLED, e -> Platform.runLater(() -> onDiceSeven(e))));
        tokens.add(bus.subscribe(EventType.TIMER_TICK,        e -> Platform.runLater(() -> onTimerTick(e))));
        tokens.add(bus.subscribe(EventType.TIMER_EXPIRED,     e -> Platform.runLater(() -> onTimerExpired(e))));
        tokens.add(bus.subscribe(EventType.RESOURCE_PRODUCED, e -> Platform.runLater(() -> updateResourceHUD())));
        tokens.add(bus.subscribe(EventType.SETTLEMENT_BUILT,  e -> Platform.runLater(() -> onBuildingPlaced(e))));
        tokens.add(bus.subscribe(EventType.CITY_BUILT,        e -> Platform.runLater(() -> onBuildingPlaced(e))));
        tokens.add(bus.subscribe(EventType.ROAD_BUILT,        e -> Platform.runLater(() -> onRoadBuilt())));
        tokens.add(bus.subscribe(EventType.ROBBER_MOVED,      e -> Platform.runLater(() -> onRobberMoved())));
        tokens.add(bus.subscribe(EventType.VICTORY_DECLARED,  e -> Platform.runLater(() -> onVictory(e))));
    }

    private void onTurnStarted(GameEvent e) {
        activePlayerLabel.setText(e.getSource() + "'s Turn");
        phaseLabel.setText("ROLL");
        statusLabel.setText("Roll the dice to start your turn.");
        updateButtonStates(false);
        rollDiceButton.setDisable(false);
        renderBoard(); updateResourceHUD(); updatePlayerCards();
    }

    private void onTurnEnded(GameEvent e) {
        updateButtonStates(false);
        statusLabel.setText("Turn ended. Waiting...");
    }

    private void onDiceRolled(GameEvent e) {
        int total = (int) e.getPayload();
        phaseLabel.setText("BUILD / TRADE");
        statusLabel.setText("Rolled " + total + "! Resources distributed.");
        rollDiceButton.setDisable(true);
        enableBuildAndTradeButtons();
        updateResourceHUD();
    }

    private void onDiceSeven(GameEvent e) {
        phaseLabel.setText("ROBBER");
        statusLabel.setText("Rolled 7! Move the Purple Nimon.");
        rollDiceButton.setDisable(true);
        clickMode = ClickMode.MOVE_ROBBER;
    }

    private void onTimerTick(GameEvent e) {
        int remaining = (int) e.getPayload();
        timerLabel.setText(String.valueOf(remaining));
        timerLabel.setTextFill(remaining < 15 ? Color.web("#E53935") : BananaTheme.GOLD);
    }

    private void onTimerExpired(GameEvent e) {
        statusLabel.setText("Time's up!"); timerLabel.setText("0");
    }

    private void onBuildingPlaced(GameEvent e) {
        renderBoard(); updateResourceHUD(); updatePlayerCards();
        statusLabel.setText("Building placed!"); clickMode = ClickMode.NONE;
    }

    private void onRoadBuilt() {
        renderBoard(); updateResourceHUD();
        statusLabel.setText("Road built!"); clickMode = ClickMode.NONE;
    }

    private void onRobberMoved() {
        renderBoard(); statusLabel.setText("Purple Nimon moved!");
        clickMode = ClickMode.NONE; enableBuildAndTradeButtons();
    }

    private void onVictory(GameEvent e) {
        updateButtonStates(false);
        statusLabel.setText("🎉 " + e.getPayload() + " WINS!");
        phaseLabel.setText("GAME OVER");
        // TODO: SceneManager.getInstance().navigate(SceneManager.Screen.ENDING);
    }

    // ================================================================
    // Action handlers
    // ================================================================

    private void handleRollDice() {
        Player p = facade.getCurrentPlayer();
        // TODO (integrasi): facade.rollDice() setelah TurnManager diinject
        if (p != null) facade.rollDice(p, 0, 0);
        else statusLabel.setText("No active player.");
    }

    private void handleTrade() {
        statusLabel.setText("Opening trade dialog...");
        // TODO (Orang 5): DialogUtils.showTradeDialog(facade.getCurrentPlayer());
    }

    private void handleBuildRoad() {
        clickMode = ClickMode.PLACE_ROAD;
        statusLabel.setText("Click a path to build a road.");
    }

    private void handleBuildWatchtower() {
        clickMode = ClickMode.PLACE_SETTLEMENT;
        statusLabel.setText("Click an intersection to place a Watchtower.");
    }

    private void handleUpgradeLab() {
        clickMode = ClickMode.PLACE_SETTLEMENT;
        statusLabel.setText("Click your Watchtower to upgrade.");
    }

    private void handleBuyCard() {
        Player p = facade.getCurrentPlayer();
        if (p != null) facade.buyDevelopmentCard(p);
        updateResourceHUD();
    }

    private void handleEndTurn() {
        Player p = facade.getCurrentPlayer();
        if (p != null) facade.endTurn(p);
    }

    // ================================================================
    // Klik papan
    // ================================================================

    private void handleIntersectionClick(double mx, double my) {
        Intersection nearest = null;
        double minDist = INTERSECTION_HIT_RADIUS * (hexSize / HEX_SIZE_BASE);
        for (Intersection i : board.getAllIntersections()) {
            double[] px = intersectionToPixel(i);
            double dist = Math.hypot(px[0] - mx, px[1] - my);
            if (dist < minDist) { minDist = dist; nearest = i; }
        }
        if (nearest != null) {
            Player p = facade.getCurrentPlayer();
            if (p != null) facade.buildSettlement(p, String.valueOf(nearest.getId()));
        }
    }

    private void handlePathClick(double mx, double my) {
        Path nearest = null;
        double minDist = hexSize * 0.5;
        for (Path p : board.getAllPaths()) {
            double[] c = pathMidpointPixel(p);
            double dist = Math.hypot(c[0] - mx, c[1] - my);
            if (dist < minDist) { minDist = dist; nearest = p; }
        }
        if (nearest != null) {
            Player p = facade.getCurrentPlayer();
            if (p != null) facade.buildRoad(p, String.valueOf(nearest.getId()));
        }
    }

    private void handleTileClick(double mx, double my) {
        HexTile nearest = null;
        double minDist = hexSize;
        for (HexTile tile : board.getAllTiles()) {
            double[] px = tileToPixel(tile);
            double dist = Math.hypot(px[0] - mx, px[1] - my);
            if (dist < minDist) { minDist = dist; nearest = tile; }
        }
        if (nearest != null) {
            Player p = facade.getCurrentPlayer();
            if (p != null) facade.moveRobber(p, String.valueOf(nearest.getId()));
        }
    }

    // ================================================================
    // Rendering
    // ================================================================

    private void onContainerResized() {
        double w = boardContainer.getWidth(), h = boardContainer.getHeight();
        System.out.println("[GameScreen] onContainerResized w=" + w + " h=" + h + " board=" + (board != null));
        if (w <= 0 || h <= 0) return;
        boardCanvas.setWidth(w);
        boardCanvas.setHeight(h);
        recalculateLayout();
        System.out.println("[GameScreen] hexSize=" + hexSize + " originX=" + boardOriginX);
        if (board != null) {
            renderBoard();
            System.out.println("[GameScreen] renderBoard called, tiles=" + board.getAllTiles().size());
        } else {
            System.out.println("[GameScreen] board is NULL — tidak bisa render");
        }
    }

    private void recalculateLayout() {
        double w = boardCanvas.getWidth(), h = boardCanvas.getHeight();
        if (w <= 0 || h <= 0) return;
        hexSize = Math.max(Math.min((w * 0.88) / (Math.sqrt(3) * 5.0), (h * 0.88) / 8.0), 20.0);
        boardOriginX = w / 2.0; boardOriginY = h / 2.0;
    }

    private void renderBoard() {
        if (board == null) return;
        GraphicsContext gc = boardCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, boardCanvas.getWidth(), boardCanvas.getHeight());
        board.getAllTiles().forEach(t -> renderTile(gc, t));
        board.getAllPaths().forEach(p -> renderPath(gc, p));
        board.getAllIntersections().forEach(i -> renderIntersection(gc, i));
    }

    private void renderTile(GraphicsContext gc, HexTile tile) {
        double[] c = tileToPixel(tile);
        double cx = c[0], cy = c[1];
        double[] xs = new double[6], ys = new double[6];
        for (int i = 0; i < 6; i++) {
            double angle = Math.toRadians(30 + 60 * i);
            xs[i] = cx + hexSize * Math.cos(angle);
            ys[i] = cy + hexSize * Math.sin(angle);
        }
        Image img = terrainImages.get(tile.getTerrain());
        if (img != null) {
            gc.save();
            gc.beginPath(); gc.moveTo(xs[0], ys[0]);
            for (int i = 1; i < 6; i++) gc.lineTo(xs[i], ys[i]);
            gc.closePath(); gc.clip();
            gc.drawImage(img, cx - hexSize, cy - hexSize, hexSize * 2, hexSize * 2);
            gc.restore();
        } else {
            gc.setFill(terrainColor(tile.getTerrain()));
            gc.fillPolygon(xs, ys, 6);
        }
        gc.setStroke(Color.rgb(0, 0, 0, 0.4)); gc.setLineWidth(1.5);
        gc.strokePolygon(xs, ys, 6);
        if (tile.getNumToken() > 0) {
            double r = hexSize * 0.25;
            boolean hot = tile.getNumToken() == 6 || tile.getNumToken() == 8;
            gc.setFill(hot ? Color.web("#C62828") : Color.web("#FAFAFA"));
            gc.fillOval(cx - r, cy - r, r * 2, r * 2);
            gc.setStroke(Color.web("#333")); gc.setLineWidth(1.0);
            gc.strokeOval(cx - r, cy - r, r * 2, r * 2);
            gc.setFill(hot ? Color.WHITE : Color.web("#111"));
            gc.setFont(Font.font("Inter", FontWeight.BOLD, r * 0.9));
            gc.setTextAlign(TextAlignment.CENTER); gc.setTextBaseline(VPos.CENTER);
            gc.fillText(String.valueOf(tile.getNumToken()), cx, cy);
        }
        if (tile.getHasRobber()) {
            gc.setFill(Color.rgb(60, 0, 60, 0.5)); gc.fillPolygon(xs, ys, 6);
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Inter", FontWeight.BOLD, hexSize * 0.38));
            gc.setTextAlign(TextAlignment.CENTER); gc.setTextBaseline(VPos.CENTER);
            gc.fillText("👿", cx, cy + hexSize * 0.22);
        }
    }

    private void renderPath(GraphicsContext gc, Path path) {
        List<Intersection> ends = board.getIntersectionsOfPath(path);
        if (ends.size() < 2) return;
        double[] a = intersectionToPixel(ends.get(0)), b = intersectionToPixel(ends.get(1));
        if (path.isEmpty()) {
            gc.setStroke(Color.rgb(200, 200, 200, 0.3)); gc.setLineWidth(1.5);
        } else {
            gc.setStroke(playerColor(path.getRoad().getOwner()));
            gc.setLineWidth(Math.max(3.0, hexSize * 0.09));
        }
        gc.strokeLine(a[0], a[1], b[0], b[1]);
    }

    private void renderIntersection(GraphicsContext gc, Intersection intersection) {
        double[] px = intersectionToPixel(intersection);
        double cx = px[0], cy = px[1];
        if (intersection.isEmpty()) {
            gc.setFill(Color.rgb(180, 180, 180, 0.35));
            double r = hexSize * 0.07;
            gc.fillOval(cx - r, cy - r, r * 2, r * 2);
        } else {
            var building = intersection.getBuilding();
            Color col = playerColor(building.getOwner());
            boolean isLab = building.getVictoryPoints() >= 2;
            double r = hexSize * (isLab ? 0.18 : 0.14);
            if (isLab) {
                gc.setFill(col); gc.fillRoundRect(cx-r, cy-r, r*2, r*2, 3, 3);
                gc.setStroke(Color.WHITE); gc.setLineWidth(1.5);
                gc.strokeRoundRect(cx-r, cy-r, r*2, r*2, 3, 3);
                gc.setFill(Color.WHITE);
                gc.setFont(Font.font("Inter", FontWeight.BOLD, r * 0.8));
                gc.setTextAlign(TextAlignment.CENTER); gc.setTextBaseline(VPos.CENTER);
                gc.fillText("L", cx, cy);
            } else {
                gc.setFill(col); gc.fillOval(cx-r, cy-r, r*2, r*2);
                gc.setStroke(Color.WHITE); gc.setLineWidth(1.5);
                gc.strokeOval(cx-r, cy-r, r*2, r*2);
            }
        }
    }

    // ================================================================
    // Koordinat
    // ================================================================

    private double[] tileToPixel(HexTile tile) {
        int[] cube = board.getCubeCoordinates(tile);
        if (cube == null) return new double[]{boardOriginX, boardOriginY};
        double x = boardOriginX + hexSize * Math.sqrt(3) * (cube[0] + cube[1] / 2.0);
        double y = boardOriginY + hexSize * 1.5 * cube[1];
        return new double[]{x, y};
    }

    private double[] intersectionToPixel(Intersection intersection) {
        List<HexTile> tiles = board.getTilesOfIntersection(intersection);
        if (tiles.isEmpty()) return new double[]{boardOriginX, boardOriginY};
        double sx = 0, sy = 0;
        for (HexTile t : tiles) { double[] p = tileToPixel(t); sx += p[0]; sy += p[1]; }
        return new double[]{sx / tiles.size(), sy / tiles.size()};
    }

    private double[] pathMidpointPixel(Path path) {
        List<Intersection> ends = board.getIntersectionsOfPath(path);
        if (ends.size() < 2) return new double[]{boardOriginX, boardOriginY};
        double[] a = intersectionToPixel(ends.get(0)), b = intersectionToPixel(ends.get(1));
        return new double[]{(a[0]+b[0])/2, (a[1]+b[1])/2};
    }

    // ================================================================
    // HUD
    // ================================================================

    private void updateResourceHUD() {
        Player p = facade.getCurrentPlayer();
        if (p == null) return;
        woodCount.setText(String.valueOf(p.getResourceCount(ResourceType.WOOD)));
        brickCount.setText(String.valueOf(p.getResourceCount(ResourceType.BRICK)));
        wheatCount.setText(String.valueOf(p.getResourceCount(ResourceType.WHEAT)));
        oreCount.setText(String.valueOf(p.getResourceCount(ResourceType.ORE)));
        bananaCount.setText(String.valueOf(p.getResourceCount(ResourceType.BANANA)));
    }

    private void updatePlayerCards() {
        playerCardsContainer.getChildren().clear();
        // TODO (Orang 3): ganti dengan facade.getAllPlayers()
        List<Player> display = (players != null && !players.isEmpty()) ? players
            : (facade.getCurrentPlayer() != null ? List.of(facade.getCurrentPlayer()) : List.of());
        for (Player p : display) {
            HBox card = new HBox(8);
            card.setPadding(new Insets(8, 12, 8, 12));
            card.setAlignment(Pos.CENTER_LEFT);
            card.setStyle("-fx-background-color: " + BananaTheme.HEADER_BG_HEX + "; -fx-background-radius: 8;");
            Circle dot = new Circle(6, playerColor(p));
            Label name = new Label(p.getName());
            name.setFont(Font.font("Inter", FontWeight.BOLD, 13));
            name.setTextFill(Color.web("#3B2B0F"));
            card.getChildren().addAll(dot, name);
            playerCardsContainer.getChildren().add(card);
        }
        vpLabel.setText("?"); cardCountLabel.setText("?");
    }

    private void updateButtonStates(boolean rollDone) {
        rollDiceButton.setDisable(rollDone);
        tradeButton.setDisable(!rollDone); buildRoadButton.setDisable(!rollDone);
        buildWatchtowerButton.setDisable(!rollDone); upgradeLabButton.setDisable(!rollDone);
        buyCardButton.setDisable(!rollDone); endTurnButton.setDisable(!rollDone);
    }

    private void enableBuildAndTradeButtons() {
        rollDiceButton.setDisable(true);
        tradeButton.setDisable(false); buildRoadButton.setDisable(false);
        buildWatchtowerButton.setDisable(false); upgradeLabButton.setDisable(false);
        buyCardButton.setDisable(false); endTurnButton.setDisable(false);
        phaseLabel.setText("BUILD / TRADE");
    }

    // ================================================================
    // Helper
    // ================================================================

    private Color playerColor(Player p) {
        if (p == null) return Color.GRAY;
        // getColor() mengembalikan PlayerColor enum — pakai name()
        return PLAYER_COLORS.getOrDefault(p.getColor().name(), Color.GRAY);
    }

    private Color terrainColor(TerrainType t) {
        return switch (t) {
            case FOREST       -> Color.web("#2E7D32");
            case HILL         -> Color.web("#8D6E63");
            case FIELD        -> Color.web("#F9A825");
            case MOUNTAIN     -> Color.web("#546E7A");
            case BANANAGARDEN -> Color.web("#FFEE58");
            case DESERT       -> Color.web("#FFF9C4");
        };
    }

    private void loadImages() {
        Map<TerrainType, String> paths = new EnumMap<>(TerrainType.class);
        paths.put(TerrainType.FOREST,       "/assets/hexagon/Forest.png");
        paths.put(TerrainType.HILL,         "/assets/hexagon/Hill.png");
        paths.put(TerrainType.FIELD,        "/assets/hexagon/Field.png");
        paths.put(TerrainType.MOUNTAIN,     "/assets/hexagon/Mountain.png");
        paths.put(TerrainType.BANANAGARDEN, "/assets/hexagon/BananaGarden.png");
        paths.put(TerrainType.DESERT,       "/assets/hexagon/Beach.png");

        paths.forEach((terrain, path) -> {
            try {
                var stream = GameScreen.class.getResourceAsStream(path);
                if (stream != null) {
                    terrainImages.put(terrain, new Image(stream));
                } else {
                    System.err.println("[GameScreen] Resource tidak ditemukan: " + path);
                }
            } catch (Exception ex) {
                System.err.println("[GameScreen] Gagal load: " + path + " — " + ex.getMessage());
            }
        });
    }
}