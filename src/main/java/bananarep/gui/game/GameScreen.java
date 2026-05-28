package bananarep.gui.game;

import bananarep.gui.base.AnimatedScreen;
import bananarep.gui.theme.BananaTheme;
import bananarep.infra.GameEvent;
import bananarep.infra.GameEvent.EventType;
import bananarep.infra.GameEventBus;
import bananarep.infra.GameEventBus.SubscriptionToken;
import bananarep.infra.GameFacade;
import bananarep.interfaces.Player;
import bananarep.model.board.*;

import javafx.application.Platform;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.List;

/**
 * GameScreen — layar utama game.
 *
 * Dipecah menjadi 4 file agar lebih mudah dikelola:
 *   GameScreen        — root class, layout, event bus, action handlers
 *   GameBoardRenderer — Canvas rendering hex map
 *   GameRightPanel    — Activity log, bank, player cards
 *   GameBottomBar     — Resource bar, timer, action buttons
 *
 * === Integrasi dengan LobbyController (TODO Orang 3) ===
 *   GameScreen screen = new GameScreen(players, board);
 *   SceneManager.getInstance().setScreen(Screen.GAME, screen);
 *   SceneManager.getInstance().navigate(Screen.GAME);
 */
public class GameScreen extends AnimatedScreen {

    // ── Data dari constructor ──────────────────────────────
    private List<Player> initPlayers;
    private Board        initBoard;

    // ── Services (diinit di buildUI karena super() memanggil buildUI sebelum field siap) ──
    private GameFacade   facade;
    private GameEventBus bus;
    private List<SubscriptionToken> tokens;
    private Board board;
    private List<Player> players;

    // ── Sub-components ────────────────────────────────────
    private GameBoardRenderer renderer;
    private GameRightPanel    rightPanel;
    private GameBottomBar     bottomBar;

    // ── Click mode ────────────────────────────────────────
    private enum ClickMode { NONE, PLACE_SETTLEMENT, PLACE_ROAD, MOVE_ROBBER }
    private ClickMode clickMode;

    // ================================================================
    // Constructors
    // ================================================================

    /**
     * Constructor utama — dipanggil dari LobbyController (TODO Orang 3).
     */
    public GameScreen(List<Player> players, Board board) {
        super(new BorderPane());
        this.initPlayers = players;
        this.initBoard   = board;
    }

    /**
     * Constructor dummy untuk testing tanpa LobbyController.
     * TODO (Orang 3): Hapus setelah LobbyController selesai.
     */
    public GameScreen() {
        super(new BorderPane());
        this.initPlayers = new ArrayList<>();
        this.initBoard   = null; // akan diset via setBoard() di Platform.runLater
    }

    // ================================================================
    // buildUI — dipanggil oleh BaseScreen constructor
    // SEMUA field harus diinisialisasi di sini
    // ================================================================

    @Override
    protected void buildUI() {
        // Inisiasi semua field di sini karena super() memanggil buildUI()
        // sebelum constructor body dieksekusi
        this.facade   = GameFacade.getInstance();
        this.bus      = GameEventBus.getInstance();
        this.tokens   = new ArrayList<>();
        this.clickMode = ClickMode.NONE;
        this.players  = initPlayers != null ? initPlayers : new ArrayList<>();
        this.bus.clearAll();

        // Buat sub-components
        renderer   = new GameBoardRenderer();
        rightPanel = new GameRightPanel();
        bottomBar  = new GameBottomBar();

        // Rakit layout
        BorderPane root = (BorderPane) this.root;
        root.setStyle("-fx-background-color: #1a2744;");
        root.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        root.setCenter(renderer.getContainer());
        root.setRight(rightPanel.getRoot());
        root.setBottom(bottomBar.getRoot());

        // Wire action buttons
        bottomBar.rollDiceButton.setOnAction(e        -> handleRollDice());
        bottomBar.tradeButton.setOnAction(e           -> handleTrade());
        bottomBar.buildRoadButton.setOnAction(e       -> handleBuildRoad());
        bottomBar.buildWatchtowerButton.setOnAction(e -> handleBuildWatchtower());
        bottomBar.upgradeLabButton.setOnAction(e      -> handleUpgradeLab());
        bottomBar.buyCardButton.setOnAction(e         -> handleBuyCard());
        bottomBar.endTurnButton.setOnAction(e         -> handleEndTurn());

        // Wire overlay click untuk papan
        renderer.getOverlay().setOnMouseClicked(event -> {
            if (board == null || clickMode == ClickMode.NONE) return;
            double mx = event.getX(), my = event.getY();
            switch (clickMode) {
                case PLACE_SETTLEMENT -> handleIntersectionClick(mx, my);
                case PLACE_ROAD       -> handlePathClick(mx, my);
                case MOVE_ROBBER      -> handleTileClick(mx, my);
                default               -> {}
            }
        });

        subscribeToEvents();

        // Set board setelah layout selesai via Platform.runLater
        // Fix: board tidak pernah muncul karena initBoard diset di constructor body
        // setelah super() dipanggil, tapi buildUI() sudah berjalan di super()
        Platform.runLater(() -> {
            List<Player> playersToUse = initPlayers != null ? initPlayers : new ArrayList<>();
            Board boardToUse = initBoard != null
                ? initBoard
                : new StandardMapGenerator().generateBoard();
            setBoard(playersToUse, boardToUse);
        });

        bottomBar.updateButtonStates(false);
        bottomBar.rollDiceButton.setDisable(false);
        bottomBar.setStatus("Place your first Watchtower");
    }

    // ================================================================
    // setBoard — dipanggil setelah layout siap
    // ================================================================

    /**
     * Set board dan players, lalu render.
     * Dipanggil dari LobbyController (TODO Orang 3) atau dari buildUI() via Platform.runLater.
     */
    public void setBoard(List<Player> players, Board board) {
        this.players = players;
        this.board   = board;
        renderer.setBoard(board);
        rightPanel.updatePlayerCards(players, renderer.getMinionImages(), renderer);
    }

    // ================================================================
    // AnimationTimer
    // ================================================================

    @Override
    protected void tick(long now) {
        // TODO: animasi GIF tile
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
        tokens.add(bus.subscribe(EventType.RESOURCE_PRODUCED, e -> Platform.runLater(() -> onResourceProduced())));
        tokens.add(bus.subscribe(EventType.SETTLEMENT_BUILT,  e -> Platform.runLater(() -> onBuildingPlaced(e))));
        tokens.add(bus.subscribe(EventType.CITY_BUILT,        e -> Platform.runLater(() -> onBuildingPlaced(e))));
        tokens.add(bus.subscribe(EventType.ROAD_BUILT,        e -> Platform.runLater(() -> onRoadBuilt())));
        tokens.add(bus.subscribe(EventType.ROBBER_MOVED,      e -> Platform.runLater(() -> onRobberMoved())));
        tokens.add(bus.subscribe(EventType.VICTORY_DECLARED,  e -> Platform.runLater(() -> onVictory(e))));
    }

    private void onTurnStarted(GameEvent e) {
        Player current = facade.getCurrentPlayer();
        Color pColor   = current != null ? renderer.playerColor(current) : Color.GRAY;
        bottomBar.setActivePlayer(e.getSource(), pColor);
        bottomBar.setPhase("ROLL");
        bottomBar.setStatus("Roll the dice to start your turn.");
        bottomBar.updateButtonStates(false);
        bottomBar.rollDiceButton.setDisable(false);
        renderer.render();
        bottomBar.updateResourceHUD(current);
        rightPanel.updatePlayerCards(players, renderer.getMinionImages(), renderer);
        rightPanel.addLog(e.getSource() + "'s turn started", Color.web(BananaTheme.BROWN_HEX));
    }

    private void onTurnEnded(GameEvent e) {
        bottomBar.updateButtonStates(false);
        bottomBar.setStatus("Turn ended.");
        rightPanel.addLog(e.getSource() + " ended turn", Color.GRAY);
    }

    private void onDiceRolled(GameEvent e) {
        int total = (int) e.getPayload();
        bottomBar.setPhase("BUILD / TRADE");
        bottomBar.setStatus("Rolled " + total + "!");
        bottomBar.enableBuildAndTradeButtons();
        bottomBar.updateResourceHUD(facade.getCurrentPlayer());
        rightPanel.addLog(e.getSource() + " rolled a " + total, Color.web(BananaTheme.BROWN_HEX));
    }

    private void onDiceSeven(GameEvent e) {
        bottomBar.setPhase("ROBBER");
        bottomBar.setStatus("Rolled 7! Move the Purple Nimon.");
        bottomBar.rollDiceButton.setDisable(true);
        clickMode = ClickMode.MOVE_ROBBER;
        rightPanel.addLog(e.getSource() + " rolled 7 — robber!", Color.web("#E53935"));
    }

    private void onTimerTick(GameEvent e) {
        int remaining = (int) e.getPayload();
        int mins = remaining / 60, secs = remaining % 60;
        bottomBar.updateTimerLabel(
            String.format("%02d:%02d", mins, secs),
            remaining < 15 ? Color.web("#E53935") : Color.web(BananaTheme.GOLD_HEX)
        );
    }

    private void onTimerExpired(GameEvent e) {
        bottomBar.updateTimerLabel("00:00", Color.web("#E53935"));
        bottomBar.setStatus("Time's up!");
        rightPanel.addLog("Time expired — turn ended automatically", Color.web("#E53935"));
    }

    private void onResourceProduced() {
        bottomBar.updateResourceHUD(facade.getCurrentPlayer());
    }

    private void onBuildingPlaced(GameEvent e) {
        renderer.render();
        bottomBar.updateResourceHUD(facade.getCurrentPlayer());
        rightPanel.updatePlayerCards(players, renderer.getMinionImages(), renderer);
        bottomBar.setStatus("Building placed!");
        clickMode = ClickMode.NONE;
        rightPanel.addLog(e.getSource() + " placed a building", Color.web(BananaTheme.GOLD_DARK_HEX));
    }

    private void onRoadBuilt() {
        renderer.render();
        bottomBar.updateResourceHUD(facade.getCurrentPlayer());
        bottomBar.setStatus("Road built!");
        clickMode = ClickMode.NONE;
    }

    private void onRobberMoved() {
        renderer.render();
        bottomBar.setStatus("Purple Nimon moved!");
        clickMode = ClickMode.NONE;
        bottomBar.enableBuildAndTradeButtons();
    }

    private void onVictory(GameEvent e) {
        bottomBar.updateButtonStates(false);
        bottomBar.setStatus("🎉 " + e.getPayload() + " WINS!");
        bottomBar.setPhase("GAME OVER");
        rightPanel.addLog("🎉 " + e.getPayload() + " WINS!", Color.web(BananaTheme.GOLD_HEX));
        // TODO: SceneManager.getInstance().navigate(Screen.ENDING);
    }

    // ================================================================
    // Action handlers
    // ================================================================

    private void handleRollDice() {
        Player p = facade.getCurrentPlayer();
        if (p != null) facade.rollDice(p, 0, 0);
        else bottomBar.setStatus("No active player.");
    }

    private void handleTrade() {
        bottomBar.setStatus("Trade dialog...");
        // TODO (Orang 5): DialogUtils.showTradeDialog(facade.getCurrentPlayer());
    }

    private void handleBuildRoad() {
        clickMode = ClickMode.PLACE_ROAD;
        bottomBar.setStatus("Click a path to build a road.");
    }

    private void handleBuildWatchtower() {
        clickMode = ClickMode.PLACE_SETTLEMENT;
        bottomBar.setStatus("Click an intersection to place a Watchtower.");
    }

    private void handleUpgradeLab() {
        clickMode = ClickMode.PLACE_SETTLEMENT;
        bottomBar.setStatus("Click your Watchtower to upgrade to Lab.");
    }

    private void handleBuyCard() {
        Player p = facade.getCurrentPlayer();
        if (p != null) facade.buyDevelopmentCard(p);
        bottomBar.updateResourceHUD(p);
    }

    private void handleEndTurn() {
        Player p = facade.getCurrentPlayer();
        if (p != null) facade.endTurn(p);
    }

    // ================================================================
    // Klik papan — meneruskan ke renderer untuk koordinat
    // ================================================================

    private void handleIntersectionClick(double mx, double my) {
        if (board == null) return;
        Intersection nearest = null;
        double minDist = GameBoardRenderer.INTERSECTION_HIT_RADIUS
                         * (renderer.getHexSize() / 64.0);
        for (Intersection i : board.getAllIntersections()) {
            double[] px = renderer.intersectionToPixel(i);
            double dist = Math.hypot(px[0] - mx, px[1] - my);
            if (dist < minDist) { minDist = dist; nearest = i; }
        }
        if (nearest != null) {
            Player p = facade.getCurrentPlayer();
            if (p != null) facade.buildSettlement(p, String.valueOf(nearest.getId()));
        }
    }

    private void handlePathClick(double mx, double my) {
        if (board == null) return;
        Path nearest = null;
        double minDist = renderer.getHexSize() * 0.5;
        for (Path p : board.getAllPaths()) {
            double[] c = renderer.pathMidpointPixel(p);
            double dist = Math.hypot(c[0] - mx, c[1] - my);
            if (dist < minDist) { minDist = dist; nearest = p; }
        }
        if (nearest != null) {
            Player p = facade.getCurrentPlayer();
            if (p != null) facade.buildRoad(p, String.valueOf(nearest.getId()));
        }
    }

    private void handleTileClick(double mx, double my) {
        if (board == null) return;
        HexTile nearest = null;
        double minDist = renderer.getHexSize();
        for (HexTile tile : board.getAllTiles()) {
            double[] px = renderer.tileToPixel(tile);
            double dist = Math.hypot(px[0] - mx, px[1] - my);
            if (dist < minDist) { minDist = dist; nearest = tile; }
        }
        if (nearest != null) {
            Player p = facade.getCurrentPlayer();
            if (p != null) facade.moveRobber(p, String.valueOf(nearest.getId()));
        }
    }
}