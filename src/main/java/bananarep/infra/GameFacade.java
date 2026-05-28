package bananarep.infra;

import bananarep.infra.GameEvent.EventType;
import bananarep.interfaces.Player;

public final class GameFacade {

    private static volatile GameFacade instance;
    private GameFacade() {}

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

    public void init(/* inject Manager setelah dibuat */) {
        // TODO: assign semua manager
    }


    public void rollDice(Player player, int die1, int die2) {
        int d1 = (die1 < 1 || die1 > 6) ? randomDie() : die1;
        int d2 = (die2 < 1 || die2 > 6) ? randomDie() : die2;
        int total = d1 + d2;
        // TODO: validasi giliran (turnManager)
        // TODO: jika bukan 7 → productionManager.produce(total)
        // TODO: jika 7       → activateRobber(player); timerService.start()
        if (total == 7) {
            bus.publish(new GameEvent(EventType.DICE_SEVEN_ROLLED, player.getName(), total));
            activateRobber(player);
        } else {
            bus.publish(new GameEvent(EventType.DICE_ROLLED, player.getName(), total));
        }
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
        // TODO: validasi resource (1 WOOD + 1 BRICK) via productionManager
        // TODO: buildManager.placeRoad(player, pathId)
        // TODO: scoreManager.checkLongestRoad()
        bus.publish(new GameEvent(EventType.ROAD_BUILT, player.getName(), pathId));
    }

    public void buildSettlement(Player player, String intersectionId) {
        // TODO: validasi resource (1 WOOD + 1 BRICK + 1 BANANA + 1 WHEAT)
        // TODO: buildManager.placeSettlement(player, intersectionId)
        // TODO: scoreManager.addVP(player, 1)
        bus.publish(new GameEvent(EventType.SETTLEMENT_BUILT, player.getName(), intersectionId));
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
        // TODO: timerService.stop()
        // TODO: scoreManager.checkWin(player)
        // TODO: turnManager.nextTurn()
        bus.publish(new GameEvent(EventType.TURN_ENDED, player.getName(), null));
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
        // TODO: return turnManager.getCurrentPlayer() setelah TurnManager diinject
        return null;
    }
}