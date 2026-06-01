package bananarep;

import bananarep.context.*;
import bananarep.infra.GameFacade;
import bananarep.infra.SaveLoadService;
import bananarep.interfaces.Player;
import bananarep.model.board.*;
import bananarep.model.card.Deck;
import bananarep.model.player.*;
import org.junit.jupiter.api.*;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SaveLoadService")
class SaveLoadServiceTest {

    private static final String TEST_SAVE_PATH = "test_savegame_unit.json";

    @AfterEach
    void cleanup() {
        File file = new File(TEST_SAVE_PATH);
        if (file.exists()) {
            file.delete();
        }
        GameFacade.getInstance().reset();
    }

    @Test
    @DisplayName("Save dan Load Game State Konsisten")
    void saveDanLoadKonsisten() {
        GameFacade facade = GameFacade.getInstance();
        Board board = new StandardMapGenerator().generateBoard();

        List<Player> players = new ArrayList<>();
        Player alice = new HumanPlayer("Alice", PlayerColor.RED);
        Player bob = new BotPlayer("Bob", PlayerColor.BLUE, new DefaultBotStrategy());
        players.add(alice);
        players.add(bob);

        // Berikan beberapa resources
        alice.addResource(ResourceType.WOOD, 4);
        alice.addResource(ResourceType.BRICK, 2);
        bob.addResource(ResourceType.ORE, 5);

        // Tambah beberapa bangunan
        Intersection inter1 = board.getAllIntersections().get(0);
        inter1.setBuilding(new Watchtower(alice, inter1.getId()));
        alice.incrementSettlementCount();

        Intersection inter2 = board.getAllIntersections().get(1);
        Watchtower wt = new Watchtower(bob, inter2.getId());
        wt.markUpgraded();
        inter2.setBuilding(new Laboratory(bob, wt));
        bob.incrementCityCount();

        Path path1 = board.getAllPaths().get(0);
        path1.setRoad(new Road(alice, path1.getId()));
        alice.incrementRoadCount();

        // Inisialisasi Contexts
        TurnContext turnContext = new TurnContext(players);
        turnContext.setCurrentPlayerIndex(1); // Giliran Bob (bot)
        turnContext.setSetupPhase(false);
        turnContext.setFreeRoadsRemaining(1);

        BoardContext boardContext = new BoardContext(board.getAllTiles(), board.getAllHarbors(), 2); // Robber di tile ID 2

        PlayerContext playerContext = new PlayerContext(players);
        EconomyContext economyContext = new EconomyContext();
        CardContext cardContext = new CardContext(List.of("Knight", "Secret VP"));
        Deck deck = new Deck();
        deck.initStandard();

        // Panggil init
        bananarep.infra.TimerService timerService = new bananarep.infra.TimerService();
        bananarep.manager.TurnManager turnManager = new bananarep.manager.TurnManager(turnContext, new bananarep.infra.DiceService(), timerService);
        bananarep.manager.ProductionManager prodManager = new bananarep.manager.ProductionManager(board, economyContext, playerContext);
        bananarep.manager.ScoreManager scoreManager = new bananarep.manager.ScoreManager(facade, board);
        bananarep.manager.BuildManager buildManager = new bananarep.manager.BuildManager(facade, board, scoreManager);
        bananarep.manager.RobberManager robberManager = new bananarep.manager.RobberManager(board, boardContext, playerContext, economyContext);
        bananarep.manager.TradeManager tradeManager = new bananarep.manager.TradeManager(facade, board);
        bananarep.manager.CardManager cardManager = new bananarep.manager.CardManager(cardContext, playerContext, turnContext, deck, facade);

        facade.init(turnManager, prodManager, buildManager, cardManager, robberManager, tradeManager, scoreManager, facade.getDiceService(), board);
        facade.setTimerService(timerService);
        facade.setContexts(turnContext, boardContext, playerContext, economyContext, cardContext);
        facade.setDeck(deck);

        // Setup RollPhase and TradePhase state for testing rolled & timer
        bananarep.phase.TradePhase tradePhase = new bananarep.phase.TradePhase(turnContext, facade.getTimerService(), turnManager::endTurn);
        turnContext.setCurrentPhase(tradePhase);
        
        // Start timer and set private field secondsLeft in TimerService to 45 using reflection
        facade.getTimerService().start("Bob", turnManager::endTurn);
        facade.getTimerService().stop();
        try {
            java.lang.reflect.Field secondsLeftField = bananarep.infra.TimerService.class.getDeclaredField("secondsLeft");
            secondsLeftField.setAccessible(true);
            ((java.util.concurrent.atomic.AtomicInteger) secondsLeftField.get(facade.getTimerService())).set(45);
        } catch (Exception e) {}

        // Mock rollPhase rolled state inside turnManager
        bananarep.phase.RollPhase rollPhase = new bananarep.phase.RollPhase(turnContext, facade.getDiceService());
        try {
            java.lang.reflect.Field rolledField = bananarep.phase.RollPhase.class.getDeclaredField("rolled");
            rolledField.setAccessible(true);
            rolledField.set(rollPhase, true);
            
            java.lang.reflect.Field rollPhaseField = bananarep.manager.TurnManager.class.getDeclaredField("rollPhase");
            rollPhaseField.setAccessible(true);
            rollPhaseField.set(turnManager, rollPhase);
        } catch (Exception e) {}

        // Eksekusi Simpan
        SaveLoadService saveLoadService = new SaveLoadService();
        saveLoadService.save(TEST_SAVE_PATH, turnContext, boardContext, playerContext, economyContext, cardContext, board, deck);

        // Pastikan berkas savegame terbentuk
        File saveFile = new File(TEST_SAVE_PATH);
        assertTrue(saveFile.exists(), "Berkas JSON penyimpanan harus terbentuk");

        // Ganti state untuk memastikan load benar-benar menimpa datanya
        alice.removeResource(ResourceType.WOOD, 2);
        turnContext.setCurrentPlayerIndex(0);

        // Eksekusi Muat
        saveLoadService.load(TEST_SAVE_PATH);
        facade.getTimerService().stop();

        // Verifikasi pemulihan data pemain
        Player loadedAlice = facade.getPlayerByName("Alice");
        Player loadedBob = facade.getPlayerByName("Bob");

        assertNotNull(loadedAlice, "Pemain Alice harus berhasil dipulihkan");
        assertNotNull(loadedBob, "Pemain Bob harus berhasil dipulihkan");

        assertEquals(4, loadedAlice.getResourceCount(ResourceType.WOOD), "Jumlah kayu Alice harus kembali 4");
        assertEquals(2, loadedAlice.getResourceCount(ResourceType.BRICK), "Jumlah bata Alice harus kembali 2");
        assertEquals(5, loadedBob.getResourceCount(ResourceType.ORE), "Jumlah ore Bob harus kembali 5");

        // Verifikasi turn state
        assertEquals(1, facade.getTurnContext().getCurrentPlayerIndex(), "Current player index harus kembali ke 1");
        assertFalse(facade.getTurnContext().isSetupPhase(), "Setup phase harus false");
        assertEquals(1, facade.getTurnContext().getFreeRoadsRemaining(), "Free roads harus 1");

        // Verifikasi Board elements
        Intersection loadedInter1 = facade.getBoard().getIntersectionById(inter1.getId());
        assertFalse(loadedInter1.isEmpty(), "Watchtower Alice harus dipulihkan");
        assertEquals("Alice", loadedInter1.getBuilding().getOwner().getName());
        assertTrue(loadedInter1.getBuilding() instanceof Watchtower);

        Intersection loadedInter2 = facade.getBoard().getIntersectionById(inter2.getId());
        assertFalse(loadedInter2.isEmpty(), "Laboratory Bob harus dipulihkan");
        assertEquals("Bob", loadedInter2.getBuilding().getOwner().getName());
        assertTrue(loadedInter2.getBuilding() instanceof Laboratory);

        Path loadedPath1 = facade.getBoard().getPathById(path1.getId());
        assertFalse(loadedPath1.isEmpty(), "Jalan Alice harus dipulihkan");
        assertEquals("Alice", loadedPath1.getRoad().getOwner().getName());

        // Verifikasi robber
        assertEquals(2, facade.getBoardContext().getRobberHexId(), "Posisi robber harus kembali ke 2");

        // Verifikasi custom context (rolled & timer & bot strategy)
        assertTrue(facade.hasRolledThisTurn(), "Status kocok dadu harus bernilai true");
        assertEquals(45, facade.getTimerService().getSecondsLeft(), "Sisa waktu giliran harus bernilai 45");
        assertEquals("Default Bot (Passive)", ((BotPlayer) loadedBob).getStrategyName(), "Nama strategi bot harus 'Default Bot (Passive)'");
    }
}
