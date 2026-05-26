package bananarep.manager;

import java.util.List;

import bananarep.exception.BuildException;
import bananarep.exception.BuildException.Reason;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;
import bananarep.model.board.ResourceType;
import bananarep.model.build.BuildResult;
import bananarep.model.build.BuildResult.Type;
import bananarep.model.build.BuildValidator;
import bananarep.model.build.LongestRoadCalculator;
import bananarep.model.player.Laboratory;
import bananarep.model.player.Road;
import bananarep.model.player.Watchtower;

/**
 * Mengelola semua aksi pembangunan dalam permainan Banana Republic.
 *
 * Tanggung jawab:
 *  - Membangun Pipa Transportasi (Road)
 *  - Membangun Pos Pantau (Watchtower)
 *  - Upgrade Pos Pantau -> Laboratorium (Laboratory)
 *  - Membeli Kartu Temuan Dr. Neroifa
 *  - Memeriksa & memperbarui status Kartu Spesial Jalan Terpanjang
 *
 * Validasi didelegasikan ke {@link BuildValidator} (SRP).
 * Kalkulasi jalan terpanjang didelegasikan ke {@link LongestRoadCalculator}.
 *
 * === BIAYA PEMBANGUNAN ===
 *  Pipa Transportasi : 1 Kayu + 1 Batu Bata
 *  Pos Pantau        : 1 Kayu + 1 Batu Bata + 1 Pisang + 1 Gandum
 *  Laboratorium      : 3 Bijih + 2 Gandum  (upgrade Pos Pantau)
 *  Kartu Temuan      : 1 Bijih + 1 Pisang + 1 Gandum
 *
 * === BATAS BANGUNAN PER PEMAIN ===
 *  Pipa Transportasi : 15
 *  Pos Pantau        : 5
 *  Laboratorium      : 4
 */
public class BuildManager {

    // Biaya sumber daya
    private static final ResourceType[] ROAD_COST       = { ResourceType.WOOD, ResourceType.BRICK };
    private static final ResourceType[] SETTLEMENT_COST = { ResourceType.WOOD, ResourceType.BRICK,
                                                             ResourceType.BANANA, ResourceType.WHEAT };
    private static final ResourceType[] CITY_COST       = { ResourceType.ORE, ResourceType.ORE,
                                                             ResourceType.ORE, ResourceType.WHEAT,
                                                             ResourceType.WHEAT };
    private static final ResourceType[] DEV_CARD_COST   = { ResourceType.ORE, ResourceType.BANANA,
                                                             ResourceType.WHEAT };

    // Batas bangunan per pemain
    private static final int MAX_ROADS       = 15;
    private static final int MAX_SETTLEMENTS = 5;
    private static final int MAX_CITIES      = 4;

    // dependasi
    private final GameState             gameState;
    private final Board                 board;
    private final BuildValidator        validator;
    private final LongestRoadCalculator longestRoadCalc;

    public BuildManager(GameState gameState, Board board) {
        this.gameState      = gameState;
        this.board          = board;
        this.validator      = new BuildValidator();
        this.longestRoadCalc = new LongestRoadCalculator(board);
    }

    // 1. Pipa Transportasi

    /**
     * Membangun Pipa Transportasi milik {@code player} di {@code path}.
     *
     * @param freeRoad true jika gratis (dari Kartu Inovasi "Konstruksi Cepat")
     * @throws BuildException jika validasi gagal atau sumber daya tidak cukup
     */
    public BuildResult buildRoad(Player player, Path path, boolean freeRoad) {
        if (player.getRoadCount() >= MAX_ROADS) {
            throw new BuildException(Reason.MAX_BUILDINGS_REACHED,
                "Batas maksimal " + MAX_ROADS + " Pipa Transportasi tercapai.");
        }
        validator.validateRoad(board, player, path);
        if (!freeRoad) chargePlayer(player, ROAD_COST);

        path.setRoad(new Road(player));
        player.incrementRoadCount();
        updateLongestRoad(player);

        gameState.logAction(player.getName() + " membangun Pipa Transportasi di jalur " + path.getId() + ".");
        return new BuildResult(Type.ROAD, path.getId(), player.getName());
    }

    /**
     * Versi fase Set-Up: gratis, pipa harus menempel ke Pos Pantau yang baru ditempatkan.
     */
    public BuildResult buildRoadSetup(Player player, Path path, Intersection adjacentSettlement) {
        boolean adjacent = board.getPathsFromIntersection(adjacentSettlement)
                                .stream()
                                .anyMatch(p -> p.getId() == path.getId());
        if (!adjacent) {
            throw new BuildException(Reason.NOT_CONNECTED,
                "Pipa harus menempel pada Pos Pantau yang baru ditempatkan.");
        }
        if (!path.isEmpty()) {
            throw new BuildException(Reason.PATH_OCCUPIED,
                "Path " + path.getId() + " sudah ditempati.");
        }

        path.setRoad(new Road(player));
        player.incrementRoadCount();

        gameState.logAction(player.getName() + " menempatkan Pipa Transportasi (setup) di jalur " + path.getId() + ".");
        return new BuildResult(Type.ROAD, path.getId(), player.getName());
    }

    // 2. Pos Pantau (Watchtower)

    /**
     * Membangun Pos Pantau milik {@code player} di {@code intersection}.
     *
     * @param setupPhase true jika dipanggil saat inisiasi papan (gratis, tanpa syarat koneksi)
     * @throws BuildException jika validasi gagal atau sumber daya tidak cukup
     */
    public BuildResult buildSettlement(Player player, Intersection intersection, boolean setupPhase) {
        if (player.getSettlementCount() >= MAX_SETTLEMENTS) {
            throw new BuildException(Reason.MAX_BUILDINGS_REACHED,
                "Batas maksimal " + MAX_SETTLEMENTS + " Pos Pantau tercapai.");
        }
        validator.validateSettlement(board, player, intersection, setupPhase);
        if (!setupPhase) chargePlayer(player, SETTLEMENT_COST);

        intersection.setBuilding(new Watchtower(player));
        player.incrementSettlementCount();
        updateAllLongestRoads(); // settlement baru bisa memutus jalan terpanjang pemain lain

        gameState.logAction(player.getName() + " membangun Pos Pantau di persimpangan " + intersection.getId() + ".");
        return new BuildResult(Type.SETTLEMENT, intersection.getId(), player.getName());
    }

    // ================================================================
    // 3. Laboratorium (upgrade Watchtower → Laboratory)
    // ================================================================

    /**
     * Mengupgrade Pos Pantau di {@code intersection} menjadi Laboratorium.
     * Watchtower dikembalikan ke supply pemain (settlement count turun 1).
     *
     * @throws BuildException jika validasi gagal atau sumber daya tidak cukup
     */
    public BuildResult buildCity(Player player, Intersection intersection) {
        if (player.getCityCount() >= MAX_CITIES) {
            throw new BuildException(Reason.MAX_BUILDINGS_REACHED,
                "Batas maksimal " + MAX_CITIES + " Laboratorium tercapai.");
        }
        validator.validateCity(player, intersection);
        chargePlayer(player, CITY_COST);

        intersection.setBuilding(new Laboratory(player));
        player.decrementSettlementCount(); // Watchtower kembali ke supply
        player.incrementCityCount();

        gameState.logAction(player.getName() + " meng-upgrade Pos Pantau menjadi Laboratorium di persimpangan " + intersection.getId() + ".");
        return new BuildResult(Type.CITY, intersection.getId(), player.getName());
    }

    // ================================================================
    // 4. Kartu Temuan Dr. Neroifa
    // ================================================================

    /**
     * Pemain membeli 1 Kartu Temuan dari deck.
     *
     * @throws BuildException jika deck habis atau sumber daya tidak cukup
     */
    public BuildResult buyDevelopmentCard(Player player) {
        if (gameState.isDeckEmpty()) {
            throw new BuildException(Reason.DECK_EMPTY,
                "Deck Kartu Temuan Dr. Neroifa sudah habis.");
        }
        chargePlayer(player, DEV_CARD_COST);
        gameState.drawDevelopmentCard(player);

        gameState.logAction(player.getName() + " membeli Kartu Temuan Dr. Neroifa.");
        return new BuildResult(Type.DEVELOPMENT_CARD, -1, player.getName());
    }

    // ================================================================
    // Query untuk UI — enable/disable tombol pembangunan
    // ================================================================

    public boolean canBuildRoad(Player player) {
        return player.getRoadCount() < MAX_ROADS && hasResources(player, ROAD_COST);
    }

    public boolean canBuildSettlement(Player player) {
        return player.getSettlementCount() < MAX_SETTLEMENTS && hasResources(player, SETTLEMENT_COST);
    }

    public boolean canBuildCity(Player player) {
        return player.getCityCount() < MAX_CITIES
            && player.getSettlementCount() > 0
            && hasResources(player, CITY_COST);
    }

    public boolean canBuyDevelopmentCard(Player player) {
        return !gameState.isDeckEmpty() && hasResources(player, DEV_CARD_COST);
    }

    // ================================================================
    // Longest Road
    // ================================================================

    private void updateLongestRoad(Player player) {
        int newLength = longestRoadCalc.calculate(player);
        player.setLongestRoadLength(newLength);

        Player currentHolder = gameState.getLongestRoadHolder();
        int currentMax = (currentHolder == null) ? 4 : currentHolder.getLongestRoadLength();

        if (newLength >= 5 && newLength > currentMax) {
            if (currentHolder != null && !currentHolder.getName().equals(player.getName())) {
                currentHolder.setHasLongestRoad(false);
                gameState.logAction(player.getName() + " merebut Jalan Terpanjang dari "
                    + currentHolder.getName() + "! (panjang: " + newLength + ")");
            } else {
                gameState.logAction(player.getName() + " mendapatkan Jalan Terpanjang! (panjang: " + newLength + ")");
            }
            player.setHasLongestRoad(true);
            gameState.setLongestRoadHolder(player);
        }
    }

    private void updateAllLongestRoads() {
        List<Player> allPlayers = gameState.getAllPlayers();
        for (Player p : allPlayers) {
            p.setLongestRoadLength(longestRoadCalc.calculate(p));
        }

        Player holder = gameState.getLongestRoadHolder();
        if (holder == null) return;

        int holderLength = holder.getLongestRoadLength();
        if (holderLength < 5) {
            holder.setHasLongestRoad(false);
            gameState.setLongestRoadHolder(null);
            gameState.logAction("Jalan Terpanjang dikembalikan ke bank karena terputus.");
            return;
        }

        for (Player p : allPlayers) {
            if (!p.getName().equals(holder.getName()) && p.getLongestRoadLength() >= holderLength) {
                holder.setHasLongestRoad(false);
                gameState.setLongestRoadHolder(null);
                gameState.logAction("Jalan Terpanjang dikembalikan ke bank (seri antara "
                    + holder.getName() + " dan " + p.getName() + ").");
                return;
            }
        }
    }

    // ================================================================
    // Helper: bayar sumber daya (atomik — cek dulu semua, baru potong)
    // ================================================================

    private void chargePlayer(Player player, ResourceType[] cost) {
        int[] needed = new int[ResourceType.values().length];
        for (ResourceType r : cost) needed[r.ordinal()]++;

        // Validasi dulu sebelum potong apapun
        for (ResourceType r : ResourceType.values()) {
            if (needed[r.ordinal()] > 0 && player.getResourceCount(r) < needed[r.ordinal()]) {
                throw new BuildException(Reason.INSUFFICIENT_RESOURCES,
                    "Sumber daya tidak cukup: butuh " + needed[r.ordinal()]
                    + " " + r + ", punya " + player.getResourceCount(r) + ".");
            }
        }

        // Potong dan kembalikan ke bank
        for (ResourceType r : ResourceType.values()) {
            if (needed[r.ordinal()] > 0) {
                player.removeResource(r, needed[r.ordinal()]);
                gameState.getBank().returnResource(r, needed[r.ordinal()]);
            }
        }
    }

    private boolean hasResources(Player player, ResourceType[] cost) {
        int[] needed = new int[ResourceType.values().length];
        for (ResourceType r : cost) needed[r.ordinal()]++;
        for (ResourceType r : ResourceType.values()) {
            if (player.getResourceCount(r) < needed[r.ordinal()]) return false;
        }
        return true;
    }
}