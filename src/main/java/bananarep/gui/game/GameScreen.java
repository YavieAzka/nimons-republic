package bananarep.gui.game;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;

import bananarep.gui.base.AnimatedScreen;
import bananarep.gui.dialog.DiscardDialogController;
import bananarep.gui.dialog.StealDialogController;
import bananarep.gui.dialog.TurnTransitionController;
import bananarep.gui.ending.EndingScreen;
import bananarep.gui.theme.BananaTheme;
import bananarep.infra.DiceService;
import bananarep.infra.GameEvent;
import bananarep.infra.GameEvent.EventType;
import bananarep.infra.GameEventBus;
import bananarep.infra.GameEventBus.SubscriptionToken;
import bananarep.infra.GameFacade;
import bananarep.infra.TimerService;
import bananarep.interfaces.Player;
import bananarep.manager.BuildManager;
import bananarep.manager.CardManager;
import bananarep.manager.ProductionManager;
import bananarep.manager.RobberManager;
import bananarep.manager.ScoreManager;
import bananarep.manager.TradeManager;
import bananarep.manager.TurnManager;
import bananarep.model.board.Board;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;
import bananarep.model.board.StandardMapGenerator;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.Color;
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
    private Queue<Map.Entry<Player, Integer>> discardQueue = new LinkedList<>();

    private String lastActivePlayerName = null;
    private Timeline rollAnimation;
    private boolean isRolling = false;
    private boolean normalPlayStarted = false;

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

        String cssUrl = getClass().getResource("/css/game-style.css").toExternalForm();
        root.getStylesheets().add(cssUrl);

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

        rightPanel.getSetManualDiceButton().setOnAction(e -> handleSetManualDice());
        // Ikat status disable tombol manual agar sama persis dengan tombol Roll utama
        rightPanel.getSetManualDiceButton().disableProperty().bind(bottomBar.rollDiceButton.disableProperty());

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

        // Wire overlay hover untuk indikator (Didaftarkan sejajar, BUKAN di dalam click)
        renderer.getOverlay().setOnMouseMoved(e -> handleMouseMoved(e.getX(), e.getY()));

        subscribeToEvents();

        // Set board setelah layout selesai via Platform.runLater
        // Fix: board tidak pernah muncul karena initBoard diset di constructor body
        // setelah super() dipanggil, tapi buildUI() sudah berjalan di super()
        Platform.runLater(() -> {
            if (facade.getTurnManager() == null) {
                List<Player> playersToUse = initPlayers != null ? initPlayers : new ArrayList<>();
                Board boardToUse = initBoard != null
                    ? initBoard
                    : new StandardMapGenerator().generateBoard();
                setBoard(playersToUse, boardToUse);

                // ── TAMBAHKAN KODE INI UNTUK INISIALISASI BACKEND PERMAINAN ──
                bananarep.context.TurnContext turnContext = new bananarep.context.TurnContext(playersToUse);
                DiceService diceService = new DiceService();
                TimerService timerService = new TimerService();

                // Instansiasi Context & Managers
                bananarep.context.EconomyContext economyContext = new bananarep.context.EconomyContext();
                bananarep.context.PlayerContext playerContext = new bananarep.context.PlayerContext(playersToUse);
                bananarep.context.BoardContext boardContext = new bananarep.context.BoardContext(boardToUse.getAllTiles(), boardToUse.getAllHarbors(), -1);
                bananarep.context.CardContext cardContext = new bananarep.context.CardContext(new ArrayList<>());
                bananarep.model.card.Deck deck = new bananarep.model.card.Deck();
                deck.initStandard();

                TurnManager turnManager = new TurnManager(turnContext, diceService, timerService);
                ProductionManager prodManager = new ProductionManager(boardToUse, economyContext, playerContext);
                ScoreManager scoreManager = new ScoreManager(facade, boardToUse);
                BuildManager buildManager = new BuildManager(facade, boardToUse, scoreManager);
                RobberManager robberManager = new RobberManager(boardToUse, boardContext, playerContext, economyContext);
                TradeManager tradeManager = new TradeManager(facade, boardToUse);
                CardManager cardManager = new CardManager(cardContext, playerContext, turnContext, deck, facade);

                // Sambungkan ke Facade utama
                facade.init(turnManager, prodManager, buildManager, cardManager, robberManager, tradeManager, scoreManager, diceService, boardToUse);
                facade.setTimerService(timerService);
                facade.setDeck(deck);
                facade.setContexts(turnContext, boardContext, playerContext, economyContext, cardContext);

                // Inisialisasi otomatisasi bot
                bananarep.infra.BotManager.init(facade);

                // ── MEMULAI ALUR GILIRAN PERMAINAN ──
                // Pilihan untuk Testing/Demo: 
                // Jika ingin langsung menguji lemparan dadu & pertambahan resource (melewati fase setup):
                // turnManager.startNormalPlay();
                
                // Jika ingin menjalankan alur resmi dari fase peletakan bangunan awal:
                turnManager.startGame();
                renderer.setRobberTileId(0);
            } else {
                // Game loaded! Reuse the existing board and players from facade.
                this.board = facade.getBoard();
                this.players = facade.getAllPlayers();
                setBoard(this.players, this.board);

                // Update bottom resource bar and right player list
                bottomBar.updateResourceHUD(facade.getCurrentPlayer());
                rightPanel.updatePlayerCards(players, facade.getCurrentPlayer(), renderer.getMinionImages(), renderer);

                // Picu event awal agar komponen HUD bawah memperbarui nama pemain aktif pertama kali
                bus.publish(new GameEvent(EventType.TURN_STARTED, facade.getTurnManager().getCurrentPlayer().getName()));
            }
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
        // Tambahkan facade.getCurrentPlayer()
        rightPanel.updatePlayerCards(players, facade.getCurrentPlayer(), renderer.getMinionImages(), renderer);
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
        tokens.add(bus.subscribe(EventType.TRADE_ACCEPTED,    e -> Platform.runLater(() -> onTradeAccepted(e))));
        tokens.add(bus.subscribe(EventType.VICTORY_DECLARED,  e -> Platform.runLater(() -> onVictory(e))));
        tokens.add(bus.subscribe(EventType.RESOURCE_DISCARDED, e -> Platform.runLater(() -> onResourceDiscarded(e))));
    }

    private void refreshUI() {
        Player current = facade.getCurrentPlayer();
        bottomBar.updateResourceHUD(current);
        rightPanel.updatePlayerCards(players, current, renderer.getMinionImages(), renderer);
        rightPanel.updateBank(facade.getEconomyContext(), facade.getDeckSize());
    }

    private void onTurnStarted(GameEvent e) {
        if (clickMode == ClickMode.MOVE_ROBBER) return;

        // Abaikan event dari SYSTEM — bukan pergantian giliran pemain
        if ("SYSTEM".equals(e.getSource())) return;

        Player current = facade.getCurrentPlayer();
        String incomingName = e.getSource();
        String payloadStr = (e.getPayload() instanceof String) ? (String) e.getPayload() : "";

        // Dialog hanya muncul saat pemain benar-benar berganti
        // dan bukan sekadar transisi instruksi dalam giliran yang sama
        boolean isPlayerChange = lastActivePlayerName != null
                && !incomingName.equals(lastActivePlayerName)
                && current != null;

        final Player capturedCurrent = current;
        Runnable applyUI = () -> {
            Color pColor = capturedCurrent != null ? renderer.playerColor(capturedCurrent) : Color.GRAY;
            bottomBar.setActivePlayer(e.getSource(), pColor);

            boolean isBot = (capturedCurrent instanceof bananarep.model.player.BotPlayer);
            bottomBar.setBotTurn(isBot);

            if (!facade.isSetupPhase() && facade.hasRolledThisTurn()) {
                bottomBar.setPhase("BUILD / TRADE");
                if (!isBot) {
                    bottomBar.enableBuildAndTradeButtons();
                }
                this.clickMode = ClickMode.NONE;
                rightPanel.setGameInstruction("🔨 Bangun, berdagang, atau akhiri giliran.");
                
                renderer.render();
                bottomBar.updateResourceHUD(capturedCurrent);
                rightPanel.updatePlayerCards(players, capturedCurrent, renderer.getMinionImages(), renderer);
                rightPanel.updateBank(facade.getEconomyContext(), facade.getDeckSize());
                return; // Hentikan eksekusi di sini agar tidak tertimpa kondisi di bawahnya
            }

            String instruction = !payloadStr.isEmpty()
                    ? payloadStr
                    : "Giliran " + e.getSource() + ". Silakan lempar dadu!";

            rightPanel.setGameInstruction(instruction);
            rightPanel.setDiceAnimation("");

            if (instruction.contains("Pos Pantau") || instruction.contains("setup pertama")) {
                bottomBar.setPhase("SETUP: WATCHTOWER");
                if (!isBot) bottomBar.disableAllActionButtons();
                this.clickMode = isBot ? ClickMode.NONE : ClickMode.PLACE_SETTLEMENT;

            } else if (instruction.contains("Pipa Transportasi")) {
                bottomBar.setPhase("SETUP: ROAD");
                if (!isBot) bottomBar.disableAllActionButtons();
                this.clickMode = isBot ? ClickMode.NONE : ClickMode.PLACE_ROAD;

            } else if (instruction.contains("Lempar dadu") || instruction.contains("menentukan urutan")) {
                bottomBar.setPhase("ROLL");
                if (!isBot) {
                    bottomBar.updateButtonStates(false);
                    bottomBar.rollDiceButton.setDisable(false);
                }
                this.clickMode = ClickMode.NONE;

            } else {  
                bottomBar.setPhase("ROLL");
                if (!isBot) {
                    bottomBar.updateButtonStates(false);
                    bottomBar.rollDiceButton.setDisable(false);
                }
                this.clickMode = ClickMode.NONE;
                rightPanel.setGameInstruction("🎲 Giliran " + e.getSource() + " — lempar dadu!");
            }

            renderer.render();
            bottomBar.updateResourceHUD(capturedCurrent);
            rightPanel.updatePlayerCards(players, capturedCurrent, 
                    renderer.getMinionImages(), renderer);
            rightPanel.updateBank(facade.getEconomyContext(), facade.getDeckSize());
            rightPanel.addLog(e.getSource() + "'s turn started", Color.web(BananaTheme.BROWN_HEX));
        };

        if (isPlayerChange) {
            bottomBar.disableAllActionButtons();
            bottomBar.rollDiceButton.setDisable(true);
            clickMode = ClickMode.NONE;
            rightPanel.setGameInstruction("⏳ Serahkan perangkat ke " + incomingName + "...");

            new TurnTransitionController(
                renderer.getContainer(),
                current,
                applyUI
            ).show();
        } else {
            applyUI.run();
        }

        lastActivePlayerName = incomingName;
    }

    private void onTurnEnded(GameEvent e) {
        bottomBar.updateButtonStates(false);
        bottomBar.setStatus("Turn ended.");
        rightPanel.addLog(e.getSource() + " ended turn", Color.GRAY);
    }

    private void onDiceRolled(GameEvent e) {
        if (facade.isSetupPhase()) return; 
        
        // ── AMAN DARI ERROR: Ambil total langsung dari facade ──
        int total = facade.getLastDiceTotal(); 
        
        bottomBar.setPhase("BUILD / TRADE");
        bottomBar.setStatus("Rolled " + total + "!");
        bottomBar.enableBuildAndTradeButtons();
        
        refreshUI();
        rightPanel.setDiceAnimation("🎲 " + total);
        rightPanel.addLog(e.getSource() + " rolled a " + total, Color.web(BananaTheme.BROWN_HEX));
        rightPanel.setGameInstruction("🔨 Bangun, berdagang, atau akhiri giliran.");
    }

    private void onDiceSeven(GameEvent e) {
        rightPanel.setGameInstruction("Dadu 7! Buang kartu jika perlu, lalu pindahkan Nimon Ungu.");
        System.out.println("[DEBUG] onDiceSeven dipanggil, source: " + e.getSource());
        bottomBar.rollDiceButton.setDisable(true);
        rightPanel.setDiceAnimation("🎲 7");
        refreshUI();
        rightPanel.addLog(e.getSource() + " rolled 7 — robber!", Color.web("#E53935"));

        // Bangun antrian discard dan proses — jika tidak ada yang harus discard,
        // processNextDiscard() langsung set clickMode = MOVE_ROBBER
        Map<Player, Integer> reqs = facade.getDiscardRequirements();
        discardQueue.clear();
        discardQueue.addAll(reqs.entrySet());
        processNextDiscard();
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
        refreshUI();
    }

    private void onTradeAccepted(GameEvent e) {
        refreshUI();
        rightPanel.addLog("Trade executed successfully!", Color.web("#4AAA4A"));
    }

    private void onBuildingPlaced(GameEvent e) {
        renderer.render();
        refreshUI();
        bottomBar.setStatus("Building placed!");
        clickMode = ClickMode.NONE;
        rightPanel.addLog(e.getSource() + " placed a building", Color.web(BananaTheme.GOLD_DARK_HEX));
    }

    private void onRoadBuilt() {
        renderer.render();
        refreshUI();
        bottomBar.setStatus("Road built!");
        clickMode = ClickMode.NONE;
    }

    private void onRobberMoved() {
        int newRobberHexId = facade.getBoardContext().getRobberHexId();
        renderer.setRobberTileId(newRobberHexId);
        renderer.setHoveredTileId(-1); // clear hover
        renderer.render();
        refreshUI();
        clickMode = ClickMode.NONE;

        Player activePlayer = facade.getCurrentPlayer();
        int robberHexId = facade.getBoardContext().getRobberHexId();
        HexTile robberTile = facade.getBoard().getTileById(robberHexId);
        List<Player> candidates = facade.getStealCandidates(robberHexId, activePlayer);

        if (!candidates.isEmpty()) {
            new StealDialogController(
                renderer.getContainer(),
                facade.getRobberManager(),
                activePlayer,
                robberTile,
                victim -> {
                    facade.stealResource(activePlayer, victim);
                    refreshUI();
                    rightPanel.addLog(activePlayer.getName() + " stole from " + victim.getName(), Color.web("#E53935"));
                    rightPanel.setGameInstruction("Bangun, berdagang, atau akhiri giliran.");
                    bottomBar.enableBuildAndTradeButtons();
                },
                () -> {
                    rightPanel.setGameInstruction("Bangun, berdagang, atau akhiri giliran.");
                    bottomBar.enableBuildAndTradeButtons();
                }
                
            ).show();
        } else {
            bottomBar.setStatus("Purple Nimon moved!");
            rightPanel.addLog("Purple Nimon moved — no steal targets.", Color.GRAY);
            rightPanel.setGameInstruction("🔨 Bangun, berdagang, atau akhiri giliran.");
            bottomBar.enableBuildAndTradeButtons();
        }
    }

    private void onVictory(GameEvent e) {
        bottomBar.updateButtonStates(false);
        bottomBar.setStatus("🎉 " + e.getPayload() + " WINS!");
        bottomBar.setPhase("GAME OVER");
        rightPanel.addLog("🎉 " + e.getPayload() + " WINS!", Color.web(BananaTheme.GOLD_HEX));
        
        // Navigate to Ending Screen after a short delay
        javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(javafx.util.Duration.seconds(3));
        pause.setOnFinished(event -> {
            EndingScreen endingScreen = new EndingScreen(players);
            bananarep.gui.SceneManager.getInstance().setScreen(bananarep.gui.SceneManager.Screen.ENDING, endingScreen);
            bananarep.gui.SceneManager.getInstance().navigate(bananarep.gui.SceneManager.Screen.ENDING);
        });
        pause.play();
    }

    // ================================================================
    // Action handlers
    // ================================================================

    private void handleRollDice() {
        if (isRolling) return;
        Player p = facade.getCurrentPlayer();
        if (p == null) return;

        isRolling = true;
        bottomBar.rollDiceButton.setDisable(true);

        Thread t = new Thread(() -> {
            try {
                Thread.sleep(800);
            } catch (InterruptedException ignored) {}
            Platform.runLater(() -> {
                facade.rollDice(p, 0, 0);
                int total = facade.getLastDiceTotal();
                rightPanel.setDiceAnimation("🎲 " + total);
                isRolling = false;
                
                // ── JARING PENGAMAN: Paksa tombol menyala tanpa menunggu Event Bus ──
                if (total != 7) {
                    bottomBar.setPhase("BUILD / TRADE");
                    bottomBar.setStatus("Rolled " + total + "!");
                    bottomBar.enableBuildAndTradeButtons();
                    refreshUI();
                    rightPanel.setGameInstruction("🔨 Bangun, berdagang, atau akhiri giliran.");
                }
            });
        });
        t.setDaemon(true);
        t.start();
    }

    private void handleTrade() {
        Player activePlayer = facade.getCurrentPlayer();
        if (activePlayer == null) return;
        new bananarep.gui.dialog.TradeDialogController(
            renderer.getContainer(),
            facade,
            activePlayer,
            () -> bottomBar.updateResourceHUD(activePlayer)
        ).show();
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
            if (!isIntersectionValidForSettlement(nearest)) {
                return; 
            }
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
            if (!isPathValidForHighlight(nearest)) {
                return; // Batalkan aksi klik di sini
            }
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

    private void handleMouseMoved(double mx, double my) {
        if (board == null) return;
        boolean isHoveringTarget = false;
        
        int currentHoveredIntersectionId = -1;
        int currentHoveredPathId         = -1;
        int currentHoveredTileId = -1;

        if (clickMode == ClickMode.PLACE_SETTLEMENT) {
            double minDist = renderer.getHexSize() * 0.3; 
            for (Intersection i : board.getAllIntersections()) {
                if (!isIntersectionValidForSettlement(i)) continue; 
                double[] px = renderer.intersectionToPixel(i);
                if (Math.hypot(px[0] - mx, px[1] - my) < minDist) {
                    isHoveringTarget = true;
                    currentHoveredIntersectionId = i.getId(); 
                    break;
                }
            }
        } else if (clickMode == ClickMode.PLACE_ROAD) {
            double minDist = renderer.getHexSize() * 0.3;
            for (Path p : board.getAllPaths()) {
                // KUNCI UTAMA: Hanya proses jika koordinat dekat DAN jalurnya valid!
                if (isPathValidForHighlight(p)) {
                    double[] c = renderer.pathMidpointPixel(p);
                    if (Math.hypot(c[0] - mx, c[1] - my) < minDist) {
                        isHoveringTarget = true;
                        currentHoveredPathId = p.getId(); // Mengunci ID path yang valid
                        break;
                    }
                }
            }
        }

        if (clickMode == ClickMode.MOVE_ROBBER) {
            double minDist = renderer.getHexSize();
            for (HexTile tile : board.getAllTiles()) {
                double[] px = renderer.tileToPixel(tile);
                if (Math.hypot(px[0] - mx, px[1] - my) < minDist) {
                    // Tidak bisa hover tile yang sudah ditempati robber
                    if (tile.getId() != renderer.getRobberTileId()) {
                        currentHoveredTileId = tile.getId();
                    }
                    break;
                }
            }
        }

        // Tambahkan kondisi re-render untuk tile hover:
        if (renderer.getHoveredTileId() != currentHoveredTileId) {
            renderer.setHoveredTileId(currentHoveredTileId);
            renderer.render();
        }

        // ── AKSI RE-RENDER JIKA STATUS HOVER BERUBAH ──
        if (renderer.getHoveredIntersectionId() != currentHoveredIntersectionId ||
            renderer.getHoveredPathId() != currentHoveredPathId) {
            
            renderer.setHoveredIntersectionId(currentHoveredIntersectionId);
            renderer.setHoveredPathId(currentHoveredPathId);
            renderer.render(); // Picu gambar ulang canvas secara instan
        }

        // Ubah kursor menjadi tangan jika menyorot target yang valid
        if (isHoveringTarget) {
            root.setCursor(javafx.scene.Cursor.HAND);
        } else {
            root.setCursor(javafx.scene.Cursor.DEFAULT);
        }
    }

    private boolean isPathValidForHighlight(Path path) {
        if (board == null || path == null || !path.isEmpty()) return false;

        // Jika dalam Setup Phase, pipa wajib menempel dengan Pos Pantau yang baru dipasang
        if (facade.isSetupPhase()) {
            String pendingNodeId = facade.getPendingSetupIntersectionId();
            if (pendingNodeId != null) {
                return board.getIntersectionsOfPath(path).stream()
                        .anyMatch(i -> String.valueOf(i.getId()).equals(pendingNodeId));
            }
        }
        
        // Fallback untuk fase normal ke depan (bisa dikembangkan menggunakan BuildValidator)
        return true;
    }

    private void handleSetManualDice() {
        Player p = facade.getCurrentPlayer();
        if (p == null) return;

        // 1. Buat Custom Dialog
        javafx.scene.control.Dialog<int[]> dialog = new javafx.scene.control.Dialog<>();
        
        // ── HILANGKAN TITLE BAR WINDOW BAWAAN OS ──
        dialog.initStyle(javafx.stage.StageStyle.UNDECORATED);

        // 2. Styling DialogPane
        javafx.scene.control.DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.setStyle("-fx-background-color: #FDF6E3; -fx-border-color: #C8A83A; " +
                            "-fx-border-width: 3; -fx-border-radius: 5; -fx-background-radius: 5;");
        
        // Header dengan Custom Font
        javafx.scene.control.Label headerLabel = new javafx.scene.control.Label("Masukkan Nilai Dadu (1 - 6)");
        headerLabel.setFont(bananarep.gui.assets.FontLoader.pixelBold(16)); // Menggunakan font Pixelify
        headerLabel.setStyle("-fx-text-fill: #3B2B0F;");
        headerLabel.setPadding(new javafx.geometry.Insets(15, 10, 10, 10));
        dialogPane.setHeader(headerLabel);

        // 3. Buat Form Input (2 Box terpisah) dengan Custom Font
        javafx.scene.control.TextField d1Field = new javafx.scene.control.TextField();
        d1Field.setPromptText("D1");
        d1Field.setPrefWidth(55);
        d1Field.setFont(bananarep.gui.assets.FontLoader.pixelBold(14));
        d1Field.setStyle("-fx-background-color: #FFF; -fx-border-color: #C8A83A; -fx-text-fill: #3B2B0F; -fx-alignment: center;");

        javafx.scene.control.TextField d2Field = new javafx.scene.control.TextField();
        d2Field.setPromptText("D2");
        d2Field.setPrefWidth(55);
        d2Field.setFont(bananarep.gui.assets.FontLoader.pixelBold(14));
        d2Field.setStyle("-fx-background-color: #FFF; -fx-border-color: #C8A83A; -fx-text-fill: #3B2B0F; -fx-alignment: center;");

        javafx.scene.control.Label l1 = new javafx.scene.control.Label("Dadu 1:");
        l1.setFont(bananarep.gui.assets.FontLoader.pixel(12));
        l1.setStyle("-fx-text-fill: #3B2B0F;");
        
        javafx.scene.control.Label l2 = new javafx.scene.control.Label("Dadu 2:");
        l2.setFont(bananarep.gui.assets.FontLoader.pixel(12));
        l2.setStyle("-fx-text-fill: #3B2B0F;");

        javafx.scene.layout.HBox inputBox = new javafx.scene.layout.HBox(10, l1, d1Field, l2, d2Field);
        inputBox.setAlignment(javafx.geometry.Pos.CENTER);
        inputBox.setPadding(new javafx.geometry.Insets(10, 15, 15, 15));
        dialogPane.setContent(inputBox);

        // 4. Tombol OK & Cancel
        javafx.scene.control.ButtonType okButtonType = new javafx.scene.control.ButtonType("OKE", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        dialogPane.getButtonTypes().addAll(okButtonType, javafx.scene.control.ButtonType.CANCEL);

        javafx.scene.control.Button okButton = (javafx.scene.control.Button) dialogPane.lookupButton(okButtonType);
        okButton.setDisable(true); // Default mati karena kosong
        okButton.setFont(bananarep.gui.assets.FontLoader.pixelBold(12));
        okButton.setStyle("-fx-background-color: #c4a96a; -fx-text-fill: #2b1a00; -fx-cursor: hand;");
        
        javafx.scene.control.Button cancelBtn = (javafx.scene.control.Button) dialogPane.lookupButton(javafx.scene.control.ButtonType.CANCEL);
        cancelBtn.setFont(bananarep.gui.assets.FontLoader.pixelBold(12));
        cancelBtn.setStyle("-fx-background-color: #e0d0a8; -fx-text-fill: #2b1a00; -fx-cursor: hand;");

        // 5. Validasi Input Real-Time
        javafx.beans.value.ChangeListener<String> validator = (obs, oldV, newV) -> {
            boolean valid = false;
            try {
                int v1 = Integer.parseInt(d1Field.getText());
                int v2 = Integer.parseInt(d2Field.getText());
                if (v1 >= 1 && v1 <= 6 && v2 >= 1 && v2 <= 6) {
                    valid = true;
                }
            } catch (NumberFormatException e) {
                // Biarkan false jika tidak valid
            }
            okButton.setDisable(!valid); 
        };
        d1Field.textProperty().addListener(validator);
        d2Field.textProperty().addListener(validator);

        // 6. Return Data jika OKE diklik
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == okButtonType) {
                return new int[]{ Integer.parseInt(d1Field.getText()), Integer.parseInt(d2Field.getText()) };
            }
            return null;
        });

        // 7. Eksekusi
        dialog.showAndWait().ifPresent(result -> {
            if (isRolling) return;
            isRolling = true;
            bottomBar.rollDiceButton.setDisable(true);
            facade.rollDice(p, result[0], result[1]);
            
            int total = facade.getLastDiceTotal();
            rightPanel.setDiceAnimation("🎲 " + total);
            isRolling = false;

            // ── JARING PENGAMAN: Paksa tombol menyala ──
            if (total != 7) {
                bottomBar.setPhase("BUILD / TRADE");
                bottomBar.setStatus("Rolled " + total + "!");
                bottomBar.enableBuildAndTradeButtons();
                refreshUI();
                rightPanel.setGameInstruction("🔨 Bangun, berdagang, atau akhiri giliran.");
            }
        });
    }

    private boolean isIntersectionValidForSettlement(Intersection intersection) {
        if (board == null || intersection == null || !intersection.isEmpty()) return false;
        for (Intersection neighbor : board.getAdjacentIntersections(intersection)) {
            if (!neighbor.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void onResourceDiscarded(GameEvent e) {
        System.out.println("[DEBUG] onResourceDiscarded: " + e.getSource() + " harus buang " + e.getPayload());
    }

    private void processNextDiscard() {
        System.out.println("[DEBUG] processNextDiscard dipanggil, queue size: " + discardQueue.size());
        if (discardQueue.isEmpty()) {
            System.out.println("[DEBUG] Queue kosong — set MOVE_ROBBER");
            clickMode = ClickMode.MOVE_ROBBER;
            bottomBar.setStatus("Move the Purple Nimon to a new tile.");
            bottomBar.endTurnButton.setDisable(false);
            bottomBar.setPhase("ROBBER");
            rightPanel.setGameInstruction("Klik tile untuk memindahkan Nimon Ungu.");
            return;
        }

        Map.Entry<Player, Integer> next = discardQueue.poll();
        Player player = next.getKey();
        rightPanel.setGameInstruction(player.getName() + " harus membuang " + next.getValue() + " kartu.");
        System.out.println("[DEBUG] Menampilkan DiscardDialog untuk: " + player.getName());

        new DiscardDialogController(
            renderer.getContainer(),
            facade.getRobberManager(),
            player,
            7,
            discardMap -> {
                facade.executeDiscard(player, discardMap);
                refreshUI();
                processNextDiscard();
            }
        ).show();
    }
    
}