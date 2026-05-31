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
import bananarep.model.board.ResourceType;
import bananarep.model.board.StandardMapGenerator;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.Color;
import bananarep.gui.dialog.CardDialogController;
import bananarep.interfaces.ExperimentCard;
import bananarep.model.card.KnightCard;
import bananarep.model.card.MonopolyCard;
import bananarep.model.card.RoadBuildingCard;
import javafx.scene.control.ChoiceDialog;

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
                        if (facade.isSetupPhase()) return;
                        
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

        // Wire overlay click untuk papan
        renderer.getOverlay().setOnMouseClicked(event -> {
            if (board == null || inputHandler.getClickMode() == GameInputHandler.ClickMode.NONE)
                return;
            double mx = event.getX(), my = event.getY();
            switch (inputHandler.getClickMode()) {
                case PLACE_SETTLEMENT -> inputHandler.handleIntersectionClick(mx, my);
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
                ProductionManager prodManager = new ProductionManager(boardToUse, economyContext, playerContext);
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
                facade.canBuyDevelopmentCard(current)
            );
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
        
        // Cek transisi spesifik: Jika setup baru saja selesai, jangan tampilkan dialog untuk pemain pertama.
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
                if (!isBot)
                    bottomBar.disableAllActionButtons();
                inputHandler.setClickMode(
                        isBot ? GameInputHandler.ClickMode.NONE : GameInputHandler.ClickMode.PLACE_SETTLEMENT);

            } else if (instruction.contains("Pipa Transportasi")) {
                bottomBar.setPhase("SETUP: ROAD");
                if (!isBot)
                    bottomBar.disableAllActionButtons();
                inputHandler
                        .setClickMode(isBot ? GameInputHandler.ClickMode.NONE : GameInputHandler.ClickMode.PLACE_ROAD);

            } else if (instruction.contains("Lempar dadu") || instruction.contains("menentukan urutan")) {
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
                rightPanel.setGameInstruction("🎲 Giliran " + e.getSource() + " — lempar dadu!");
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
            rightPanel.setGameInstruction("⏳ Serahkan perangkat ke " + incomingName + "...");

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

    private void onTradeAccepted(GameEvent e) {
        refreshUI();
        rightPanel.addLog("Trade executed successfully!", Color.web("#4AAA4A"));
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
        bottomBar.setStatus("Road built!");
        inputHandler.setClickMode(GameInputHandler.ClickMode.NONE);
    }

    private void onRobberMoved() {
        int newRobberHexId = facade.getBoardContext().getRobberHexId();
        renderer.setRobberTileId(newRobberHexId);
        renderer.setHoveredTileId(-1); // clear hover
        renderer.render();
        refreshUI();
        inputHandler.setClickMode(GameInputHandler.ClickMode.NONE);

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
        inputHandler.setClickMode(GameInputHandler.ClickMode.PLACE_SETTLEMENT);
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
                () -> { // onBuyCard
                    facade.buyDevelopmentCard(p);
                    bottomBar.updateResourceHUD(p);
                    refreshUI();
                },
                card -> handleCardPlay(p, card), // onPlayCard
                () -> {
                } // onCancel
        ).show();
    }

    private void handleCardPlay(Player player, ExperimentCard card) {
        if (card instanceof KnightCard) {
            // Buka hex-picker — tunggu event KNIGHT_ACTIVATED atau langsung inline
            // GameInputHandler sudah handle klik tile; set flag "awaiting robber placement"
            facade.playCard(player, card); // trigger applyEffect → publish KNIGHT_ACTIVATED
            // listener KNIGHT_ACTIVATED di GameScreen buka overlay pilih tile
        } else if (card instanceof RoadBuildingCard) {
            facade.playCard(player, card); // set freeRoadsRemaining=2, user klik tile seperti biasa
        }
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
            facade.playCard(player, card); // VP card dll
        }
    }

    private void onKnightActivated(GameEvent e) {
        inputHandler.setClickMode(GameInputHandler.ClickMode.MOVE_ROBBER);
        bottomBar.setStatus("Pilih tile tujuan Nimon Ungu (Knight Card).");
        bottomBar.setPhase("KNIGHT");
        rightPanel.setGameInstruction("Klik tile untuk memindahkan Nimon Ungu.");
        // Setelah user klik tile → GameInputHandler memanggil facade.moveRobber()
        // → ROBBER_MOVED dipublish → onRobberMoved() handle steal candidates seperti
        // biasa
    }

    private void onRoadBuildingActivated(GameEvent e) {
        inputHandler.setClickMode(GameInputHandler.ClickMode.PLACE_ROAD);
        bottomBar.setStatus("Bangun 2 jalan gratis — klik 2 path (Road Building Card).");
        bottomBar.setPhase("ROAD BUILDING");
        rightPanel.setGameInstruction("Klik 2 path untuk membangun jalan gratis.");
    }

    private void handleEndTurn() {
        Player p = facade.getCurrentPlayer();
        if (p != null)
            facade.endTurn(p);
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
        System.out.println("[DEBUG] onResourceDiscarded: " + e.getSource() + " harus buang " + e.getPayload());
    }

    private void processNextDiscard() {
        System.out.println("[DEBUG] processNextDiscard dipanggil, queue size: " + discardQueue.size());
        if (discardQueue.isEmpty()) {
            System.out.println("[DEBUG] Queue kosong — set MOVE_ROBBER");
            inputHandler.setClickMode(GameInputHandler.ClickMode.MOVE_ROBBER);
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
                }).show();
    }

}