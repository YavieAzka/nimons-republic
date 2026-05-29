package bananarep.infra;

import bananarep.infra.GameEvent.EventType;
import bananarep.interfaces.Player;
import bananarep.manager.ProductionManager;
import bananarep.manager.TurnManager;

public final class GameFacade {

    private static volatile GameFacade instance;
    private GameFacade() {}
    private TurnManager turnManager;
    private ProductionManager productionManager;
    private DiceService diceService;
    private bananarep.model.board.Board board;

    public static GameFacade getInstance() {
        if (instance == null) {
            synchronized (GameFacade.class) {
                if (instance == null) instance = new GameFacade();
            }
        }
        return instance;
    }

    // Manager fields — diisi via init() setelah masing-masing Manager selesai dibuat
    // private TurnManager     turnManager;
    // private ProductionManager productionManager;
    // private BuildManager    buildManager;
    // private CardManager     cardManager;
    // private RobberManager   robberManager;
    // private TradeManager    tradeManager;
    // private ScoreManager    scoreManager;
    // private TimerService    timerService;
    // private SaveLoadService saveLoadService;

    private final GameEventBus bus = GameEventBus.getInstance();

    public void init(TurnManager turnManager, ProductionManager productionManager, 
                     bananarep.infra.DiceService diceService, bananarep.model.board.Board board) {
        this.turnManager = turnManager;
        this.productionManager = productionManager;
        this.diceService = diceService;
        this.board = board;

        this.turnManager.setOnProduction(() -> {
            int diceTotal = this.turnManager.getLastDiceTotal();
            this.productionManager.produce(diceTotal);
        });

        // Tangkap event pemberian resource awal dari putaran kedua Setup
        bus.subscribe(EventType.RESOURCE_PRODUCED, e -> {
            if (e.getPayload() instanceof String payload && payload.startsWith("initial:")) {
                String interId = payload.split(":")[1];
                try {
                    Player p = turnManager.getCurrentPlayer();
                    this.productionManager.giveInitialResources(p, Integer.parseInt(interId));
                } catch (Exception ex) {
                    System.err.println("Gagal memberikan resource awal: " + ex.getMessage());
                }
            }
        });
    }

    

    public void rollDice(Player player, int die1, int die2) {
        if (turnManager == null) return;

        // Jika ada nilai dadu manual dari UI pengujian, set ke DiceService terlebih dahulu
        if (die1 >= 1 && die1 <= 6 && die2 >= 1 && die2 <= 6) {
            diceService.setManualRoll(die1, die2);
        }

        // Panggil logika lempar dadu utama Anda
        turnManager.rollDice();
    }

    public void activateRobber(Player player) {
        // TODO: cek pemain >7 kartu → DiscardDialog
        // TODO: minta pemain pilih hex tujuan Nimon Ungu
    }

    public void moveRobber(Player player, String hexId) {
        // TODO: validasi hex berbeda dari posisi saat ini (boardManager)
        // TODO: boardManager.moveRobber(hexId)
        bus.publish(new GameEvent(EventType.ROBBER_MOVED, player.getName(), hexId));
    }

    public void stealResource(Player thief, Player victim) {
        // TODO: validasi victim punya bangunan di sekitar hex Nimon Ungu baru
        // TODO: robberManager.stealRandom(thief, victim)
    }

    public void discardResources(Player player, java.util.Map<String, Integer> discardMap) {
        // TODO: validasi jumlah discard = floor(total/2)
        // TODO: robberManager.discard(player, discardMap)
        int total = discardMap.values().stream().mapToInt(Integer::intValue).sum();
        bus.publish(new GameEvent(EventType.RESOURCE_DISCARDED, player.getName(),
                new GameEvent.ResourceDiscardedPayload(player.getName(), total)));
    }


    public void buildRoad(Player player, String pathId) {
        if (turnManager != null && turnManager.isSetupPhase()) {
            bananarep.model.board.Path path = board.getAllPaths().stream()
                .filter(p -> String.valueOf(p.getId()).equals(pathId))
                .findFirst().orElse(null);

            if (path != null && path.isEmpty()) {
                
                // ── VALIDASI KONEKTIVITAS POS PANTAU ──
                String pendingNodeId = turnManager.getPendingSetupIntersectionId();
                if (pendingNodeId != null) {
                    // Cek apakah jalur ini bersentuhan dengan Pos Pantau yang baru diletakkan
                    boolean isConnected = board.getIntersectionsOfPath(path).stream()
                            .anyMatch(i -> String.valueOf(i.getId()).equals(pendingNodeId));
                            
                    if (!isConnected) {
                        System.out.println("[Validasi] Pipa harus terhubung ke Pos Pantau yang baru dibangun!");
                        return; // Tolak aksi klik ini
                    }
                }
                // ──────────────────────────────────────
                
                path.setRoad(new bananarep.model.player.Road(player, path.getId()));
                turnManager.handleSetupBuildRoad(pathId);
            }
        } else {
             // TODO: Nanti ini akan dilempar ke BuildManager milik Orang 3
        }
    }

    public void buildSettlement(Player player, String intersectionId) {
        if (turnManager != null && turnManager.isSetupPhase()) {
            // Cari persimpangan yang diklik
            bananarep.model.board.Intersection inter = board.getAllIntersections().stream()
                .filter(i -> String.valueOf(i.getId()).equals(intersectionId))
                .findFirst().orElse(null);

            // Jika valid dan masih kosong, bangun Pos Pantau!
            if (inter != null && inter.getBuilding() == null) {
                inter.setBuilding(new bananarep.model.player.Watchtower(player, inter.getId()));
                turnManager.handleSetupBuildSettlement(intersectionId);
            }
        } else {
            // TODO: Nanti ini akan dilempar ke BuildManager milik Orang 3
        }
    }


    public void buildCity(Player player, String intersectionId) {
        // TODO: validasi resource (3 ORE + 2 WHEAT)
        // TODO: buildManager.upgradeToCity(player, intersectionId)
        // TODO: scoreManager.addVP(player, 1)
        bus.publish(new GameEvent(EventType.CITY_BUILT, player.getName(), intersectionId));
    }

    public void buyDevelopmentCard(Player player) {
        // TODO: validasi resource (1 ORE + 1 BANANA + 1 WHEAT)
        // TODO: cardManager.drawCard(player)
        bus.publish(new GameEvent(EventType.DEV_CARD_BOUGHT, player.getName(), null));
    }


    public void playKnightCard(Player player, String targetHex) {
        // TODO: cardManager.playKnight(player)
        // TODO: moveRobber(player, targetHex)
        // TODO: scoreManager.checkLargestArmy(player)
        bus.publish(new GameEvent(EventType.KNIGHT_PLAYED, player.getName(),
                new GameEvent.KnightPlayedPayload(player.getName(), targetHex, null)));
    }

    public void playRoadBuilding(Player player, String pathId1, String pathId2) {
        // TODO: buildManager.placeRoad gratis x2
        // TODO: cardManager.discardCard(player, ROAD_BUILDING)
        bus.publish(new GameEvent(EventType.ROAD_BUILDING_PLAYED, player.getName(), null));
    }

    public void playMonopoly(Player player, String resourceType) {
        // TODO: robberManager.monopoly(player, resourceType)
        // TODO: cardManager.discardCard(player, MONOPOLY)
        bus.publish(new GameEvent(EventType.MONOPOLY_PLAYED, player.getName(), resourceType));
    }


    public void proposeTrade(Player player, Object offer) {
        // TODO: validasi player punya resource yang ditawarkan
        // TODO: tradeManager.propose(offer)
        bus.publish(new GameEvent(EventType.TRADE_PROPOSED, player.getName(), offer));
    }

    public void respondToTrade(Player responder, String response, Object counterOffer) {
        // TODO: tradeManager.respond(responder, response, counterOffer)
        switch (response.toUpperCase()) {
            case "ACCEPT" -> bus.publish(new GameEvent(EventType.TRADE_ACCEPTED, responder.getName(), null));
            case "REJECT" -> bus.publish(new GameEvent(EventType.TRADE_REJECTED, responder.getName(), null));
            case "COUNTER" -> bus.publish(new GameEvent(EventType.TRADE_COUNTER, responder.getName(), counterOffer));
            default -> throw new IllegalArgumentException("Response tidak valid: " + response);
        }
    }

    public void maritimeTrade(Player player, String giveType, int giveAmount, String receiveType) {
        // TODO: validasi rasio (4:1 default, 3:1 umum, 2:1 khusus)
        // TODO: tradeManager.maritimeTrade(player, giveType, giveAmount, receiveType)
        bus.publish(new GameEvent(EventType.MARITIME_TRADE_DONE, player.getName(),
                giveType + ":" + giveAmount + "->" + receiveType));
    }


    public void endTurn(Player player) {
        if (turnManager != null) {
            turnManager.endTurn();
        }
    }


    public void declareVictory(Player player) {
        // TODO: scoreManager.revealAll()
        // TODO: timerService.stopAll()
        bus.publish(new GameEvent(EventType.VICTORY_DECLARED, player.getName(), player.getName()));
    }


    public void saveGame(String filePath) {
        // TODO: saveLoadService.save(filePath)
        bus.publish(new GameEvent(EventType.GAME_SAVED, "SYSTEM", filePath));
    }

    public void loadGame(String filePath) {
        // TODO: saveLoadService.load(filePath)
        bus.publish(new GameEvent(EventType.GAME_LOADED, "SYSTEM", filePath));
    }


    public void loadCardPlugin(String jarPath) {
        // TODO: pluginManager.loadCardJar(jarPath)
        bus.publish(new GameEvent(EventType.PLUGIN_LOADED, "SYSTEM", jarPath));
    }


    private int randomDie() {
        return (int)(Math.random() * 6) + 1;
    }

    public bananarep.interfaces.Player getCurrentPlayer() {
        return turnManager != null ? turnManager.getCurrentPlayer() : null;
    }

    public boolean isSetupPhase() {
        return turnManager != null && turnManager.isSetupPhase();
    }

    public String getPendingSetupIntersectionId() {
        return turnManager != null ? turnManager.getPendingSetupIntersectionId() : null;
    }
}