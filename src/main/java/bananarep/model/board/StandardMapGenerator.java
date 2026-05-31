package bananarep.model.board;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import bananarep.interfaces.MapGeneratorPlugin;

/**
 * Generator peta Banana Republic standar (19 tile heksagonal, fixed layout).
 *
 * Implements MapGeneratorPlugin sehingga bisa dipakai sebagai default
 * ketika tidak ada plugin peta eksternal yang di-load.
 *
 * Pendekatan algoritmik:
 *  1. Definisikan 19 tile dengan koordinat cube (q,r,s)
 *  2. Derive intersection dari kombinasi 3 tile yang saling bersebelahan
 *  3. Derive path dari pasangan intersection yang berbagi sisi tile yang sama
 *  4. Hardcode 9 harbor beserta intersection yang berbatasan
 *
 * Koordinat cube memakai konvensi: q + r + s = 0
 * Enam arah tetangga: {+1,-1,0}, {+1,0,-1}, {0,+1,-1}, {-1,+1,0}, {-1,0,+1}, {0,-1,+1}
 */
public class StandardMapGenerator implements MapGeneratorPlugin {

    // 6 arah tetangga dalam cube coordinates
    private static final int[][] HEX_DIRECTIONS = {
        { 1, -1,  0},
        { 1,  0, -1},
        { 0,  1, -1},
        {-1,  1,  0},
        {-1,  0,  1},
        { 0, -1,  1}
    };

    @Override
    public Board generateBoard() {
        // ----------------------------------------------------------------
        // Langkah 1: Buat 19 HexTile dengan koordinat cube dan data terrain
        // ----------------------------------------------------------------
        List<TileData> tileDataList = buildTileData();

        List<HexTile>       tiles           = new ArrayList<>();
        Map<Integer, int[]> tileCoordinates = new HashMap<>();
        // Key: "q,r,s" → tileId, untuk lookup cepat saat derive intersection
        Map<String, Integer> coordToTileId  = new HashMap<>();

        for (TileData td : tileDataList) {
            // Gurun (tile id=0) adalah posisi awal PurpleNimon
            boolean hasRobber = (td.terrain == TerrainType.DESERT);
            HexTile tile = new HexTile(td.id, td.token, td.terrain, hasRobber);
            tiles.add(tile);
            tileCoordinates.put(td.id, new int[]{td.q, td.r, td.s});
            coordToTileId.put(coordKey(td.q, td.r, td.s), td.id);
        }

        // ----------------------------------------------------------------
        // Langkah 2: Derive Intersection secara algoritmik
        //
        // Setiap intersection adalah titik pertemuan tepat 3 tile (atau 1-2
        // tile di pesisir). Dalam cube coordinates, sebuah "vertex" hex dapat
        // diidentifikasi unik dari pasangan tile + arah vertex.
        //
        // Strategi: untuk setiap tile T, ia punya 6 vertex. Setiap vertex
        // dibagi bersama oleh T dan (hingga) 2 tetangganya. Kita identifikasi
        // setiap vertex dengan set tile-id yang berbagi vertex tersebut,
        // lalu beri ID unik.
        //
        // Setiap tile punya 6 vertex, masing-masing berada di antara dua
        // arah tetangga berurutan. Vertex ke-i terletak di antara tetangga
        // arah i dan arah (i+1)%6.
        // ----------------------------------------------------------------

        // vertexKey (sorted set of tileIds as string) → intersectionId
        Map<String, Integer>         vertexKeyToId    = new LinkedHashMap<>();
        // intersectionId → list tileId yang berbagi vertex ini
        Map<Integer, List<Integer>>  intersectionToTiles = new HashMap<>();

        int nextIntersectionId = 0;

        for (TileData td : tileDataList) {
            // 6 vertex untuk tile ini
            for (int i = 0; i < 6; i++) {
                // Dua tetangga yang berbagi vertex ini
                int[] d1 = HEX_DIRECTIONS[i];
                int[] d2 = HEX_DIRECTIONS[(i + 1) % 6];

                int n1q = td.q + d1[0], n1r = td.r + d1[1], n1s = td.s + d1[2];
                int n2q = td.q + d2[0], n2r = td.r + d2[1], n2s = td.s + d2[2];

                // Kumpulkan tileId yang berbagi vertex ini (tile itu sendiri + tetangga yang ada)
                Set<Integer> sharingTiles = new TreeSet<>();
                sharingTiles.add(td.id);

                Integer n1id = coordToTileId.get(coordKey(n1q, n1r, n1s));
                Integer n2id = coordToTileId.get(coordKey(n2q, n2r, n2s));
                if (n1id != null) sharingTiles.add(n1id);
                if (n2id != null) sharingTiles.add(n2id);

                String vkey = sharingTiles.toString();
                if (!vertexKeyToId.containsKey(vkey)) {
                    vertexKeyToId.put(vkey, nextIntersectionId);
                    intersectionToTiles.put(nextIntersectionId, new ArrayList<>(sharingTiles));
                    nextIntersectionId++;
                }
            }
        }

        // ----------------------------------------------------------------
        // FIX: Tile-tile di "pojok" ring-2 punya vertex yang menghadap murni
        // ke laut (tidak berbagi dengan tile manapun). Vertex ini tidak
        // ter-generate oleh loop di atas karena sharingTiles-nya hanya berisi
        // 1 tile, dan vertex dari sisi yang sama sudah ter-generate dari tile
        // tetangga. Kita perlu generate vertex "laut" yang benar-benar kosong.
        //
        // Tile pojok ring-2: koordinat di mana dua komponen bernilai ±2.
        // Tile ini punya 2 vertex yang menghadap ke laut murni (hanya 1 tile
        // yang berbagi). Dalam urutan vertex 0-5, vertex yang "terluar" adalah
        // vertex yang tidak berbagi dengan tetangga manapun.
        //
        // Kita deteksi: setiap vertex yang sharingTiles-nya berisi hanya 1 tile
        // DAN kedua tetangga (n1, n2) tidak ada di peta → itu vertex pesisir murni.
        // Loop di atas sudah mencakup kasus ini (sharingTiles = {td.id} saja),
        // tapi kita perlu pastikan setiap kombinasi unik ter-generate.
        //
        // Ternyata bug-nya bukan di sini — bug-nya ada di tile pojok yang
        // vertex-nya di-share antara diri sendiri dan SATU tetangga (bukan dua).
        // Ini menghasilkan vkey yang sama dengan vertex tetangga tersebut,
        // padahal secara geometri mereka vertex BERBEDA.
        //
        // Solusi: gunakan koordinat geometri vertex sebagai key, bukan set tile.
        // Koordinat vertex dalam cube fractional: pusat antara tile dan dua tetangga.
        // Kita representasikan sebagai triplet (q*3, r*3, s*3) ditambah offset vertex.
        // Ini menjamin setiap vertex unik secara geometri.
        // ----------------------------------------------------------------

        // Reset dan rebuild dengan key geometri
        vertexKeyToId.clear();
        intersectionToTiles.clear();
        nextIntersectionId = 0;

        for (TileData td : tileDataList) {
            for (int i = 0; i < 6; i++) {
                // Key geometri: rata-rata koordinat 3 "pusat" yang membentuk vertex ini
                // Representasikan sebagai vektor 3*tile + dir[i] + dir[(i+1)%6]
                // sehingga unik per vertex di seluruh peta
                int[] d1 = HEX_DIRECTIONS[i];
                int[] d2 = HEX_DIRECTIONS[(i + 1) % 6];

                // Koordinat geometri vertex = posisi tile + d1 + d2 (dalam skala 3x)
                // Ini unik karena setiap vertex hex punya koordinat berbeda
                int gq = td.q * 3 + d1[0] + d2[0];
                int gr = td.r * 3 + d1[1] + d2[1];
                int gs = td.s * 3 + d1[2] + d2[2];
                String geoKey = gq + ":" + gr + ":" + gs;

                if (!vertexKeyToId.containsKey(geoKey)) {
                    // Kumpulkan tile yang berbagi vertex ini untuk relasi topologi
                    Set<Integer> sharingTiles = new TreeSet<>();
                    sharingTiles.add(td.id);

                    int n1q = td.q + d1[0], n1r = td.r + d1[1], n1s = td.s + d1[2];
                    int n2q = td.q + d2[0], n2r = td.r + d2[1], n2s = td.s + d2[2];
                    Integer n1id = coordToTileId.get(coordKey(n1q, n1r, n1s));
                    Integer n2id = coordToTileId.get(coordKey(n2q, n2r, n2s));
                    if (n1id != null) sharingTiles.add(n1id);
                    if (n2id != null) sharingTiles.add(n2id);

                    vertexKeyToId.put(geoKey, nextIntersectionId);
                    intersectionToTiles.put(nextIntersectionId, new ArrayList<>(sharingTiles));
                    nextIntersectionId++;
                }
            }
        }

        // Buat objek Intersection
        List<Intersection> intersections = new ArrayList<>();
        for (int i = 0; i < nextIntersectionId; i++) {
            intersections.add(new Intersection(i));
        }

        // ----------------------------------------------------------------
        // Langkah 3: Bangun tileToIntersections (kebalikan dari intersectionToTiles)
        // ----------------------------------------------------------------
        Map<Integer, List<Integer>> tileToIntersections = new HashMap<>();
        for (HexTile t : tiles) tileToIntersections.put(t.getId(), new ArrayList<>());

        for (Map.Entry<Integer, List<Integer>> entry : intersectionToTiles.entrySet()) {
            int intersId = entry.getKey();
            for (int tileId : entry.getValue()) {
                tileToIntersections.get(tileId).add(intersId);
            }
        }

        // ----------------------------------------------------------------
        // Langkah 4: Derive Path secara algoritmik
        //
        // Sebuah path adalah sisi bersama antara dua intersection yang
        // keduanya berbagi setidaknya satu tile yang sama. Dengan kata lain,
        // dua intersection bertetangga (terhubung oleh path) jika dan hanya
        // jika |sharedTiles(iA) ∩ sharedTiles(iB)| >= 1.
        //
        // Untuk efisiensi: untuk setiap tile, ambil 6 intersection di
        // sekelilingnya, lalu buat path untuk setiap pasangan intersection
        // yang berurutan (pasangan i dan (i+1)%6 dalam urutan keliling tile).
        // ----------------------------------------------------------------

        // edgeKey "minId-maxId" → pathId
        Map<String, Integer>         edgeKeyToId      = new LinkedHashMap<>();
        Map<Integer, List<Integer>>  pathToIntersections = new HashMap<>();
        Map<Integer, List<Integer>>  intersectionToPaths = new HashMap<>();
        int nextPathId = 0;

        for (int i = 0; i < nextIntersectionId; i++) {
            intersectionToPaths.put(i, new ArrayList<>());
        }

        for (TileData td : tileDataList) {
            // Dapatkan 6 intersection yang mengelilingi tile ini, dalam urutan melingkar
            List<Integer> ring = getOrderedIntersectionsForTile(td, tileDataList, vertexKeyToId, coordToTileId);

            // Setiap pasangan berurutan dalam ring membentuk satu path (sisi tile)
            for (int i = 0; i < ring.size(); i++) {
                int iA = ring.get(i);
                int iB = ring.get((i + 1) % ring.size());

                int minId = Math.min(iA, iB);
                int maxId = Math.max(iA, iB);
                String ekey = minId + "-" + maxId;

                if (!edgeKeyToId.containsKey(ekey)) {
                    edgeKeyToId.put(ekey, nextPathId);
                    List<Integer> endpoints = Arrays.asList(iA, iB);
                    pathToIntersections.put(nextPathId, endpoints);
                    intersectionToPaths.get(iA).add(nextPathId);
                    intersectionToPaths.get(iB).add(nextPathId);
                    nextPathId++;
                }
            }
        }

        // Buat objek Path
        List<Path> paths = new ArrayList<>();
        for (int i = 0; i < nextPathId; i++) {
            paths.add(new Path(i));
        }

        // ----------------------------------------------------------------
        // Langkah 5: Bangun intersectionNeighbors
        //
        // Dua intersection bertetangga jika ada path yang menghubungkan keduanya.
        // ----------------------------------------------------------------
        Map<Integer, List<Integer>> intersectionNeighbors = new HashMap<>();
        for (int i = 0; i < nextIntersectionId; i++) {
            intersectionNeighbors.put(i, new ArrayList<>());
        }

        for (Map.Entry<Integer, List<Integer>> entry : pathToIntersections.entrySet()) {
            List<Integer> endpoints = entry.getValue();
            int iA = endpoints.get(0);
            int iB = endpoints.get(1);
            intersectionNeighbors.get(iA).add(iB);
            intersectionNeighbors.get(iB).add(iA);
        }

        // ----------------------------------------------------------------
        // Langkah 6: Hardcode 9 Harbor
        // Harbor disimpan menggunakan intersectionId yang sudah digenerate.
        // Kita tentukan harbor berdasarkan koordinat tile pesisir terdekat
        // dan vertex yang relevan.
        // ----------------------------------------------------------------
        List<Harbor> harbors = buildHarbors(tileDataList, vertexKeyToId, coordToTileId);

        // ----------------------------------------------------------------
        // Langkah 7: Rakit Board
        // ----------------------------------------------------------------
        return new Board(
                tiles,
                intersections,
                paths,
                harbors,
                tileCoordinates,
                tileToIntersections,
                intersectionToTiles,
                intersectionToPaths,
                pathToIntersections,
                intersectionNeighbors
        );
    }

    // ================================================================
    // Data layout peta Banana Republic standar
    // ================================================================

    /**
     * Mendefinisikan 19 tile dengan terrain, token, dan koordinat cube.
     * Layout mengikuti peta Banana Republic standar dari spesifikasi.
     *
     * Ring 0 (center, 1 tile):   (0,0,0)
     * Ring 1 (6 tile):           jarak 1 dari center
     * Ring 2 (12 tile):          jarak 2 dari center
     *
     * Distribusi terrain sesuai spesifikasi:
     *   FOREST: 4, HILL: 3, FIELD: 4, MOUNTAIN: 3, BANANAGARDEN: 4, DESERT: 1
     *
     * Token (tidak ada 7, 2 dan 12 masing-masing 1, sisanya 2 masing-masing):
     *   2,3,3,4,4,5,5,6,6,8,8,9,9,10,10,11,11,12
     */
    private List<TileData> buildTileData() {
        List<TileData> list = new ArrayList<>();
        int id = 0;

        // Ring 0 — center
        list.add(new TileData(id++,  0,  0,  0, TerrainType.DESERT,      0 )); // Gurun = posisi awal robber

        // Ring 1 — 6 tile searah jarum jam dari arah kanan atas
        list.add(new TileData(id++,  1, -1,  0, TerrainType.FIELD,       9 ));
        list.add(new TileData(id++,  1,  0, -1, TerrainType.HILL,        10));
        list.add(new TileData(id++,  0,  1, -1, TerrainType.FOREST,      6 ));
        list.add(new TileData(id++, -1,  1,  0, TerrainType.BANANAGARDEN,3 ));
        list.add(new TileData(id++, -1,  0,  1, TerrainType.MOUNTAIN,    8 ));
        list.add(new TileData(id++,  0, -1,  1, TerrainType.FIELD,       4 ));

        // Ring 2 — 12 tile searah jarum jam dari arah kanan
        list.add(new TileData(id++,  2, -2,  0, TerrainType.FOREST,      5 ));
        list.add(new TileData(id++,  2, -1, -1, TerrainType.BANANAGARDEN,2 ));
        list.add(new TileData(id++,  2,  0, -2, TerrainType.HILL,        6 ));
        list.add(new TileData(id++,  1,  1, -2, TerrainType.MOUNTAIN,    11));
        list.add(new TileData(id++,  0,  2, -2, TerrainType.FOREST,      3 ));
        list.add(new TileData(id++, -1,  2, -1, TerrainType.FIELD,       4 ));
        list.add(new TileData(id++, -2,  2,  0, TerrainType.BANANAGARDEN,5 ));
        list.add(new TileData(id++, -2,  1,  1, TerrainType.HILL,        9 ));
        list.add(new TileData(id++, -2,  0,  2, TerrainType.FOREST,      10));
        list.add(new TileData(id++, -1, -1,  2, TerrainType.MOUNTAIN,    8 ));
        list.add(new TileData(id++,  0, -2,  2, TerrainType.FIELD,       11));
        list.add(new TileData(id++,  1, -2,  1, TerrainType.BANANAGARDEN,12));

        return list;
    }

    /**
     * Mendefinisikan 9 harbor.
     * Setiap harbor ditentukan oleh dua tile pesisir yang berdekatan
     * dan vertex (intersection) yang relevan.
     *
     * Harbor menggunakan pasangan intersection yang berada di sisi laut
     * dari tile ring-2 tertentu.
     */
    private List<Harbor> buildHarbors(
            List<TileData> tileDataList,
            Map<String, Integer> vertexKeyToId,
            Map<String, Integer> coordToTileId) {

        List<Harbor> harbors = new ArrayList<>();

        // Setiap harbor didefinisikan oleh:
        //   - tile pesisir (q,r,s) yang menjadi acuan
        //   - dua vertex index (0-5) dari tile tersebut yang menghadap laut
        //   - jenis resource dan rasio
        //
        // Vertex i dari tile T terletak di antara tetangga arah i dan (i+1)%6

        Object[][] harborDefs = {
            // { q, r, s, vertexA, vertexB, ResourceType/null, ratio }
            // null resource = harbor umum (3:1)

            // Sisi kanan atas (antara tile 7 dan 8 di ring 2)
            { 2, -2,  0,  0,  1, null,                   3 },  // Harbor Umum
            { 2,  0, -2,  1,  2, ResourceType.BRICK,     2 },  // Batu Bata
            { 1,  1, -2,  1,  2, ResourceType.WOOD,      2 },  // Kayu
            { 0,  2, -2,  2,  3, null,                   3 },  // Harbor Umum
            {-2,  2,  0,  3,  4, ResourceType.WHEAT,     2 },  // Gandum
            {-2,  0,  2,  4,  5, ResourceType.ORE,       2 },  // Bijih
            {-1, -1,  2,  4,  5, null,                   3 },  // Harbor Umum
            { 0, -2,  2,  5,  0, ResourceType.BANANA,    2 },  // Pisang
            { 1, -2,  1,  5,  0, null,                   3 },  // Harbor Umum
        };

        for (Object[] def : harborDefs) {
            int hq = (int) def[0], hr = (int) def[1], hs = (int) def[2];
            int vA = (int) def[3], vB = (int) def[4];
            ResourceType res = (ResourceType) def[5];
            int ratio = (int) def[6];

            // Dapatkan dua intersectionId dari vertex tile ini
            Integer idA = resolveVertex(hq, hr, hs, vA, coordToTileId, vertexKeyToId);
            Integer idB = resolveVertex(hq, hr, hs, vB, coordToTileId, vertexKeyToId);

            if (idA != null && idB != null) {
                harbors.add(new Harbor(res, ratio, idA, idB));
            }
        }

        return harbors;
    }

    // ================================================================
    // Helper: derive intersection ID untuk vertex ke-i dari tile (q,r,s)
    // ================================================================

    /**
     * Mengembalikan intersectionId untuk vertex ke-vertexIdx dari tile (q,r,s).
     * Vertex ke-i berbagi antara tile (q,r,s), tetangga arah i, dan tetangga arah (i+1)%6.
     */
    private Integer resolveVertex(int q, int r, int s, int vertexIdx,
                                   Map<String, Integer> coordToTileId,
                                   Map<String, Integer> vertexKeyToId) {
        int[] d1 = HEX_DIRECTIONS[vertexIdx];
        int[] d2 = HEX_DIRECTIONS[(vertexIdx + 1) % 6];
        // Gunakan key geometri yang sama seperti saat generate
        int gq = q * 3 + d1[0] + d2[0];
        int gr = r * 3 + d1[1] + d2[1];
        int gs = s * 3 + d1[2] + d2[2];
        return vertexKeyToId.get(gq + ":" + gr + ":" + gs);
    }

    /**
     * Mengembalikan 6 intersectionId yang mengelilingi tile ini,
     * dalam urutan melingkar (searah jarum jam dari vertex 0).
     */
    private List<Integer> getOrderedIntersectionsForTile(
            TileData td,
            List<TileData> allTiles,
            Map<String, Integer> vertexKeyToId,
            Map<String, Integer> coordToTileId) {

        List<Integer> ring = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Integer intersId = resolveVertex(td.q, td.r, td.s, i, coordToTileId, vertexKeyToId);
            if (intersId != null) ring.add(intersId);
        }
        return ring;
    }

    // ================================================================
    // Helper: coordinate key
    // ================================================================

    private static String coordKey(int q, int r, int s) {
        return q + "," + r + "," + s;
    }

    // ================================================================
    // Inner class: data sementara untuk tile sebelum jadi HexTile
    // ================================================================

    private static class TileData {
        final int id, q, r, s, token;
        final TerrainType terrain;

        TileData(int id, int q, int r, int s, TerrainType terrain, int token) {
            this.id = id; this.q = q; this.r = r; this.s = s;
            this.terrain = terrain; this.token = token;
        }
    }
}