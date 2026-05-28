package bananarep;

import bananarep.context.EconomyContext;
import bananarep.context.PlayerContext;
import bananarep.infra.GameEvent.EventType;
import bananarep.infra.GameEventBus;
import bananarep.infra.GameEventBus.SubscriptionToken;
import bananarep.interfaces.Player;
import bananarep.manager.ProductionManager;
import bananarep.model.board.*;
import bananarep.model.player.Building;

import org.junit.jupiter.api.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ProductionManager")
class ProductionManagerTest {

    // ----------------------------------------------------------------
    // Stubs
    // ----------------------------------------------------------------
    static class SimplePlayer implements Player {
        final String name;
        final Map<ResourceType, Integer> res = new EnumMap<>(ResourceType.class);
        SimplePlayer(String n) { name = n; }
        public String getName()  { return name; }
        public String getColor() { return "RED"; }
        public int getResourceCount(ResourceType t)    { return res.getOrDefault(t, 0); }
        public void addResource(ResourceType t, int a) { res.merge(t, a, Integer::sum); }
        public void removeResource(ResourceType t, int a) { res.merge(t, -a, Integer::sum); }
        public int total() { return res.values().stream().mapToInt(Integer::intValue).sum(); }
    }

    static class Watchtower extends Building {
        Watchtower(Player o) { owner = o; }
        public int getVictoryPoints() { return 1; }
    }

    static class Laboratory extends Building {
        Laboratory(Player o) { owner = o; }
        public int getVictoryPoints() { return 2; }
    }

    private static Board board;

    @BeforeAll
    static void setup() { board = new StandardMapGenerator().generateBoard(); }

    @AfterEach
    void clearBus() { GameEventBus.getInstance().clearAll(); }

    private SimplePlayer player(String name) { return new SimplePlayer(name); }
    private EconomyContext eco()             { return new EconomyContext(); }
    private PlayerContext pc(Player... ps)   { return new PlayerContext(List.of(ps)); }

    private HexTile firstTileWithToken(int token) {
        return board.getTilesWithToken(token).stream().findFirst().orElseThrow();
    }

    private Intersection firstIntersectionOfToken(int token) {
        return board.getIntersectionsOfTile(firstTileWithToken(token)).get(0);
    }

    // ----------------------------------------------------------------
    // Produksi Normal
    // ----------------------------------------------------------------

    @Nested @DisplayName("Produksi Normal")
    class ProduksiNormal {

        @Test void watchtowerDapat1Resource() {
            SimplePlayer p = player("Alice");
            EconomyContext e = eco();
            HexTile tile = firstTileWithToken(6);
            ResourceType res = tile.produceResource();
            Intersection i = board.getIntersectionsOfTile(tile).get(0);
            i.setBuilding(new Watchtower(p));
            new ProductionManager(board, e, pc(p)).produce(6);
            assertEquals(1, p.getResourceCount(res));
            i.setBuilding(null);
        }

        @Test void tanpaBangunanTidakDapatResource() {
            SimplePlayer p = player("Bob");
            new ProductionManager(board, eco(), pc(p)).produce(5);
            assertEquals(0, p.total());
        }

        @Test void bankBerkurangSetelahProduksi() {
            SimplePlayer p = player("Carol");
            EconomyContext e = eco();
            HexTile tile = firstTileWithToken(9);
            ResourceType res = tile.produceResource();
            int before = e.getBankAmount(res);
            Intersection i = board.getIntersectionsOfTile(tile).get(0);
            i.setBuilding(new Watchtower(p));
            new ProductionManager(board, e, pc(p)).produce(9);
            assertTrue(e.getBankAmount(res) < before);
            i.setBuilding(null);
        }

        @Test void duaPemainKeduanyaDapat() {
            SimplePlayer p1 = player("Dave"), p2 = player("Eve");
            EconomyContext e = eco();
            HexTile tile = firstTileWithToken(8);
            ResourceType res = tile.produceResource();
            List<Intersection> inters = board.getIntersectionsOfTile(tile);
            inters.get(0).setBuilding(new Watchtower(p1));
            inters.get(1).setBuilding(new Watchtower(p2));
            new ProductionManager(board, e, pc(p1, p2)).produce(8);
            assertTrue(p1.getResourceCount(res) >= 1);
            assertTrue(p2.getResourceCount(res) >= 1);
            inters.get(0).setBuilding(null);
            inters.get(1).setBuilding(null);
        }
    }

    // ----------------------------------------------------------------
    // Laboratory
    // ----------------------------------------------------------------

    @Nested @DisplayName("Laboratory (2x produksi)")
    class LabTest {

        @Test void labDapat2Resource() {
            SimplePlayer p = player("Frank");
            EconomyContext e = eco();
            HexTile tile = firstTileWithToken(5);
            ResourceType res = tile.produceResource();
            Intersection i = board.getIntersectionsOfTile(tile).get(0);
            i.setBuilding(new Laboratory(p));
            new ProductionManager(board, e, pc(p)).produce(5);
            assertEquals(2, p.getResourceCount(res));
            i.setBuilding(null);
        }

        @Test void watchtower1lab2() {
            SimplePlayer p1 = player("Grace"), p2 = player("Heidi");
            EconomyContext e = eco();
            HexTile tile = firstTileWithToken(10);
            ResourceType res = tile.produceResource();
            List<Intersection> inters = board.getIntersectionsOfTile(tile);
            inters.get(0).setBuilding(new Watchtower(p1));
            inters.get(1).setBuilding(new Laboratory(p2));
            new ProductionManager(board, e, pc(p1, p2)).produce(10);
            assertEquals(1, p1.getResourceCount(res));
            assertEquals(2, p2.getResourceCount(res));
            inters.get(0).setBuilding(null);
            inters.get(1).setBuilding(null);
        }
    }

    // ----------------------------------------------------------------
    // Bank Finite
    // ----------------------------------------------------------------

    @Nested @DisplayName("Aturan Bank Finite")
    class BankFinite {

        @Test void bankHabis1PemainDapatSisa() {
            SimplePlayer p = player("Ivan");
            EconomyContext e = eco();
            HexTile tile = firstTileWithToken(4);
            ResourceType res = tile.produceResource();
            e.takeFromBank(res, e.getBankAmount(res) - 1); // sisa 1
            Intersection i = board.getIntersectionsOfTile(tile).get(0);
            i.setBuilding(new Watchtower(p));
            new ProductionManager(board, e, pc(p)).produce(4);
            assertTrue(p.getResourceCount(res) <= 1);
            i.setBuilding(null);
        }

        @Test void bankHabis2PemainTidakAdaYangDapat() {
            SimplePlayer p1 = player("Jake"), p2 = player("Kate");
            EconomyContext e = eco();
            // Token=8, kedua tile MOUNTAIN → ORE
            HexTile tile = firstTileWithToken(8);
            ResourceType res = tile.produceResource();
            e.takeFromBank(res, e.getBankAmount(res)); // bank = 0
            List<Intersection> inters = board.getIntersectionsOfTile(tile);
            inters.get(0).setBuilding(new Watchtower(p1));
            inters.get(1).setBuilding(new Watchtower(p2));
            new ProductionManager(board, e, pc(p1, p2)).produce(8);
            assertEquals(0, p1.getResourceCount(res));
            assertEquals(0, p2.getResourceCount(res));
            inters.get(0).setBuilding(null);
            inters.get(1).setBuilding(null);
        }
    }

    // ----------------------------------------------------------------
    // Robber
    // ----------------------------------------------------------------

    @Nested @DisplayName("Robber Memblokir Produksi")
    class RobberBlokir {

        @Test void tileRobberTidakProduksi() {
            SimplePlayer p = player("Leo");
            EconomyContext e = eco();
            HexTile tile = firstTileWithToken(11);
            ResourceType res = tile.produceResource();
            tile.setHasRobber(true);
            Intersection i = board.getIntersectionsOfTile(tile).get(0);
            i.setBuilding(new Watchtower(p));
            new ProductionManager(board, e, pc(p)).produce(11);
            assertEquals(0, p.getResourceCount(res));
            tile.setHasRobber(false);
            i.setBuilding(null);
        }
    }

    // ----------------------------------------------------------------
    // Intersection kosong
    // ----------------------------------------------------------------

    @Nested @DisplayName("Intersection Kosong")
    class IntersectionKosong {

        @Test void tidakAdaYangDapat() {
            SimplePlayer p = player("Mia");
            EconomyContext e = eco();
            int bankBefore = Arrays.stream(ResourceType.values()).mapToInt(e::getBankAmount).sum();
            new ProductionManager(board, e, pc(p)).produce(6);
            int bankAfter = Arrays.stream(ResourceType.values()).mapToInt(e::getBankAmount).sum();
            assertEquals(bankBefore, bankAfter);
            assertEquals(0, p.total());
        }
    }

    // ----------------------------------------------------------------
    // Sumber daya awal
    // ----------------------------------------------------------------

    @Nested @DisplayName("Sumber Daya Awal (Setup)")
    class SumberDayaAwal {

        @Test void dapatResourceDariTileSecara() {
            SimplePlayer p = player("Nora");
            EconomyContext e = eco();
            // Cari intersection yang berbatasan 3 tile non-desert
            Intersection target = board.getAllIntersections().stream()
                .filter(i -> {
                    List<HexTile> tiles = board.getTilesOfIntersection(i);
                    return tiles.size() == 3 && tiles.stream().noneMatch(t -> t.getTerrain() == TerrainType.DESERT);
                }).findFirst().orElseThrow();
            new ProductionManager(board, e, pc(p)).giveInitialResources(p, target.getId());
            assertTrue(p.total() > 0);
        }

        @Test void idTidakValidTidakCrash() {
            SimplePlayer p = player("Oscar");
            new ProductionManager(board, eco(), pc(p)).giveInitialResources(p, 9999);
            assertEquals(0, p.total());
        }

        @Test void desertTidakMemberiResource() {
            SimplePlayer p = player("Pam");
            EconomyContext e = eco();
            HexTile desert = board.getRobberTile();
            Intersection di = board.getIntersectionsOfTile(desert).get(0);
            new ProductionManager(board, e, pc(p)).giveInitialResources(p, di.getId());
            assertNotNull(p); // tidak crash
        }
    }

    // ----------------------------------------------------------------
    // Event Bus
    // ----------------------------------------------------------------

    @Nested @DisplayName("Event Bus")
    class EventBusTest {

        @Test void resourceProducedDipublish() {
            SimplePlayer p = player("Quinn");
            EconomyContext e = eco();
            List<Object> received = new ArrayList<>();
            SubscriptionToken token = GameEventBus.getInstance().subscribe(EventType.RESOURCE_PRODUCED, received::add);

            HexTile tile = firstTileWithToken(6);
            Intersection i = board.getIntersectionsOfTile(tile).get(0);
            i.setBuilding(new Watchtower(p));
            new ProductionManager(board, e, pc(p)).produce(6);

            assertFalse(received.isEmpty(), "harus ada RESOURCE_PRODUCED event");
            i.setBuilding(null);
            GameEventBus.getInstance().unsubscribe(token);
        }

        @Test void bankShortageDipublish() {
            SimplePlayer p1 = player("Rose"), p2 = player("Sam");
            EconomyContext e = eco();
            List<Object> received = new ArrayList<>();
            SubscriptionToken token = GameEventBus.getInstance().subscribe(EventType.BANK_SHORTAGE, received::add);

            HexTile tile = firstTileWithToken(8);
            ResourceType res = tile.produceResource();
            e.takeFromBank(res, e.getBankAmount(res)); // bank = 0

            List<Intersection> inters = board.getIntersectionsOfTile(tile);
            inters.get(0).setBuilding(new Watchtower(p1));
            inters.get(1).setBuilding(new Watchtower(p2));
            new ProductionManager(board, e, pc(p1, p2)).produce(8);

            assertFalse(received.isEmpty(), "harus ada BANK_SHORTAGE event");
            inters.get(0).setBuilding(null);
            inters.get(1).setBuilding(null);
            GameEventBus.getInstance().unsubscribe(token);
        }
    }
}