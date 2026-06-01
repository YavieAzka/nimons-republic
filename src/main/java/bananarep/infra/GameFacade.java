package bananarep.infra;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import bananarep.context.BoardContext;
import bananarep.context.CardContext;
import bananarep.context.EconomyContext;
import bananarep.context.PlayerContext;
import bananarep.context.TurnContext;
import bananarep.infra.GameEvent.EventType;
import bananarep.interfaces.Bank;
import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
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
import bananarep.model.board.ResourceType;
import bananarep.model.card.Deck;
import bananarep.plugin.CardPluginLoader;

public final class GameFacade implements GameState {

    private static volatile GameFacade instance;
    private final GameEventBus bus = GameEventBus.getInstance();

    private Player longestRoadHolder = null;
    private Player largestArmyHolder = null;
    private bananarep.model.board.Bank bankWrapper;
    private GameEventBus.SubscriptionToken initialResourceToken;

    private GameFacade() {
        this.saveLoadService = new SaveLoadService();
    }

    public static GameFacade getInstance() {
        if (instance == null) {
            synchronized (GameFacade.class) {
                if (instance == null)
                    instance = new GameFacade();
            }
        }
        return instance;
    }

    // ── Manager fields ─────────────────────────────────────────────────
    private TurnManager turnManager;
    private ProductionManager productionManager;
    private BuildManager buildManager;
    private CardManager cardManager;
    private RobberManager robberManager;
    private TradeManager tradeManager;
    private ScoreManager scoreManager;
    private DiceService diceService;
    private TimerService timerService;
    private Board board;
    private SaveLoadService saveLoadService;

    // ── Context fields ─────────────────────────────────────────────────
    private Deck deck;
    private TurnContext turnContext;
    private BoardContext boardContext;
    private PlayerContext playerContext;
    private EconomyContext economyContext;
    private CardContext cardContext;
    private CardPluginLoader cardPluginLoader;

    @Override
    public Bank getBank() {
        if (bankWrapper == null && economyContext != null) {
            bankWrapper = new bananarep.model.board.Bank(economyContext);
        }
        return bankWrapper;
    }

    @Override
    public void logAction(String message) {
        bus.publish(new GameEvent(EventType.TURN_STARTED, "SYSTEM", message));
    }

    @Override
    public Player getLongestRoadHolder() {
        return longestRoadHolder;
    }

    @Override
    public void setLongestRoadHolder(Player player) {
        this.longestRoadHolder = player;
    }

    @Override
    public Player getLargestArmyHolder() {
        return largestArmyHolder;
    }

    @Override
    public void setLargestArmyHolder(Player player) {
        this.largestArmyHolder = player;
    }

    @Override
    public void recalculateLargestArmy() {
        if (scoreManager != null) {
            scoreManager.recalculateLargestArmy();
        }
    }

    @Override
    public void drawDevelopmentCard(Player player) {
        if (cardManager != null) {
            cardManager.drawCard(player);
        }
    }

    /**
     * Inisialisasi lengkap dengan semua manager.
     * Dipanggil dari LobbyController setelah semua komponen dikonstruksi.
     */
    public void init(TurnManager turnManager,
            ProductionManager productionManager,
            BuildManager buildManager,
            CardManager cardManager,
            RobberManager robberManager,
            TradeManager tradeManager,
            ScoreManager scoreManager,
            DiceService diceService,
            TimerService timerService,
            Board board,
            Deck deck,
            TurnContext turnContext,
            BoardContext boardContext,
            PlayerContext playerContext,
            EconomyContext economyContext,
            CardContext cardContext) {
        this.turnManager = turnManager;
        this.productionManager = productionManager;
        this.buildManager = buildManager;
        this.cardManager = cardManager;
        this.robberManager = robberManager;
        this.tradeManager = tradeManager;
        this.scoreManager = scoreManager;
        this.diceService = diceService;
        this.timerService = timerService;
        this.board = board;
        this.deck = deck;
        this.turnContext = turnContext;
        this.boardContext = boardContext;
        this.playerContext = playerContext;
        this.economyContext = economyContext;
        this.cardContext = cardContext;

        if (deck != null) {
            this.cardPluginLoader = new CardPluginLoader(deck);
        }

        wireCallbacks();
    }

    /**
     * Inisialisasi lengkap tanpa context (legacy — context diambil dari manager).
     */
    public void init(TurnManager turnManager,
            ProductionManager productionManager,
            BuildManager buildManager,
            CardManager cardManager,
            RobberManager robberManager,
            TradeManager tradeManager,
            ScoreManager scoreManager,
            DiceService diceService,
            Board board) {
        this.turnManager = turnManager;
        this.productionManager = productionManager;
        this.buildManager = buildManager;
        this.cardManager = cardManager;
        this.robberManager = robberManager;
        this.tradeManager = tradeManager;
        this.scoreManager = scoreManager;
        this.diceService = diceService;
        this.board = board;

        wireCallbacks();
    }

    /**
     * Inisialisasi minimal — dipakai saat testing atau saat Manager lain belum
     * tersedia.
     * Cocok dipanggil dari GameScreen saat hanya TurnManager dan ProductionManager
     * yang sudah diinisialisasi.
     */
    public void init(TurnManager turnManager,
            ProductionManager productionManager,
            DiceService diceService,
            Board board) {
        this.turnManager = turnManager;
        this.productionManager = productionManager;
        this.diceService = diceService;
        this.board = board;

        wireCallbacks();
    }

    /**
     * Wire semua callback antar-manager setelah init.
     */
    private void wireCallbacks() {
        if (turnManager == null)
            return;

        if (productionManager != null) {
            turnManager.setOnProduction(() -> productionManager.produce(turnManager.getLastDiceTotal()));
        }

        if (robberManager != null) {
            turnManager.setOnRobberActivated(() -> handleRobberActivation(turnManager.getCurrentPlayer()));
        }

        if (scoreManager != null && productionManager != null) {
            turnManager.setOnCheckVictory(() -> {
                PlayerContext pCtx = productionManager.getPlayerContext();
                if (pCtx == null)
                    return;
                for (Player p : pCtx.getAllPlayers()) {
                    if (scoreManager.hasWon(p)) {
                        declareVictory(p);
                        return;
                    }
                }
            });
        }

        // Unsubscribe dulu sebelum re-subscribe agar tidak dobel
        if (initialResourceToken != null) {
            bus.unsubscribe(initialResourceToken);
        }
        initialResourceToken = bus.subscribe(EventType.RESOURCE_PRODUCED, e -> {
            if (e.getPayload() instanceof String payload && payload.startsWith("initial:")) {
                String interId = payload.split(":")[1];
                try {
                    Player p = turnManager.getCurrentPlayer();
                    if (productionManager != null) {
                        productionManager.giveInitialResources(p, Integer.parseInt(interId));
                    }
                } catch (Exception ex) {
                    System.err.println("Gagal memberikan resource awal: " + ex.getMessage());
                }
            }
        });
    }

    public void setBuildManager(BuildManager buildManager) {
        this.buildManager = buildManager;
    }

    public void setCardManager(CardManager cardManager) {
        this.cardManager = cardManager;
    }

    public void setRobberManager(RobberManager robberManager) {
        this.robberManager = robberManager;
        // Re-wire callback setelah robberManager tersedia
        if (turnManager != null) {
            turnManager.setOnRobberActivated(() -> handleRobberActivation(turnManager.getCurrentPlayer()));
        }
    }

    public void setTradeManager(TradeManager tradeManager) {
        this.tradeManager = tradeManager;
    }

    public void setScoreManager(ScoreManager scoreManager) {
        this.scoreManager = scoreManager;
        // Re-wire callback kemenangan
        if (turnManager != null && productionManager != null) {
            turnManager.setOnCheckVictory(() -> {
                PlayerContext pCtx = productionManager.getPlayerContext();
                if (pCtx == null)
                    return;
                for (Player p : pCtx.getAllPlayers()) {
                    if (scoreManager.hasWon(p)) {
                        declareVictory(p);
                        return;
                    }
                }
            });
        }
    }

    public void setTimerService(TimerService timerService) {
        this.timerService = timerService;
    }

    public void setDeck(Deck deck) {
        this.deck = deck;
        if (deck != null) {
            this.cardPluginLoader = new CardPluginLoader(deck);
        }
    }

    public void setContexts(TurnContext turnContext,
            BoardContext boardContext,
            PlayerContext playerContext,
            EconomyContext economyContext,
            CardContext cardContext) {
        this.turnContext = turnContext;
        this.boardContext = boardContext;
        this.playerContext = playerContext;
        this.economyContext = economyContext;
        this.cardContext = cardContext;
    }

    public void setProductionManager(ProductionManager productionManager) {
        this.productionManager = productionManager;
    }

    public void setTurnManager(TurnManager turnManager) {
        this.turnManager = turnManager;
    }

    public void setDiceService(DiceService diceService) {
        this.diceService = diceService;
    }

    public void setBoard(Board board) {
        this.board = board;
    }

    public void setSaveLoadService(SaveLoadService saveLoadService) {
        this.saveLoadService = saveLoadService;
    }

    public ProductionManager getProductionManager() {
        return productionManager;
    }

    public BuildManager getBuildManager() {
        return buildManager;
    }

    public CardManager getCardManager() {
        return cardManager;
    }

    public RobberManager getRobberManager() {
        return robberManager;
    }

    public TradeManager getTradeManager() {
        return tradeManager;
    }

    public SaveLoadService getSaveLoadService() {
        return saveLoadService;
    }

    // ══════════════════════════════════════════════════════════════════
    // Game Lifecycle
    // ══════════════════════════════════════════════════════════════════

    /**
     * Mulai game — masuk ke SetupPhase.
     * Dipanggil setelah semua pemain siap (dari LobbyController).
     */
    public void startGame() {
        if (turnManager != null) {
            turnManager.startGame();
        }
    }

    /**
     * Langsung masuk ke mode normal play (melewati setup).
     * Berguna untuk testing/demo.
     */
    public void startNormalPlay() {
        if (turnManager != null) {
            turnManager.startNormalPlay();
        }
    }

    /**
     * Reset facade untuk game baru.
     * Dipanggil sebelum memulai game baru dari MainMenu.
     */
    public void reset() {
        if (timerService != null) {
            timerService.shutdown();
        }
        turnManager = null;
        productionManager = null;
        buildManager = null;
        cardManager = null;
        robberManager = null;
        tradeManager = null;
        scoreManager = null;
        diceService = null;
        timerService = null;
        board = null;
        deck = null;
        cardPluginLoader = null;
        turnContext = null;
        boardContext = null;
        playerContext = null;
        economyContext = null;
        cardContext = null;
        bus.clearAll();
    }

    // ══════════════════════════════════════════════════════════════════
    // Resource Gathering — Dadu & Produksi
    // ══════════════════════════════════════════════════════════════════

    /**
     * Lempar dadu untuk pemain aktif.
     * Jika die1 dan die2 valid (1-6), gunakan mode manual; jika 0, gunakan RNG.
     */
    public void rollDice(Player player, int die1, int die2) {
        if (turnManager == null)
            return;
        if (die1 >= 1 && die1 <= 6 && die2 >= 1 && die2 <= 6) {
            diceService.setManualRoll(die1, die2);
        }
        turnManager.rollDice();
    }

    // ══════════════════════════════════════════════════════════════════
    // Robber — Dadu 7
    // ══════════════════════════════════════════════════════════════════

    private void handleRobberActivation(Player activePlayer) {
        if (robberManager == null)
            return;

        // Discard pemain yang >7 kartu
        Map<Player, Integer> discardReqs = robberManager.getDiscardRequirements();
        for (Map.Entry<Player, Integer> entry : discardReqs.entrySet()) {
            bus.publish(new GameEvent(EventType.RESOURCE_DISCARDED,
                    entry.getKey().getName(), entry.getValue()));
        }
        // UI perlu tampilkan DiscardDialog lalu panggil executeDiscard()
        // lalu tampilkan MoveRobberDialog dan panggil moveRobber()

    }

    /**
     * Pindahkan robber ke tile target (int ID).
     */
    public void moveRobber(Player player, int targetHexId) {
        if (robberManager == null || board == null)
            return;
        HexTile target = board.getTileById(targetHexId);
        if (target == null)
            return;
        robberManager.moveRobber(target);
        // Setelah pindah, UI tampilkan StealDialog jika ada kandidat
        List<Player> candidates = robberManager.getStealCandidates(target, player);
        if (!candidates.isEmpty()) {
            bus.publish(new GameEvent(EventType.ROBBER_MOVED,
                    player.getName(), candidates));
        } else {
            bus.publish(new GameEvent(EventType.ROBBER_MOVED,
                    player.getName(), String.valueOf(targetHexId)));
        }
    }

    /**
     * Pindahkan robber ke tile target (String ID — dipanggil dari UI).
     */
    public void moveRobber(Player player, String targetHexId) {
        try {
            moveRobber(player, Integer.parseInt(targetHexId));
        } catch (NumberFormatException e) {
            System.err.println("[GameFacade] Invalid hex ID: " + targetHexId);
        }
    }

    /**
     * Curi resource acak dari victim setelah robber dipindahkan.
     */
    public void stealResource(Player thief, Player victim) {
        if (robberManager == null)
            return;
        robberManager.stealRandom(thief, victim);
    }

    /**
     * Eksekusi discard resource saat dadu 7 (pemain >7 kartu).
     */
    public void executeDiscard(Player player, Map<ResourceType, Integer> toDiscard) {
        if (robberManager == null)
            return;
        robberManager.executeDiscard(player, toDiscard);
    }

    /**
     * Ambil daftar pemain yang harus discard beserta jumlahnya.
     */
    public Map<Player, Integer> getDiscardRequirements() {
        if (robberManager == null)
            return Collections.emptyMap();
        return robberManager.getDiscardRequirements();
    }

    /**
     * Ambil kandidat pemain yang bisa dicuri di tile tertentu.
     */
    public List<Player> getStealCandidates(int hexId, Player thief) {
        if (robberManager == null || board == null)
            return Collections.emptyList();
        HexTile target = board.getTileById(hexId);
        if (target == null)
            return Collections.emptyList();
        return robberManager.getStealCandidates(target, thief);
    }

    // ══════════════════════════════════════════════════════════════════
    // Build — Bangunan & Road
    // ══════════════════════════════════════════════════════════════════

    /**
     * Bangun road di path (int ID).
     */
    public void buildRoad(Player player, int pathId, boolean freeRoad) {
        if (turnManager == null || board == null)
            return;
        Path path = board.getPathById(pathId);
        if (path == null)
            return;

        try {
            if (turnManager.isSetupPhase()) {
                String pendingId = turnManager.getPendingSetupIntersectionId();
                Intersection pending = pendingId != null
                        ? board.getIntersectionById(Integer.parseInt(pendingId))
                        : null;

                if (buildManager != null) {
                    buildManager.buildRoadSetup(player, path, pending);
                } else {
                    if (path.isEmpty()) {
                        path.setRoad(new bananarep.model.player.Road(player, path.getId()));
                    }
                }
                turnManager.handleSetupBuildRoad(String.valueOf(pathId));
                // Event di-publish oleh SetupPhase, jangan publish lagi di sini.
            } else {
                if (buildManager != null) {
                    bananarep.command.BuildRoadCommand cmd = new bananarep.command.BuildRoadCommand(
                        buildManager, this, player, path, freeRoad
                    );
                    cmd.executeCmd();
                }
                // Consume token hanya setelah build sukses
                if (freeRoad && turnContext != null)
                    turnContext.consumeFreeRoad();
                bus.publish(new GameEvent(EventType.ROAD_BUILT, player.getName(), pathId));
            }
        } catch (Exception e) {
            logAction("Error: " + e.getMessage());
            System.err.println("[Pembangunan Pipa Gagal] " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void buildRoad(Player player, String pathId) {
        try {
            boolean free = turnContext != null && turnContext.getFreeRoadsRemaining() > 0;
            buildRoad(player, Integer.parseInt(pathId), free);
        } catch (NumberFormatException e) {
            System.err.println("[GameFacade] Invalid path ID: " + pathId);
        }
    }

    /**
     * Bangun settlement/watchtower di intersection (int ID).
     */
    public void buildSettlement(Player player, int intersectionId) {
        if (turnManager == null || board == null)
            return;
        Intersection inter = board.getIntersectionById(intersectionId);
        if (inter == null)
            return;
        boolean isSetup = turnManager.isSetupPhase();

        try {
            if (buildManager != null) {
                bananarep.command.BuildWatchtowerCommand cmd = new bananarep.command.BuildWatchtowerCommand(
                    buildManager, this, player, inter, isSetup
                );
                cmd.executeCmd();
            } else if (isSetup) {
                if (inter.getBuilding() == null) {
                    inter.setBuilding(new bananarep.model.player.Watchtower(player, inter.getId()));
                }
            }

            if (isSetup) {
                turnManager.handleSetupBuildSettlement(String.valueOf(intersectionId));
                // Event di-publish oleh SetupPhase, jangan publish lagi di sini.
            } else {
                // PINDAHKAN bus.publish KE SINI (Hanya untuk game normal)
                bus.publish(new GameEvent(EventType.SETTLEMENT_BUILT, player.getName(), intersectionId));
            }
        } catch (Exception e) {
            logAction("Error: " + e.getMessage());
            System.err.println("[Watchtower Build Failed] " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Bangun settlement/watchtower di intersection (String ID — dipanggil dari UI).
     */
    public void buildSettlement(Player player, String intersectionId) {
        try {
            buildSettlement(player, Integer.parseInt(intersectionId));
        } catch (NumberFormatException e) {
            System.err.println("[GameFacade] Invalid intersection ID: " + intersectionId);
        }
    }

    /**
     * Upgrade watchtower ke laboratorium di intersection (int ID).
     */
    public void buildCity(Player player, int intersectionId) {
        if (buildManager == null || board == null)
            return;
        Intersection inter = board.getIntersectionById(intersectionId);
        if (inter == null)
            return;
        
        bananarep.command.UpgradeToLabCommand cmd = new bananarep.command.UpgradeToLabCommand(
            buildManager, this, player, inter
        );
        cmd.executeCmd();
        
        bus.publish(new GameEvent(EventType.CITY_BUILT, player.getName(), intersectionId));
    }

    /**
     * Upgrade watchtower ke laboratorium (String ID — dipanggil dari UI).
     */
    public void buildCity(Player player, String intersectionId) {
        try {
            buildCity(player, Integer.parseInt(intersectionId));
        } catch (NumberFormatException e) {
            System.err.println("[GameFacade] Invalid intersection ID: " + intersectionId);
        }
    }

    /**
     * Beli kartu temuan Dr. Neroifa dari deck.
     */
    public void buyDevelopmentCard(Player player) {
        if (buildManager == null)
            return;
        bananarep.command.BuyCardCommand cmd = new bananarep.command.BuyCardCommand(player, buildManager);
        cmd.executeCmd();
        bus.publish(new GameEvent(EventType.DEV_CARD_BOUGHT, player.getName(), null));
    }

    // ══════════════════════════════════════════════════════════════════
    // Play Cards — Kartu Temuan
    // ══════════════════════════════════════════════════════════════════

    /**
     * Mainkan Knight Card — pindahkan robber ke target hex.
     */
    public void playKnightCard(Player player, int targetHexId) {
        if (robberManager == null || board == null)
            return;
        HexTile target = board.getTileById(targetHexId);
        if (target == null)
            return;
        robberManager.handleKnightCard(player, target);
        if (scoreManager != null) {
            scoreManager.recalculateLargestArmy();
        }
        bus.publish(new GameEvent(EventType.KNIGHT_PLAYED, player.getName(),
                new GameEvent.KnightPlayedPayload(
                        player.getName(), String.valueOf(targetHexId), null)));
    }

    /**
     * Mainkan Road Building Card — bangun 2 road gratis.
     */
    public void playRoadBuilding(Player player, int pathId1, int pathId2) {
        buildRoad(player, pathId1, true);
        buildRoad(player, pathId2, true);
        bus.publish(new GameEvent(EventType.ROAD_BUILDING_PLAYED, player.getName(), null));
    }

    /**
     * Mainkan Monopoly Card — ambil semua resource jenis tertentu dari semua pemain
     * lain.
     */
    public void playMonopoly(Player player, ResourceType resourceType) {
        PlayerContext pCtx = getPlayerContext();
        if (pCtx == null)
            return;
        for (Player other : pCtx.getAllPlayers()) {
            if (other.equals(player))
                continue;
            int amount = other.getResourceCount(resourceType);
            if (amount > 0) {
                other.removeResource(resourceType, amount);
                player.addResource(resourceType, amount);
            }
        }
        bus.publish(new GameEvent(EventType.MONOPOLY_PLAYED, player.getName(), resourceType.name()));
    }

    /**
     * Mainkan kartu temuan generik via CardManager.
     * Untuk kartu seperti KnightCard, RoadBuildingCard, dsb., CardManager
     * akan memanggil applyEffect() yang isinya memanggil kembali ke facade.
     */
    public void playCard(Player player, ExperimentCard card) {
        if (cardManager == null)
            return;
        if (!cardManager.canPlayCard(player, card)) {
            System.err.println("[GameFacade] Kartu tidak bisa dimainkan: " + card.getCardName());
            return;
        }
        cardManager.playCard(player, card);
        bus.publish(new GameEvent(EventType.DEV_CARD_PLAYED, player.getName(), card.getCardName()));
    }

    /**
     * Beli kartu temuan via CardManager (draw dari deck).
     */
    public ExperimentCard drawCard(Player player) {
        if (cardManager == null)
            return null;
        return cardManager.drawCard(player);
    }

    /**
     * Cek apakah kartu bisa dimainkan.
     */
    public boolean canPlayCard(Player player, ExperimentCard card) {
        if (cardManager == null)
            return false;
        return cardManager.canPlayCard(player, card);
    }

    // ══════════════════════════════════════════════════════════════════
    // Trade — Perdagangan
    // ══════════════════════════════════════════════════════════════════

    /**
     * Cari pemain yang bisa jadi target trade.
     */
    public List<Player> getEligibleTradeTargets(Player player,
            Map<ResourceType, Integer> requestMap) {
        if (tradeManager == null)
            return Collections.emptyList();
        PlayerContext pCtx = getPlayerContext();
        if (pCtx == null)
            return Collections.emptyList();
        return tradeManager.getEligibleTradeTargets(player, pCtx.getAllPlayers(), requestMap);
    }

    /**
     * Eksekusi player-to-player trade setelah kedua pihak setuju.
     */
    @Override
    public boolean acceptPlayerTrade(Player offeringPlayer,
            Player requestedPlayer,
            Map<ResourceType, Integer> offerMap,
            Map<ResourceType, Integer> requestMap) {
        if (tradeManager == null)
            return false;
        try {
            tradeManager.acceptPlayerTrade(offeringPlayer, requestedPlayer, offerMap, requestMap);
            bus.publish(new GameEvent(EventType.TRADE_ACCEPTED, offeringPlayer.getName(), requestedPlayer.getName()));
            return true;
        } catch (Exception e) {
            System.err.println("[GameFacade] Trade failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Eksekusi bank/maritime trade.
     */
    @Override
    public boolean maritimeTrade(Player player,
            ResourceType giveType,
            int giveAmount,
            ResourceType receiveType,
            int receiveAmount) {
        if (tradeManager == null)
            return false;
        try {
            int ratio = tradeManager.getBestPortRatio(player, giveType);
            tradeManager.doMaritimeTrade(player, giveType, giveAmount, receiveType, receiveAmount, ratio);
            bus.publish(new GameEvent(EventType.MARITIME_TRADE_DONE, player.getName(),
                    giveType + ":" + giveAmount + "->" + receiveType));
            return true;
        } catch (Exception e) {
            System.err.println("[GameFacade] Maritime trade failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Cek apakah pemain bisa melakukan maritime trade.
     */
    public boolean canDoMaritimeTrade(Player player,
            ResourceType offerResource,
            ResourceType receiveResource) {
        if (tradeManager == null)
            return false;
        return tradeManager.canDoMaritimeTrade(player, offerResource, receiveResource);
    }

    /**
     * Validasi aturan bisnis untuk penawaran trade.
     */
    public void validateTradeOffer(Map<ResourceType, Integer> offerMap,
            Map<ResourceType, Integer> requestMap) {
        if (tradeManager == null)
            return;
        tradeManager.validateTradeOffer(offerMap, requestMap);
    }

    // ══════════════════════════════════════════════════════════════════
    // End Turn
    // ══════════════════════════════════════════════════════════════════

    /**
     * Akhiri giliran pemain aktif.
     */
    public void endTurn(Player player) {
        if (turnManager == null)
            return;

        // Validasi: Pastikan pemain yang meminta akhiri giliran adalah pemain aktif
        // saat ini
        Player current = getCurrentPlayer();
        if (current == null || !current.equals(player)) {
            System.out.println("[GameFacade] Peringatan: " + player.getName() +
                    " mencoba mengakhiri giliran, tapi pemain aktif adalah " +
                    (current != null ? current.getName() : "null"));
            return;
        }

        if (cardManager != null) {
            cardManager.onTurnEnd();
        }
        turnManager.endTurn();
        bus.publish(new GameEvent(EventType.TURN_ENDED, player.getName(), null));
    }

    // ══════════════════════════════════════════════════════════════════
    // Victory
    // ══════════════════════════════════════════════════════════════════

    /**
     * Deklarasikan pemenang — dipanggil saat VP >= 10.
     */
    public void declareVictory(Player player) {
        if (timerService != null) {
            timerService.stop();
        }
        bus.publish(new GameEvent(EventType.VICTORY_DECLARED, player.getName(), player.getName()));
    }

    // ══════════════════════════════════════════════════════════════════
    // Save / Load
    // ══════════════════════════════════════════════════════════════════

    /**
     * Simpan state game ke file JSON.
     */
    public void saveGame(String filePath) {
        if (saveLoadService != null) {
            saveLoadService.save(filePath, turnContext, boardContext,
                    playerContext, economyContext, cardContext, board, deck);
        }
        bus.publish(new GameEvent(EventType.GAME_SAVED, "SYSTEM", filePath));
        System.out.println("[GameFacade] Game saved to: " + filePath);
    }

    /**
     * Load state game dari file JSON.
     */
    public void loadGame(String filePath) {
        if (saveLoadService != null) {
            saveLoadService.load(filePath);
        }
        bus.publish(new GameEvent(EventType.GAME_LOADED, "SYSTEM", filePath));
        System.out.println("[GameFacade] Game loaded from: " + filePath);
    }

    // ══════════════════════════════════════════════════════════════════
    // Plugin — Load kartu dari .jar
    // ══════════════════════════════════════════════════════════════════

    /**
     * Load ExperimentCard plugin dari file .jar.
     * Bisa dipanggil saat game berjalan (dari PluginDialogController).
     *
     * @param jarPath   path ke file .jar
     * @param className fully-qualified class name (e.g., "com.plugin.MyCard")
     */
    public void loadCardPlugin(String jarPath, String className) {
        if (cardPluginLoader == null) {
            System.err.println("[GameFacade] CardPluginLoader belum diinisialisasi (deck null?)");
            return;
        }
        try {
            ExperimentCard card = (ExperimentCard) cardPluginLoader.load(jarPath, className);
            bus.publish(new GameEvent(EventType.PLUGIN_LOADED, "SYSTEM",
                    card.getCardName() + " dari " + jarPath));
        } catch (Exception e) {
            System.err.println("[GameFacade] Gagal load plugin: " + e.getMessage());
            throw new RuntimeException("Plugin load failed: " + e.getMessage(), e);
        }
    }

    /**
     * Load kartu plugin (legacy — hanya jarPath, className akan diminta dari UI).
     */
    public void loadCardPlugin(String jarPath) {
        bus.publish(new GameEvent(EventType.PLUGIN_LOADED, "SYSTEM", jarPath));
        System.out.println("[GameFacade] Plugin loaded from: " + jarPath);
    }

    // ══════════════════════════════════════════════════════════════════
    // Query helper untuk UI — State & Player
    // ══════════════════════════════════════════════════════════════════

    /** Pemain yang sedang aktif (giliran saat ini). */
    public Player getCurrentPlayer() {
        return turnManager != null ? turnManager.getCurrentPlayer() : null;
    }

    /** Apakah game sedang di SetupPhase? */
    @Override
    public boolean isSetupPhase() {
        return turnManager != null && turnManager.isSetupPhase();
    }

    /**
     * ID intersection yang baru ditempatkan saat setup (untuk validasi road
     * placement).
     */
    public String getPendingSetupIntersectionId() {
        return turnManager != null ? turnManager.getPendingSetupIntersectionId() : null;
    }

    /** Apakah pemain sudah roll dadu di giliran ini? */
    public boolean hasRolledThisTurn() {
        return turnManager != null && turnManager.hasRolledThisTurn();
    }

    /** Total dadu terakhir. */
    public int getLastDiceTotal() {
        return turnManager != null ? turnManager.getLastDiceTotal() : 0;
    }

    /** Hasil dadu 1 terakhir. */
    public int getLastDie1() {
        return diceService != null ? diceService.getLastDie1() : 0;
    }

    /** Hasil dadu 2 terakhir. */
    public int getLastDie2() {
        return diceService != null ? diceService.getLastDie2() : 0;
    }

    public boolean canBuildRoad(Player player) {
        return buildManager != null && buildManager.canBuildRoad(player);
    }

    public boolean canBuildSettlement(Player player) {
        return buildManager != null && buildManager.canBuildSettlement(player);
    }

    public boolean canBuildCity(Player player) {
        return buildManager != null && buildManager.canBuildCity(player);
    }

    public boolean canBuyDevelopmentCard(Player player) {
        return buildManager != null && buildManager.canBuyDevelopmentCard(player);
    }

    /** Total VP pemain (termasuk kartu spesial & rahasia). */
    public int getTotalVP(Player player) {
        return scoreManager != null ? scoreManager.getTotalVP(player) : 0;
    }

    /** Cek apakah pemain sudah menang. */
    public boolean hasWon(Player player) {
        return scoreManager != null && scoreManager.hasWon(player);
    }

    /** Rangkuman VP semua pemain. */
    public Map<String, Integer> getAllVPSummary() {
        if (scoreManager == null)
            return Collections.emptyMap();
        return scoreManager.getAllVPSummary();
    }

    /** Rasio port terbaik yang dimiliki pemain untuk resource tertentu. */
    public int getBestPortRatio(Player player, ResourceType resourceType) {
        return tradeManager != null ? tradeManager.getBestPortRatio(player, resourceType) : 4;
    }

    /** Sisa waktu timer (detik). */
    public int getTimerSecondsLeft() {
        return timerService != null ? timerService.getSecondsLeft() : 0;
    }

    /** Apakah timer sedang berjalan? */
    public boolean isTimerRunning() {
        return timerService != null && timerService.isRunning();
    }

    /** Jumlah kartu Knight yang sudah dimainkan pemain. */
    public int getKnightCount(Player player) {
        return cardManager != null ? cardManager.getKnightCount(player) : 0;
    }

    /** Apakah pemain sudah memainkan kartu di giliran ini? */
    public boolean isCardPlayedThisTurn() {
        return cardManager != null && cardManager.isCardPlayedThisTurn();
    }

    /** Sisa kartu di deck. */
    public int getDeckSize() {
        return deck != null ? deck.size() : 0;
    }

    /** Apakah deck kosong? */
    public boolean isDeckEmpty() {
        return deck == null || deck.isEmpty();
    }

    /** Akses Board (read-only) — dipakai renderer. */
    public Board getBoard() {
        return board;
    }

    /** Semua pemain. */
    public List<Player> getAllPlayers() {
        PlayerContext pCtx = getPlayerContext();
        return pCtx != null ? pCtx.getAllPlayers() : Collections.emptyList();
    }

    /** Cari pemain berdasarkan nama. */
    public Player getPlayerByName(String name) {
        PlayerContext pCtx = getPlayerContext();
        return pCtx != null ? pCtx.getPlayerByName(name) : null;
    }

    /** Jumlah pemain. */
    public int getPlayerCount() {
        PlayerContext pCtx = getPlayerContext();
        return pCtx != null ? pCtx.getPlayerCount() : 0;
    }

    /** Stok bank untuk resource tertentu. */
    public int getBankStock(ResourceType type) {
        return economyContext != null ? economyContext.getBankAmount(type) : 0;
    }

    /** Snapshot seluruh stok bank. */
    public Map<ResourceType, Integer> getBankSnapshot() {
        return economyContext != null ? economyContext.getBankSnapshot() : Collections.emptyMap();
    }

    @Override
    public TurnContext getTurnContext() {
        return turnContext;
    }

    @Override
    public boolean isDebugFreeBuild() {
        return turnContext != null && turnContext.isDebugFreeBuild();
    }

    @Override
    public void setDebugFreeBuild(boolean debug) {
        if (turnContext != null)
            turnContext.setDebugFreeBuild(debug);
    }

    public BoardContext getBoardContext() {
        return boardContext;
    }

    public EconomyContext getEconomyContext() {
        return economyContext;
    }

    public CardContext getCardContext() {
        return cardContext;
    }

    public Deck getDeck() {
        return deck;
    }

    public DiceService getDiceService() {
        return diceService;
    }

    public TimerService getTimerService() {
        return timerService;
    }

    public TurnManager getTurnManager() {
        return turnManager;
    }

    public ScoreManager getScoreManager() {
        return scoreManager;
    }

    public GameEventBus getEventBus() {
        return bus;
    }

    /**
     * PlayerContext — dicari dari field langsung, atau dari ProductionManager.
     */
    public PlayerContext getPlayerContext() {
        if (playerContext != null)
            return playerContext;
        if (productionManager != null)
            return productionManager.getPlayerContext();
        return null;
    }
}