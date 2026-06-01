package bananarep.gui.game;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;

import bananarep.gui.base.AnimatedScreen;
import bananarep.gui.dialog.CardAcquiredNotification;
import bananarep.gui.dialog.CardDialogController;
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
import bananarep.interfaces.ExperimentCard;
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
import bananarep.model.board.ResourceType;
import bananarep.model.board.StandardMapGenerator;
import bananarep.model.card.MonopolyCard;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.Color;

/**
 * GameScreen — layar utama game.
 *
 * Dipecah menjadi 4 file agar lebih mudah dikelola:
 * GameScreen — root class, layout, event bus, action handlers
 * GameBoardRenderer — Canvas rendering hex map
 * GameRightPanel — Activity log, bank, player cards
 * GameBottomBar — Resource bar, timer, action buttons
 *
 * === Integrasi dengan LobbyController (TODO Orang 3) ===
 * GameScreen screen = new GameScreen(players, board);
 * SceneManager.getInstance().setScreen(Screen.GAME, screen);
 * SceneManager.getInstance().navigate(Screen.GAME);
 */
public class GameScreen extends AnimatedScreen {

    // ── Data dari constructor ──────────────────────────────
    private List<Player> initPlayers;
    private Board initBoard;

    // ── Services (diinit di buildUI karena super() memanggil buildUI sebelum field
    // siap) ──
    private GameFacade facade;
    private GameEventBus bus;
    private List<SubscriptionToken> tokens;
    private Board board;
    private List<Player> players;

    // ── Sub-components ────────────────────────────────────
    private GameBoardRenderer renderer;
    private GameRightPanel rightPanel;
    private GameBottomBar bottomBar;

    // ── Click mode ────────────────────────────────────────
    private Queue<Map.Entry<Player, Integer>> discardQueue = new LinkedList<>();

    private String lastActivePlayerName = null;
    private Timeline rollAnimation;
    private boolean normalPlayStarted = false;
    private GameInputHandler inputHandler;

    // ================================================================
    // Constructors
    // ================================================================

    /**
     * Constructor utama — dipanggil dari LobbyController (TODO Orang 3).
     */
    public GameScreen(List<Player> players, Board board) {
        super(new BorderPane());
        this.initPlayers = players;
        this.initBoard = board;
    }

    /**
     * Constructor dummy untuk testing tanpa LobbyController.
     * TODO (Orang 3): Hapus setelah LobbyController selesai.
     */
    public GameScreen() {
        super(new BorderPane());
        this.initPlayers = new ArrayList<>();
        this.initBoard = null; // akan diset via setBoard() di Platform.runLater
    }

    // ================================================================
    // buildUI — dipanggil oleh BaseScreen constructor
    // SEMUA field harus diinisialisasi di sini
    // ================================================================

    private boolean debugVictoryTriggered = false;

    @Override
    protected void buildUI() {
        // Inisiasi semua field di sini karena super() memanggil buildUI()
        // sebelum constructor body dieksekusi
        this.facade = GameFacade.getInstance();
        this.bus = GameEventBus.getInstance();
        this.tokens = new ArrayList<>();
        this.players = initPlayers != null ? initPlayers : new ArrayList<>();
        this.bus.clearAll();

        // Buat sub-components
        renderer = new GameBoardRenderer();
        rightPanel = new GameRightPanel();
        bottomBar = new GameBottomBar();

        // Rakit layout
        BorderPane root = (BorderPane) this.root;

        inputHandler = new GameInputHandler(facade, renderer, root);

        // ── BARU BOLEH SET CLICK MODE SETELAH OBJEKNYA DIBUAT ──
        inputHandler.setClickMode(GameInputHandler.ClickMode.NONE);

        String cssUrl = getClass().getResource("/css/game-style.css").toExternalForm();
        root.getStylesheets().add(cssUrl);
        root.setStyle("-fx-background-color: #1a2744;");
        root.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        root.setCenter(renderer.getContainer());
        root.setRight(rightPanel.getRoot());
        root.setBottom(bottomBar.getRoot());

        // TESTING HELPER KEY TO GET RESOURCES, 5 RESOURCES PER CLICK
        // root.setOnKeyPressed(event -> {
        // Player p = facade.getCurrentPlayer();
        // if (p == null || p instanceof bananarep.model.player.BotPlayer)
        // return;
        // if (!facade.hasRolledThisTurn())
        // return; // hanya setelah roll

        // switch (event.getCode()) {
        // case W -> {
        // p.addResource(ResourceType.WOOD, 5);
        // refreshUI();
        // }
        // case B -> {
        // p.addResource(ResourceType.BRICK, 5);
        // refreshUI();
        // }
        // case H -> {
        // p.addResource(ResourceType.WHEAT, 5);
        // refreshUI();
        // }
        // case O -> {
        // p.addResource(ResourceType.ORE, 5);
        // refreshUI();
        // }
        // case N -> {
        // p.addResource(ResourceType.BANANA, 5);
        // refreshUI();
        // }
        // default -> {
        // }
        // }
        // });

        /*
         * root.setOnKeyPressed(event -> {
         * Player p = facade.getCurrentPlayer();
         * // Shortcut hanya untuk Human Player agar tidak mengganggu state machine bot
         * if (p == null || (p instanceof bananarep.model.player.BotPlayer)) return;
         * 
         * switch (event.getCode()) {
         * case K -> {
         * System.out.println("[DEBUG] Shortcut: Adding Knight Card to " + p.getName());
         * p.addExperimentCardBoughtThisTurn(new KnightCard());
         * refreshUI();
         * }
         * case R -> {
         * boolean currentFree = facade.isDebugFreeBuild();
         * facade.setDebugFreeBuild(!currentFree);
         * System.out.println("[DEBUG] Shortcut: Free build (ALL) is now " +
         * (!currentFree ? "ENABLED" : "DISABLED"));
         * refreshUI();
         * bottomBar.enableBuildAndTradeButtons();
         * }
         * case V -> {
         * if (debugVictoryTriggered) return;
         * System.out.println("[DEBUG] Shortcut: Adding Secret VP Card to " +
         * p.getName());
         * p.addExperimentCardBoughtThisTurn(new
         * bananarep.model.card.VictoryPointCard());
         * p.addSecretVP(1); // Increment counter so ScoreManager sees it
         * refreshUI();
         * 
         * // Trigger manual win check for debugging
         * if (facade.getTotalVP(p) >= 10) {
         * System.out.println("[DEBUG] VP reached 10! Declaring victory manually...");
         * debugVictoryTriggered = true;
         * facade.declareVictory(p);
         * }
         * }
         * default -> {}
         * }
         * });
         */

        // Wire action buttons
        bottomBar.rollDiceButton.setOnAction(e -> {
            Player p = facade.getCurrentPlayer();
            // Cek ke dalam komponen kartu apakah animasi sedang berjalan
            if (p == null || rightPanel.getStateCard().isRolling())
                return;

            bottomBar.rollDiceButton.setDisable(true);
            rightPanel.getStateCard().setInstruction("Mengocok dadu untuk " + p.getName() + "...");

            // Panggil fungsi animasi dari komponen kartu
            rightPanel.getStateCard().playRollAnimation(
                    // 1. Aksi utama di Backend
                    () -> {
                        facade.rollDice(p, 0, 0);
                        if (!facade.isSetupPhase()) {
                            rightPanel.getStateCard().setDiceVisual("🎲 " + facade.getLastDiceTotal());
                        }
                    },
                    // 2. Jaring Pengaman UI setelah animasi selesai (Hanya untuk normal play)
                    () -> {
                        if (facade.isSetupPhase())
                            return;

                        int total = facade.getLastDiceTotal();
                        if (total != 7) {
                            bottomBar.setPhase("BUILD / TRADE");
                            bottomBar.setStatus("Rolled " + total + "!");
                            bottomBar.enableBuildAndTradeButtons();
                            refreshUI();
                            rightPanel.getStateCard().setInstruction("🔨 Bangun, berdagang, atau akhiri giliran.");
                        }
                    });
        });
        rightPanel.getStateCard().getManualDiceBtn().setOnAction(e -> handleSetManualDice());
        rightPanel.getStateCard().getManualDiceBtn().disableProperty().bind(bottomBar.rollDiceButton.disableProperty());
        bottomBar.tradeButton.setOnAction(e -> handleTrade());
        bottomBar.buildRoadButton.setOnAction(e -> handleBuildRoad());
        bottomBar.buildWatchtowerButton.setOnAction(e -> handleBuildWatchtower());
        bottomBar.upgradeLabButton.setOnAction(e -> handleUpgradeLab());
        bottomBar.buyCardButton.setOnAction(e -> handleBuyCard());
        bottomBar.endTurnButton.setOnAction(e -> handleEndTurn());
        bottomBar.settingsButton.setOnAction(e -> handleSettings());

        // Wire overlay click untuk papan
        renderer.getOverlay().setOnMouseClicked(event -> {
            if (board == null || inputHandler.getClickMode() == GameInputHandler.ClickMode.NONE)
                return;
            double mx = event.getX(), my = event.getY();
            switch (inputHandler.getClickMode()) {
                case PLACE_SETTLEMENT, UPGRADE_LAB -> inputHandler.handleIntersectionClick(mx, my);
                case PLACE_ROAD -> inputHandler.handlePathClick(mx, my);
                case MOVE_ROBBER -> inputHandler.handleTileClick(mx, my);
                default -> {
                }
            }
        });

        // Wire overlay hover untuk indikator (Didaftarkan sejajar, BUKAN di dalam
        // click)
        renderer.getOverlay().setOnMouseMoved(e -> inputHandler.handleMouseMoved(e.getX(), e.getY()));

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
                bananarep.context.BoardContext boardContext = new bananarep.context.BoardContext(
                        boardToUse.getAllTiles(), boardToUse.getAllHarbors(), -1);
                bananarep.context.CardContext cardContext = new bananarep.context.CardContext(new ArrayList<>());
                bananarep.model.card.Deck deck = new bananarep.model.card.Deck();
                deck.initStandard();

                TurnManager turnManager = new TurnManager(turnContext, diceService, timerService);
                ProductionManager prodManager = new ProductionManager(boardToUse, economyContext, playerContext, boardContext);
                ScoreManager scoreManager = new ScoreManager(facade, boardToUse);
                BuildManager buildManager = new BuildManager(facade, boardToUse, scoreManager);
                RobberManager robberManager = new RobberManager(boardToUse, boardContext, playerContext,
                        economyContext);
                TradeManager tradeManager = new TradeManager(facade, boardToUse);
                CardManager cardManager = new CardManager(cardContext, playerContext, turnContext, deck, facade);

                // Sambungkan ke Facade utama
                facade.init(turnManager, prodManager, buildManager, cardManager, robberManager, tradeManager,
                        scoreManager, diceService, boardToUse);
                facade.setTimerService(timerService);
                facade.setDeck(deck);
                facade.setContexts(turnContext, boardContext, playerContext, economyContext, cardContext);

                // Inisialisasi otomatisasi bot
                bananarep.infra.BotManager.init(facade);

                // ── MEMULAI ALUR GILIRAN PERMAINAN ──
                // Pilihan untuk Testing/Demo:
                // Jika ingin langsung menguji lemparan dadu & pertambahan resource (melewati
                // fase setup):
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

                // Inisialisasi otomatisasi bot
                bananarep.infra.BotManager.init(facade);

                // Picu event awal agar komponen HUD bawah memperbarui nama pemain aktif pertama
                // kali
                bus.publish(
                        new GameEvent(EventType.TURN_STARTED, facade.getTurnManager().getCurrentPlayer().getName()));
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
     * Dipanggil dari LobbyController (TODO Orang 3) atau dari buildUI() via
     * Platform.runLater.
     */
    public void setBoard(List<Player> players, Board board) {
        this.players = players;
        this.board = board;
        renderer.setBoard(board);
        inputHandler.setBoard(board);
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
        if (tokens != null)
            bus.unsubscribeAll(tokens);
    }

    // ================================================================
    // Event Bus
    // ================================================================

    private void subscribeToEvents() {
        tokens.add(bus.subscribe(EventType.TURN_STARTED, e -> Platform.runLater(() -> onTurnStarted(e))));
        tokens.add(bus.subscribe(EventType.TURN_ENDED, e -> Platform.runLater(() -> onTurnEnded(e))));
        tokens.add(bus.subscribe(EventType.DICE_ROLLED, e -> Platform.runLater(() -> onDiceRolled(e))));
        tokens.add(bus.subscribe(EventType.DICE_SEVEN_ROLLED, e -> Platform.runLater(() -> onDiceSeven(e))));
        tokens.add(bus.subscribe(EventType.TIMER_TICK, e -> Platform.runLater(() -> onTimerTick(e))));
        tokens.add(bus.subscribe(EventType.TIMER_EXPIRED, e -> Platform.runLater(() -> onTimerExpired(e))));
        tokens.add(bus.subscribe(EventType.RESOURCE_PRODUCED, e -> Platform.runLater(() -> onResourceProduced())));
        tokens.add(bus.subscribe(EventType.PRODUCTION_SUMMARY, e -> Platform.runLater(() -> onProductionSummary(e))));
        tokens.add(bus.subscribe(EventType.SETTLEMENT_BUILT, e -> Platform.runLater(() -> onBuildingPlaced(e))));
        tokens.add(bus.subscribe(EventType.CITY_BUILT, e -> Platform.runLater(() -> onBuildingPlaced(e))));
        tokens.add(bus.subscribe(EventType.ROAD_BUILT, e -> Platform.runLater(() -> onRoadBuilt())));
        tokens.add(bus.subscribe(EventType.ROBBER_MOVED, e -> Platform.runLater(() -> onRobberMoved())));
        tokens.add(bus.subscribe(EventType.TRADE_ACCEPTED, e -> Platform.runLater(() -> onTradeAccepted(e))));
        tokens.add(bus.subscribe(EventType.VICTORY_DECLARED, e -> Platform.runLater(() -> onVictory(e))));
        tokens.add(bus.subscribe(EventType.RESOURCE_DISCARDED, e -> Platform.runLater(() -> onResourceDiscarded(e))));
        tokens.add(bus.subscribe(EventType.KNIGHT_ACTIVATED, e -> Platform.runLater(() -> onKnightActivated(e))));
        tokens.add(bus.subscribe(EventType.ROAD_BUILDING_PLAYED,
                e -> Platform.runLater(() -> onRoadBuildingActivated(e))));
        tokens.add(bus.subscribe(EventType.LARGEST_ARMY_CLAIMED, e -> Platform.runLater(() -> {
            String playerName = (String) e.getPayload();
            Player winner = facade.getPlayerByName(playerName);
            if (winner != null) {
                new CardAcquiredNotification(
                        renderer.getContainer(),
                        "Largest Army",
                        "Awarded to the first player to play 3 Knight Cards. Stolen if another player plays more.",
                        "/assets/cards/LargestArmyHeader.png").show();
                rightPanel.addLog(playerName + " now holds the Largest Army! +2 VP",
                        Color.web(BananaTheme.GOLD_DARK_HEX));
            }
        })));
        tokens.add(bus.subscribe(EventType.LONGEST_ROAD_CLAIMED, e -> Platform.runLater(() -> {
            String playerName = (String) e.getPayload();
            Player winner = facade.getPlayerByName(playerName);
            if (winner != null) {
                new CardAcquiredNotification(
                        renderer.getContainer(),
                        "Longest Road",
                        "Move the Purple Nimon to any terrain. Steal 1 random resource from a player adjacent to its new location.",
                        "/assets/cards/LongestRoadHeader.png").show();
                rightPanel.addLog(playerName + " now holds the Longest Road! +2 VP",
                        Color.web(BananaTheme.GOLD_DARK_HEX));
            }
        })));
        tokens.add(bus.subscribe(EventType.MARITIME_TRADE_DONE, e -> Platform.runLater(() -> onMaritimeTrade(e))));
        tokens.add(bus.subscribe(EventType.GAME_SAVED, e -> Platform.runLater(() -> onGameSaved(e))));
        tokens.add(bus.subscribe(EventType.GAME_LOADED, e -> Platform.runLater(() -> onGameLoaded(e))));
        tokens.add(bus.subscribe(EventType.DEV_CARD_BOUGHT, e -> Platform.runLater(() -> rightPanel
                .addLog(e.getSource() + " bought an Experiment Card.", Color.web(BananaTheme.GOLD_DARK_HEX)))));
        tokens.add(bus.subscribe(EventType.DEV_CARD_PLAYED, e -> Platform.runLater(() -> rightPanel
                .addLog(e.getSource() + " played " + e.getPayload() + ".", Color.web(BananaTheme.GOLD_DARK_HEX)))));
        tokens.add(
                bus.subscribe(EventType.MONOPOLY_PLAYED,
                        e -> Platform.runLater(() -> rightPanel.addLog(
                                e.getSource() + " played Monopoly and took all " + e.getPayload() + ".",
                                Color.web("#E53935")))));
        tokens.add(bus.subscribe(EventType.RESOURCE_STOLEN, e -> Platform
                .runLater(() -> rightPanel.addLog(e.getSource() + " stole a resource card.", Color.web("#E53935")))));
        tokens.add(bus.subscribe(EventType.PLUGIN_LOADED, e -> Platform
                .runLater(() -> rightPanel.addLog("Plugin loaded: " + e.getPayload() + ".", Color.web("#4AAA4A")))));
    }

    private void refreshUI() {
        Player current = facade.getCurrentPlayer();
        bottomBar.updateResourceHUD(current);

        // Update button states based on affordability
        if (current != null) {
            bottomBar.updateBuildButtons(
                    facade.canBuildRoad(current),
                    facade.canBuildSettlement(current),
                    facade.canBuildCity(current),
                    facade.canBuyDevelopmentCard(current));
        }

        rightPanel.updatePlayerCards(players, current, renderer.getMinionImages(), renderer);
        rightPanel.updateBank(facade.getEconomyContext(), facade.getDeckSize());
    }

    private void onTurnStarted(GameEvent e) {
        if (inputHandler.getClickMode() == GameInputHandler.ClickMode.MOVE_ROBBER)
            return;

        // Abaikan event dari SYSTEM — bukan pergantian giliran pemain
        if ("SYSTEM".equals(e.getSource()))
            return;

        Player current = facade.getCurrentPlayer();
        String incomingName = e.getSource();
        String payloadStr = (e.getPayload() instanceof String) ? (String) e.getPayload() : "";

        boolean isSetup = facade.isSetupPhase();
        boolean isNextPlayerBot = (current instanceof bananarep.model.player.BotPlayer);

        boolean isPlayerChange = lastActivePlayerName != null && !incomingName.equals(lastActivePlayerName);

        // Cek transisi spesifik: Jika setup baru saja selesai, jangan tampilkan dialog
        // untuk pemain pertama.
        if (!isSetup && !normalPlayStarted) {
            normalPlayStarted = true;
        }

        boolean shouldShowDialog = isPlayerChange && !isNextPlayerBot;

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
                inputHandler.setClickMode(GameInputHandler.ClickMode.NONE);
                rightPanel.setGameInstruction("🔨 Build, trade, or end your turn.");

                renderer.render();
                bottomBar.updateResourceHUD(capturedCurrent);
                rightPanel.updatePlayerCards(players, capturedCurrent, renderer.getMinionImages(), renderer);
                rightPanel.updateBank(facade.getEconomyContext(), facade.getDeckSize());
                return; // Hentikan eksekusi di sini agar tidak tertimpa kondisi di bawahnya
            }

            String instruction = !payloadStr.isEmpty()
                    ? payloadStr
                    : "Turn " + e.getSource() + ". Please roll the dice!";

            rightPanel.setGameInstruction(instruction);
            rightPanel.setDiceAnimation("");

            if (instruction.contains("Pos Pantau") || instruction.contains("Watchtower")
                    || instruction.contains("setup pertama")) {
                bottomBar.setPhase("SETUP: WATCHTOWER");
                if (!isBot)
                    bottomBar.disableAllActionButtons();
                inputHandler.setClickMode(
                        isBot ? GameInputHandler.ClickMode.NONE : GameInputHandler.ClickMode.PLACE_SETTLEMENT);

            } else if (instruction.contains("Pipa Transportasi") || instruction.contains("Transport Pipe")) {
                bottomBar.setPhase("SETUP: ROAD");
                if (!isBot)
                    bottomBar.disableAllActionButtons();
                inputHandler
                        .setClickMode(isBot ? GameInputHandler.ClickMode.NONE : GameInputHandler.ClickMode.PLACE_ROAD);

            } else if (instruction.contains("Lempar dadu") || instruction.contains("roll")
                    || instruction.contains("determine order")) {
                bottomBar.setPhase("ROLL");
                if (!isBot) {
                    bottomBar.updateButtonStates(false);
                    bottomBar.rollDiceButton.setDisable(false);
                }
                inputHandler.setClickMode(GameInputHandler.ClickMode.NONE);

            } else {
                bottomBar.setPhase("ROLL");
                if (!isBot) {
                    bottomBar.updateButtonStates(false);
                    bottomBar.rollDiceButton.setDisable(false);
                }
                inputHandler.setClickMode(GameInputHandler.ClickMode.NONE);
                rightPanel.setGameInstruction("🎲 Turn " + e.getSource() + " — roll the dice!");
            }

            renderer.render();
            bottomBar.updateResourceHUD(capturedCurrent);
            rightPanel.updatePlayerCards(players, capturedCurrent,
                    renderer.getMinionImages(), renderer);
            rightPanel.updateBank(facade.getEconomyContext(), facade.getDeckSize());
            rightPanel.addLog(e.getSource() + "'s turn started", Color.web(BananaTheme.BROWN_HEX));
        };

        if (shouldShowDialog) {
            bottomBar.disableAllActionButtons();
            bottomBar.rollDiceButton.setDisable(true);
            inputHandler.setClickMode(GameInputHandler.ClickMode.NONE);
            rightPanel.setGameInstruction("⏳ Hand device to " + incomingName + "...");

            new TurnTransitionController(
                    renderer.getContainer(),
                    current,
                    applyUI).show();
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
        if (facade.isSetupPhase())
            return;

        // ── AMAN DARI ERROR: Ambil total langsung dari facade ──
        int total = facade.getLastDiceTotal();

        bottomBar.setPhase("BUILD / TRADE");
        bottomBar.setStatus("Rolled " + total + "!");
        bottomBar.enableBuildAndTradeButtons();

        refreshUI();
        rightPanel.setDiceAnimation("🎲 " + total);
        rightPanel.addLog(e.getSource() + " rolled a " + total, Color.web(BananaTheme.BROWN_HEX));
        rightPanel.setGameInstruction("🔨 Build, trade, or end your turn.");
    }

    private void onDiceSeven(GameEvent e) {
        rightPanel.setGameInstruction("Dadu 7! Buang kartu jika perlu, lalu pindahkan Nimon Ungu.");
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
                remaining < 15 ? Color.web("#E53935") : Color.web(BananaTheme.GOLD_HEX));
    }

    private void onTimerExpired(GameEvent e) {
        bottomBar.updateTimerLabel("00:00", Color.web("#E53935"));
        bottomBar.setStatus("Time's up!");
        rightPanel.addLog("Time expired — turn ended automatically", Color.web("#E53935"));
    }

    private void onResourceProduced() {
        refreshUI();
    }

    private void onProductionSummary(GameEvent e) {
        GameEvent.ProductionSummaryPayload payload = e.getPayloadAs(GameEvent.ProductionSummaryPayload.class);
        if (payload == null || payload.distribution == null)
            return;

        for (Map.Entry<String, Map<String, Integer>> entry : payload.distribution.entrySet()) {
            String name = entry.getKey();
            Player p = facade.getPlayerByName(name);
            Color pCol = (p != null) ? renderer.playerColor(p) : Color.BLACK;
            rightPanel.addRichLog(name, pCol, entry.getValue());
        }
    }

    private void onTradeAccepted(GameEvent e) {
        refreshUI();
        String target = e.getPayload() instanceof String ? (String) e.getPayload() : null;
        if (target != null) {
            rightPanel.addLog(e.getSource() + " successfully completed a trade with " + target + ".",
                    Color.web("#4AAA4A"));
        } else {
            rightPanel.addLog(e.getSource() + " successfully completed a trade.", Color.web("#4AAA4A"));
        }
    }

    private void onMaritimeTrade(GameEvent e) {
        refreshUI();
        rightPanel.addLog(e.getSource() + " traded with the Bank.", Color.web("#4AAA4A"));
    }

    private void onGameSaved(GameEvent e) {
        String path = (String) e.getPayload();
        String fileName = path != null ? new java.io.File(path).getName() : "savegame.json";
        rightPanel.addLog("Game saved to: " + fileName + ".", Color.web("#2196F3"));
    }

    private void onGameLoaded(GameEvent e) {
        String path = (String) e.getPayload();
        String fileName = path != null ? new java.io.File(path).getName() : "savegame.json";
        rightPanel.addLog("Game loaded from: " + fileName + ".", Color.web("#2196F3"));
    }

    private void onBuildingPlaced(GameEvent e) {
        renderer.render();
        refreshUI();
        bottomBar.setStatus("Building placed!");
        inputHandler.setClickMode(GameInputHandler.ClickMode.NONE);
        rightPanel.addLog(e.getSource() + " placed a building", Color.web(BananaTheme.GOLD_DARK_HEX));
    }

    private void onRoadBuilt() {
        renderer.render();
        refreshUI();
        if (facade.getTurnContext().getFreeRoadsRemaining() > 0) {
            bottomBar.setStatus(
                    "Road built! " + facade.getTurnContext().getFreeRoadsRemaining() + " free road(s) remaining.");
            inputHandler.setClickMode(GameInputHandler.ClickMode.PLACE_ROAD);
        } else {
            bottomBar.setStatus("Road built!");
            inputHandler.setClickMode(GameInputHandler.ClickMode.NONE);
        }
    }

    private void onRobberMoved() {
        int newRobberHexId = facade.getBoardContext().getRobberHexId();
        renderer.setRobberTileId(newRobberHexId);
        renderer.setHoveredTileId(-1); // clear hover
        renderer.render();
        refreshUI();
        inputHandler.setClickMode(GameInputHandler.ClickMode.NONE);

        Player activePlayer = facade.getCurrentPlayer();

        // JANGAN memunculkan dialog mencuri jika pemain aktif saat ini adalah bot!
        if (activePlayer instanceof bananarep.model.player.BotPlayer) {
            bottomBar.setStatus("Purple Nimon moved by bot!");
            return;
        }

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
                        rightPanel.addLog(activePlayer.getName() + " stole from " + victim.getName(),
                                Color.web("#E53935"));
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

    private boolean victoryProcessed = false;

    private void onVictory(GameEvent e) {
        if (victoryProcessed)
            return;
        victoryProcessed = true;

        String winnerName = (String) e.getPayload();
        Player winner = facade.getPlayerByName(winnerName);

        bottomBar.updateButtonStates(false);
        bottomBar.setStatus("🎉 " + winnerName + " WINS!");
        bottomBar.setPhase("GAME OVER");
        rightPanel.addLog("🎉 " + winnerName + " WINS!", Color.web(BananaTheme.GOLD_HEX));

        // Alur Banana Republic:
        // 1. Tampilkan dialog kemenangan jika pemenangnya Manusia (untuk reveal Secret
        // VP).
        // 2. Jika Bot, langsung ke EndingScreen.

        if (winner != null && !(winner instanceof bananarep.model.player.BotPlayer)) {
            // Hitung public VP (bangunan + kartu spesial)
            int publicVP = winner.getBuildingVP();
            if (winner.hasLongestRoad())
                publicVP += 2;
            if (winner.hasLargestArmy())
                publicVP += 2;

            new bananarep.gui.dialog.VictoryDialogController(
                    renderer.getContainer(),
                    winner,
                    publicVP,
                    () -> navigateToEnding()).show();
        } else {
            // Bot atau data tidak lengkap, tunda sedikit lalu pindah layar
            javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(
                    javafx.util.Duration.seconds(3));
            pause.setOnFinished(event -> navigateToEnding());
            pause.play();
        }
    }

    private void navigateToEnding() {
        EndingScreen endingScreen = new EndingScreen(players);
        bananarep.gui.SceneManager.getInstance().setScreen(bananarep.gui.SceneManager.Screen.ENDING, endingScreen);
        bananarep.gui.SceneManager.getInstance().navigate(bananarep.gui.SceneManager.Screen.ENDING);
    }

    // ================================================================
    // Action handlers
    // ================================================================

    private void handleTrade() {
        Player activePlayer = facade.getCurrentPlayer();
        if (activePlayer == null)
            return;
        new bananarep.gui.dialog.TradeDialogController(
                renderer.getContainer(),
                facade,
                activePlayer,
                () -> bottomBar.updateResourceHUD(activePlayer)).show();
    }

    private void handleBuildRoad() {
        inputHandler.setClickMode(GameInputHandler.ClickMode.PLACE_ROAD);
        bottomBar.setStatus("Click a path to build a road.");
    }

    private void handleBuildWatchtower() {
        inputHandler.setClickMode(GameInputHandler.ClickMode.PLACE_SETTLEMENT);
        bottomBar.setStatus("Click an intersection to place a Watchtower.");
    }

    private void handleUpgradeLab() {
        inputHandler.setClickMode(GameInputHandler.ClickMode.UPGRADE_LAB);
        bottomBar.setStatus("Click your Watchtower to upgrade to Lab.");
    }

    private void handleBuyCard() {
        Player p = facade.getCurrentPlayer();
        if (p == null)
            return;
        new CardDialogController(
                renderer.getContainer(),
                facade.getCardManager(),
                p,
                () -> {
                    int sizeBefore = p.getExperimentCardsInHand().size();
                    facade.buyDevelopmentCard(p);
                    bottomBar.updateResourceHUD(p);
                    refreshUI();
                    List<ExperimentCard> hand = p.getExperimentCardsInHand();
                    if (hand.size() > sizeBefore) {
                        ExperimentCard drawn = hand.get(hand.size() - 1);
                        new CardAcquiredNotification(
                                renderer.getContainer(),
                                drawn.getCardName(),
                                drawn.getDescription(),
                                getCardImagePath(drawn)).show();

                    }
                },
                card -> handleCardPlay(p, card),
                () -> {
                }).show();
    }

    private void handleCardPlay(Player player, ExperimentCard card) {
        if (card instanceof MonopolyCard) {
            List<ResourceType> choices = java.util.Arrays.asList(ResourceType.values());
            ChoiceDialog<ResourceType> picker = new ChoiceDialog<>(ResourceType.WOOD, choices);
            picker.setTitle("Monopoly Card");
            picker.setHeaderText("Pilih resource yang ingin diambil dari semua pemain lain:");
            picker.setContentText("Resource:");
            picker.showAndWait().ifPresent(chosen -> {
                ((MonopolyCard) card).setChosenResource(chosen);
                facade.playCard(player, card);
                bottomBar.updateResourceHUD(player);
                refreshUI();
            });
        } else {
            facade.playCard(player, card);
        }
    }

    private void onKnightActivated(GameEvent e) {
        Player current = facade.getCurrentPlayer();
        if (current instanceof bananarep.model.player.BotPlayer)
            return;

        inputHandler.setClickMode(GameInputHandler.ClickMode.MOVE_ROBBER);
        bottomBar.setStatus("Pilih tile tujuan Nimon Ungu (Knight Card).");
        rightPanel.setGameInstruction("Klik tile untuk memindahkan Nimon Ungu.");
        bottomBar.disableAllActionButtons();
        rightPanel.addLog(e.getSource() + " used a Knight Card!", Color.web(BananaTheme.GOLD_DARK_HEX));
    }

    private void onRoadBuildingActivated(GameEvent e) {
        Player current = facade.getCurrentPlayer();
        if (current instanceof bananarep.model.player.BotPlayer)
            return;

        inputHandler.setClickMode(GameInputHandler.ClickMode.PLACE_ROAD);
        bottomBar.setStatus("Bangun 2 jalan gratis — klik 2 path (Road Building Card).");
        bottomBar.setPhase("ROAD BUILDING");
        rightPanel.setGameInstruction("Klik 2 path untuk membangun jalan gratis.");
        rightPanel.addLog(e.getSource() + " used Road Building Card — 2 free roads!",
                Color.web(BananaTheme.GOLD_DARK_HEX));
    }

    private void handleEndTurn() {
        if (inputHandler.getClickMode() == GameInputHandler.ClickMode.MOVE_ROBBER) {
            rightPanel.setGameInstruction("Anda wajib memindahkan Nimon Ungu terlebih dahulu!");
            return;
        }

        Player p = facade.getCurrentPlayer();
        if (p != null)
            facade.endTurn(p);
    }

    private void handleSettings() {
        // Asumsi: Rekan Anda sudah membuat PluginDialogController atau SettingsDialog
        // Panggil dialog tersebut di sini agar menimpa layar permainan

        if (facade == null)
            return;

        // Membuka jendela dialog Setting / Plugin
        new bananarep.gui.dialog.PluginDialogController(
                renderer.getContainer(), // 1. overlayHost
                facade, // 2. gameFacade
                facade.getDeck(), // 3. deck (diambil dari facade)
                renderer.getContainer().getScene().getWindow(), // 4. ownerWindow (diambil dari window aktif)
                () -> {
                } // 5. onClose (kosongkan saja)
        ).show();
    }

    private void handleSetManualDice() {
        Player p = facade.getCurrentPlayer();
        if (p == null)
            return;

        // Panggil pop-up dialog, status animasi sudah diurus mandiri oleh GameStateCard
        bananarep.gui.dialog.ManualDiceDialog.show(facade, bottomBar, rightPanel, p, () -> {
            // (Kosongkan saja, karena state animasi sudah dienkapsulasi)
        });
    }

    // ================================================================
    // Klik papan — meneruskan ke renderer untuk koordinat
    // ================================================================

    private void onResourceDiscarded(GameEvent e) {
    }

    private void processNextDiscard() {
        if (discardQueue.isEmpty()) {
            Player current = facade.getCurrentPlayer();
            if (current instanceof bananarep.model.player.BotPlayer) {
                inputHandler.setClickMode(GameInputHandler.ClickMode.NONE);
                bottomBar.setStatus("Purple Nimon being moved by bot...");
                bottomBar.setPhase("ROBBER");
                rightPanel.setGameInstruction("Nimon Ungu sedang dipindahkan oleh bot...");
            } else {
                inputHandler.setClickMode(GameInputHandler.ClickMode.MOVE_ROBBER);
                bottomBar.setStatus("Move the Purple Nimon to a new tile.");
                bottomBar.disableAllActionButtons();
                bottomBar.setPhase("ROBBER");
                rightPanel.setGameInstruction("Klik tile untuk memindahkan Nimon Ungu.");
            }
            return;
        }

        Map.Entry<Player, Integer> next = discardQueue.poll();
        Player player = next.getKey();

        // JANGAN memunculkan dialog buang kartu jika pemain adalah bot!
        if (player instanceof bananarep.model.player.BotPlayer) {
            // Bot sudah membuang kartu secara otonom di backend, lewati saja dialognya
            processNextDiscard();
            return;
        }

        rightPanel.setGameInstruction(player.getName() + " harus membuang " + next.getValue() + " kartu.");

        new DiscardDialogController(
                renderer.getContainer(),
                facade.getRobberManager(),
                player,
                7,
                discardMap -> {
                    facade.executeDiscard(player, discardMap);
                    refreshUI();
                    processNextDiscard();
                }).show();
    }

    private String getCardImagePath(ExperimentCard card) {
        if (card instanceof bananarep.model.card.KnightCard)
            return "/assets/cards/KnightCardHeader.png";
        if (card instanceof bananarep.model.card.VictoryPointCard)
            return "/assets/cards/SecretVPHeader.png";
        if (card instanceof bananarep.model.card.RoadBuildingCard)
            return "/assets/cards/QuickBuildHeader.png";
        if (card instanceof bananarep.model.card.MonopolyCard)
            return "/assets/cards/MonopolyHeader.png";
        return "/assets/dialog/CardIcon.png";
    }
}