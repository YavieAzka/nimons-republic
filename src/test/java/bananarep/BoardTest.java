package bananarep;

import bananarep.model.board.*;
import bananarep.model.player.*;
import org.junit.jupiter.api.*;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Board & StandardMapGenerator")
class BoardTest {

    private static Board board;

    @BeforeAll
    static void setup() {
        board = new StandardMapGenerator().generateBoard();
    }

    @Nested @DisplayName("Topologi Dasar")
    class TopologiDasar {
        @Test void jumlahTile()         { assertEquals(19, board.getAllTiles().size()); }
        @Test void jumlahIntersection() { assertEquals(54, board.getAllIntersections().size()); }
        @Test void jumlahPath()         { assertEquals(72, board.getAllPaths().size()); }
        @Test void jumlahHarbor()       { assertEquals(9,  board.getAllHarbors().size()); }
        @Test void getTileByIdValid()   { assertNotNull(board.getTileById(0)); assertEquals(0, board.getTileById(0).getId()); }
        @Test void getTileByIdInvalid() { assertNull(board.getTileById(999)); }
        @Test void getIntersectionByIdValid() { assertNotNull(board.getIntersectionById(0)); }
        @Test void getPathByIdValid()         { assertNotNull(board.getPathById(0)); }
        @Test void tileIdUnik()         { assertEquals(19, board.getAllTiles().stream().map(HexTile::getId).collect(Collectors.toSet()).size()); }
        @Test void intersectionIdUnik() { assertEquals(54, board.getAllIntersections().stream().map(Intersection::getId).collect(Collectors.toSet()).size()); }
        @Test void pathIdUnik()         { assertEquals(72, board.getAllPaths().stream().map(Path::getId).collect(Collectors.toSet()).size()); }
    }

    @Nested @DisplayName("Distribusi Terrain")
    class DistribusiTerrain {
        private Map<TerrainType, Long> count() {
            return board.getAllTiles().stream().collect(Collectors.groupingBy(HexTile::getTerrain, Collectors.counting()));
        }
        @Test void forest()       { assertEquals(4L, count().getOrDefault(TerrainType.FOREST, 0L)); }
        @Test void hill()         { assertEquals(3L, count().getOrDefault(TerrainType.HILL, 0L)); }
        @Test void field()        { assertEquals(4L, count().getOrDefault(TerrainType.FIELD, 0L)); }
        @Test void mountain()     { assertEquals(3L, count().getOrDefault(TerrainType.MOUNTAIN, 0L)); }
        @Test void bananaGarden() { assertEquals(4L, count().getOrDefault(TerrainType.BANANAGARDEN, 0L)); }
        @Test void desert()       { assertEquals(1L, count().getOrDefault(TerrainType.DESERT, 0L)); }
    }

    @Nested @DisplayName("Distribusi Token")
    class DistribusiToken {
        private List<Integer> tokens() {
            return board.getAllTiles().stream().filter(t -> t.getTerrain() != TerrainType.DESERT)
                .map(HexTile::getNumToken).sorted().collect(Collectors.toList());
        }
        @Test void jumlah18()           { assertEquals(18, tokens().size()); }
        @Test void tidakAdaToken7()     { assertFalse(tokens().contains(7)); }
        @Test void token2Sekali()       { assertEquals(1L, tokens().stream().filter(t -> t == 2).count()); }
        @Test void token12Sekali()      { assertEquals(1L, tokens().stream().filter(t -> t == 12).count()); }
        @Test void token6DuaKali()      { assertEquals(2L, tokens().stream().filter(t -> t == 6).count()); }
        @Test void token8DuaKali()      { assertEquals(2L, tokens().stream().filter(t -> t == 8).count()); }
        @Test void semuaDalamRange()    { assertTrue(tokens().stream().allMatch(t -> t >= 2 && t <= 12)); }
        @Test void desertToken0()       { assertEquals(0, board.getAllTiles().stream().filter(t -> t.getTerrain() == TerrainType.DESERT).findFirst().orElseThrow().getNumToken()); }
    }

    @Nested @DisplayName("getTilesWithToken")
    class GetTilesWithToken {
        @Test void token6Dua()  { assertEquals(2, board.getTilesWithToken(6).size()); }
        @Test void token2Satu() { assertEquals(1, board.getTilesWithToken(2).size()); }
        @Test void token7Nol()  { assertEquals(0, board.getTilesWithToken(7).size()); }
        @Test void token99Nol() { assertEquals(0, board.getTilesWithToken(99).size()); }
        @Test void token0Nol()  { assertEquals(0, board.getTilesWithToken(0).size()); }
        @Test void robberMemblokir() {
            HexTile tile = board.getTilesWithToken(9).stream().findFirst().orElseThrow();
            tile.setHasRobber(true);
            assertFalse(board.getTilesWithToken(9).contains(tile));
            tile.setHasRobber(false);
        }
    }

    @Nested @DisplayName("getIntersectionsOfTile")
    class GetIntersectionsOfTile {
        @Test void setiapTile6Intersection() {
            board.getAllTiles().forEach(t -> assertEquals(6, board.getIntersectionsOfTile(t).size(), "tile " + t.getId()));
        }
        @Test void duaTileBersebelahan2Shared() {
            HexTile c = board.getTileById(0), n = board.getNeighborTiles(c).get(0);
            Set<Integer> ci = board.getIntersectionsOfTile(c).stream().map(Intersection::getId).collect(Collectors.toSet());
            Set<Integer> ni = board.getIntersectionsOfTile(n).stream().map(Intersection::getId).collect(Collectors.toSet());
            ci.retainAll(ni);
            assertEquals(2, ci.size());
        }
    }

    @Nested @DisplayName("getAdjacentIntersections (Distance Rule)")
    class AdjacentIntersections {
        @Test void tiapIntersection2atau3Tetangga() {
            board.getAllIntersections().forEach(i -> { int n = board.getAdjacentIntersections(i).size(); assertTrue(n == 2 || n == 3, "i=" + i.getId() + " n=" + n); });
        }
        @Test void simetris() {
            board.getAllIntersections().subList(0, 10).forEach(a ->
                board.getAdjacentIntersections(a).forEach(b -> assertTrue(
                    board.getAdjacentIntersections(b).stream().anyMatch(x -> x.getId() == a.getId()), "tidak simetris: " + a.getId() + "↔" + b.getId()))
            );
        }
        @Test void tidakSelfRef() {
            board.getAllIntersections().forEach(i -> assertFalse(board.getAdjacentIntersections(i).stream().anyMatch(n -> n.getId() == i.getId())));
        }
    }

    @Nested @DisplayName("Path ↔ Intersection")
    class PathIntersectionRelation {
        @Test void tiapIntersection2atau3Path() {
            board.getAllIntersections().forEach(i -> { int n = board.getPathsFromIntersection(i).size(); assertTrue(n == 2 || n == 3, "i=" + i.getId() + " n=" + n); });
        }
        @Test void pathCountSamaNaighborCount() {
            board.getAllIntersections().forEach(i -> assertEquals(board.getPathsFromIntersection(i).size(), board.getAdjacentIntersections(i).size(), "i=" + i.getId()));
        }
        @Test void tiapPath2Intersection() {
            board.getAllPaths().forEach(p -> assertEquals(2, board.getIntersectionsOfPath(p).size(), "p=" + p.getId()));
        }
        @Test void konsistensi() {
            board.getAllPaths().subList(0, 10).forEach(p ->
                board.getIntersectionsOfPath(p).forEach(end ->
                    assertTrue(board.getPathsFromIntersection(end).stream().anyMatch(x -> x.getId() == p.getId()), "p=" + p.getId() + " tidak ada di i=" + end.getId()))
            );
        }
    }

    @Nested @DisplayName("Robber (PurpleNimon awal)")
    class RobberTest {
        @Test void diDesert()          { assertEquals(TerrainType.DESERT, board.getRobberTile().getTerrain()); }
        @Test void hanya1Robber()      { assertEquals(1L, board.getAllTiles().stream().filter(HexTile::getHasRobber).count()); }
        @Test void desertTidakProduksi(){ assertFalse(board.getRobberTile().isProducing()); }
        @Test void nonDesertProduksi() {
            HexTile t = board.getAllTiles().stream().filter(x -> x.getTerrain() != TerrainType.DESERT).findFirst().orElseThrow();
            assertTrue(t.isProducing());
        }
    }

    @Nested @DisplayName("Harbor")
    class HarborTests {
        @Test void umum4()    { assertEquals(4L, board.getAllHarbors().stream().filter(Harbor::isGeneral).count()); }
        @Test void khusus5()  { assertEquals(5L, board.getAllHarbors().stream().filter(h -> !h.isGeneral()).count()); }
        @Test void adaBanana(){ assertTrue(board.getAllHarbors().stream().anyMatch(h -> h.getResourceType() == ResourceType.BANANA)); }
        @Test void adaWood()  { assertTrue(board.getAllHarbors().stream().anyMatch(h -> h.getResourceType() == ResourceType.WOOD)); }
        @Test void adaYangPunyaHarbor() { assertTrue(board.getAllIntersections().stream().anyMatch(i -> !board.getHarborsAtIntersection(i).isEmpty())); }
        @Test void intersectionIdValid() {
            board.getAllHarbors().forEach(h -> { assertNotNull(board.getIntersectionById(h.getIntersectionIdA())); assertNotNull(board.getIntersectionById(h.getIntersectionIdB())); });
        }
    }

    @Nested @DisplayName("Intersection State")
    class IntersectionStateTests {
        @Test void baruKosong() { Intersection i = board.getIntersectionById(0); assertTrue(i.isEmpty()); assertNull(i.getBuilding()); }
        @Test void setBuildingBerhasil() {
            Intersection i = board.getIntersectionById(1);
            Building b = new Building() { @Override public int getVictoryPoints() { return 1; } };
            i.setBuilding(b); assertFalse(i.isEmpty()); assertEquals(1, i.getBuilding().getVictoryPoints()); i.setBuilding(null);
        }
        @Test void setNullKosong() { Intersection i = board.getIntersectionById(2); i.setBuilding(new Building() { @Override public int getVictoryPoints() { return 1; } }); i.setBuilding(null); assertTrue(i.isEmpty()); }
        @Test void equalsBerdasarkanId() { assertEquals(board.getIntersectionById(5), board.getIntersectionById(5)); }
        @Test void notEqualsBedaId()     { assertNotEquals(board.getIntersectionById(0), board.getIntersectionById(1)); }
    }

    @Nested @DisplayName("Path State")
    class PathStateTests {
        @Test void baruKosong()   { Path p = board.getPathById(0); assertTrue(p.isEmpty()); assertNull(p.getRoad()); assertNull(p.getOwner()); }
        @Test void setRoadBerhasil() { Path p = board.getPathById(1); p.setRoad(new Road()); assertFalse(p.isEmpty()); p.setRoad(null); }
        @Test void setNullKosong()   { Path p = board.getPathById(2); p.setRoad(new Road()); p.setRoad(null); assertTrue(p.isEmpty()); }
        @Test void equalsBerdasarkanId() { assertEquals(board.getPathById(3), board.getPathById(3)); }
    }

    @Nested @DisplayName("getNeighborTiles")
    class NeighborTilesTest {
        @Test void center6Tetangga() { assertEquals(6, board.getNeighborTiles(board.getTileById(0)).size()); }
        @Test void simetris() {
            HexTile c = board.getTileById(0);
            board.getNeighborTiles(c).forEach(n -> assertTrue(board.getNeighborTiles(n).stream().anyMatch(t -> t.getId() == c.getId())));
        }
    }

    @Nested @DisplayName("getTilesOfIntersection")
    class GetTilesOfIntersection {
        @Test void adaPesisir()  { assertTrue(board.getAllIntersections().stream().anyMatch(i -> board.getTilesOfIntersection(i).size() <= 2)); }
        @Test void adaDalam3()   { assertTrue(board.getAllIntersections().stream().anyMatch(i -> board.getTilesOfIntersection(i).size() == 3)); }
        @Test void konsistensi() {
            board.getAllTiles().subList(0, 5).forEach(tile ->
                board.getIntersectionsOfTile(tile).forEach(i ->
                    assertTrue(board.getTilesOfIntersection(i).stream().anyMatch(t -> t.getId() == tile.getId()), "tile " + tile.getId() + " tidak di i=" + i.getId()))
            );
        }
    }
}