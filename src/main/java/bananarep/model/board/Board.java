package bananarep.model.board;

import java.util.*;
import java.util.stream.Collectors;

public class Board {

    // ---------------------------------------------------------------
    // Elemen papan
    // ---------------------------------------------------------------
    private final List<HexTile>      tiles;
    private final List<Intersection> intersections;
    private final List<Path>         paths;
    private final List<Harbor>       harbors;

    // ---------------------------------------------------------------
    // Akses cepat by ID
    // ---------------------------------------------------------------
    private final Map<Integer, HexTile>      tileById;
    private final Map<Integer, Intersection> intersectionById;
    private final Map<Integer, Path>         pathById;
 
    // Koordinat cube: tileId → [q, r, s]
    private final Map<Integer, int[]> tileCoordinates;


    /** tileId -> list intersectionId yang mengelilingi tile tersebut */
    private final Map<Integer, List<Integer>> tileToIntersections;

    /** intersectionId → list tileId yang berbatasan */
    private final Map<Integer, List<Integer>> intersectionToTiles;

    /** intersectionId → list pathId yang keluar dari intersection ini */
    private final Map<Integer, List<Integer>> intersectionToPaths;

    /** pathId → [intersectionId, intersectionId] (selalu 2 ujung) */
    private final Map<Integer, List<Integer>> pathToIntersections;

    /**
     * intersectionId → list intersectionId tetangga langsung.
     * Dipakai untuk Distance Rule di BuildManager.
     */
    private final Map<Integer, List<Integer>> intersectionNeighbors;

    // ---------------------------------------------------------------
    // Constructor — hanya dipanggil oleh MapGenerator
    // ---------------------------------------------------------------

    public Board(
            List<HexTile>      tiles,
            List<Intersection> intersections,
            List<Path>         paths,
            List<Harbor>       harbors,
            Map<Integer, int[]>          tileCoordinates,
            Map<Integer, List<Integer>>  tileToIntersections,
            Map<Integer, List<Integer>>  intersectionToTiles,
            Map<Integer, List<Integer>>  intersectionToPaths,
            Map<Integer, List<Integer>>  pathToIntersections,
            Map<Integer, List<Integer>>  intersectionNeighbors
    ) {
        this.tiles         = Collections.unmodifiableList(new ArrayList<>(tiles));
        this.intersections = Collections.unmodifiableList(new ArrayList<>(intersections));
        this.paths         = Collections.unmodifiableList(new ArrayList<>(paths));
        this.harbors       = Collections.unmodifiableList(new ArrayList<>(harbors));

        // Build lookup maps
        this.tileById         = buildMap(tiles,         HexTile::getId);
        this.intersectionById = buildMap(intersections, Intersection::getId);
        this.pathById         = buildMap(paths,         Path::getId);

        this.tileCoordinates       = Collections.unmodifiableMap(new HashMap<>(tileCoordinates));
        this.tileToIntersections   = deepCopy(tileToIntersections);
        this.intersectionToTiles   = deepCopy(intersectionToTiles);
        this.intersectionToPaths   = deepCopy(intersectionToPaths);
        this.pathToIntersections   = deepCopy(pathToIntersections);
        this.intersectionNeighbors = deepCopy(intersectionNeighbors);
    }

    // ---------------------------------------------------------------
    // Metode untuk ProductionManager
    // ---------------------------------------------------------------

    /**
     * Mengembalikan semua tile yang token-nya cocok dengan hasil dadu
     * DAN sedang bisa berproduksi (tidak ada robber, bukan desert).
     */
    public List<HexTile> getTilesWithToken(int diceRoll) {
        return tiles.stream()
                .filter(t -> t.getNumToken() == diceRoll && t.isProducing())
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------------------
    // Metode untuk BuildManager (Orang 3)
    // ---------------------------------------------------------------

    /**
     * Mengembalikan intersection tetangga langsung dari intersection yang diberikan.
     * Dipakai untuk Distance Rule: semua tetangga harus kosong sebelum bangunan bisa dibangun.
     */
    public List<Intersection> getAdjacentIntersections(Intersection intersection) {
        return resolveIntersections(
                intersectionNeighbors.getOrDefault(intersection.getId(), Collections.emptyList())
        );
    }

    /** Mengembalikan semua path yang terhubung ke intersection tertentu. */
    public List<Path> getPathsFromIntersection(Intersection intersection) {
        return resolvePaths(
                intersectionToPaths.getOrDefault(intersection.getId(), Collections.emptyList())
        );
    }

    /** Mengembalikan dua intersection di ujung path tertentu. */
    public List<Intersection> getIntersectionsOfPath(Path path) {
        return resolveIntersections(
                pathToIntersections.getOrDefault(path.getId(), Collections.emptyList())
        );
    }

    /** Mengembalikan semua intersection yang mengelilingi tile tertentu. */
    public List<Intersection> getIntersectionsOfTile(HexTile tile) {
        return resolveIntersections(
                tileToIntersections.getOrDefault(tile.getId(), Collections.emptyList())
        );
    }

    // ---------------------------------------------------------------
    // Metode untuk RobberManager (Orang 4)
    // ---------------------------------------------------------------

    /** Mengembalikan tile yang saat ini ditempati PurpleNimon. */
    public HexTile getRobberTile() {
        return tiles.stream()
                .filter(HexTile::getHasRobber)
                .findFirst()
                .orElse(null);
    }

    // ---------------------------------------------------------------
    // Metode untuk TradeManager (Orang 5)
    // ---------------------------------------------------------------

    /**
     * Mengembalikan semua harbor yang berbatasan dengan intersection tertentu.
     * Dipakai untuk cek apakah pemain bisa akses harbor dari Pos Pantau/Lab-nya.
     */
    public List<Harbor> getHarborsAtIntersection(Intersection intersection) {
        return harbors.stream()
                .filter(h -> h.getIntersectionIdA() == intersection.getId()
                          || h.getIntersectionIdB() == intersection.getId())
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------------------
    // Getter umum
    // ---------------------------------------------------------------

    public List<HexTile>      getAllTiles()         { return tiles; }
    public List<Intersection> getAllIntersections() { return intersections; }
    public List<Path>         getAllPaths()          { return paths; }
    public List<Harbor>       getAllHarbors()        { return harbors; }

    public HexTile      getTileById(int id)         { return tileById.get(id); }
    public Intersection getIntersectionById(int id) { return intersectionById.get(id); }
    public Path         getPathById(int id)         { return pathById.get(id); }

    /** Mengembalikan koordinat cube [q, r, s] dari tile. */
    public int[] getCubeCoordinates(HexTile tile) {
        return tileCoordinates.get(tile.getId());
    }

    /** Mengembalikan semua tile yang bersebelahan langsung dengan tile tertentu (berbagi sisi). */
    public List<HexTile> getNeighborTiles(HexTile tile) {
        int[] coord = tileCoordinates.get(tile.getId());
        if (coord == null) return Collections.emptyList();

        int q = coord[0], r = coord[1], s = coord[2];
        int[][] directions = {
            {1,-1,0},{1,0,-1},{0,1,-1},{-1,1,0},{-1,0,1},{0,-1,1}
        };

        List<HexTile> neighbors = new ArrayList<>();
        for (int[] d : directions) {
            int nq = q + d[0], nr = r + d[1], ns = s + d[2];
            tiles.stream()
                 .filter(t -> {
                     int[] c = tileCoordinates.get(t.getId());
                     return c != null && c[0] == nq && c[1] == nr && c[2] == ns;
                 })
                 .findFirst()
                 .ifPresent(neighbors::add);
        }
        return neighbors;
    }

    /** Mengembalikan semua tile yang berbatasan dengan intersection tertentu. */
    public List<HexTile> getTilesOfIntersection(Intersection intersection) {
        List<Integer> ids = intersectionToTiles.getOrDefault(
                intersection.getId(), Collections.emptyList());
        return ids.stream()
                  .map(tileById::get)
                  .filter(Objects::nonNull)
                  .collect(Collectors.toList());
    }

    // ---------------------------------------------------------------
    // Helper private
    // ---------------------------------------------------------------

    private List<Intersection> resolveIntersections(List<Integer> ids) {
        return ids.stream()
                  .map(intersectionById::get)
                  .filter(Objects::nonNull)
                  .collect(Collectors.toList());
    }

    private List<Path> resolvePaths(List<Integer> ids) {
        return ids.stream()
                  .map(pathById::get)
                  .filter(Objects::nonNull)
                  .collect(Collectors.toList());
    }

    private static <T> Map<Integer, T> buildMap(List<T> list,
                                                 java.util.function.Function<T, Integer> keyFn) {
        Map<Integer, T> map = new HashMap<>();
        list.forEach(item -> map.put(keyFn.apply(item), item));
        return Collections.unmodifiableMap(map);
    }

    private static Map<Integer, List<Integer>> deepCopy(Map<Integer, List<Integer>> src) {
        Map<Integer, List<Integer>> copy = new HashMap<>();
        src.forEach((k, v) -> copy.put(k, Collections.unmodifiableList(new ArrayList<>(v))));
        return Collections.unmodifiableMap(copy);
    }
}