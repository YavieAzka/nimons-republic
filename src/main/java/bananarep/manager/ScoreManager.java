package bananarep.manager;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.build.LongestRoadCalculator;

/**
 * Menghitung dan mengelola Poin Prestasi (VP) semua pemain.
 *
 * Sumber VP:
 * 1. Bangunan — Watchtower = 1 VP, Laboratory = 2 VP
 * 2. Longest Road — pemain pertama dengan jalan >=5 ruas dapat +2 VP (Kartu
 * Spesial)
 * 3. Largest Army — pemain pertama dengan >=3 Knight Card dapat +2 VP (Kartu
 * Spesial)
 * 4. Secret VP — dari Kartu Poin Prestasi Rahasia
 */
public class ScoreManager {

    public static final int LONGEST_ROAD_MIN = 5;
    public static final int LARGEST_ARMY_MIN = 3;
    public static final int SPECIAL_CARD_VP = 2;
    public static final int WINNING_VP = 10;

    private final GameState gameState;
    private final LongestRoadCalculator longestRoadCalc;

    public ScoreManager(GameState gameState, Board board) {
        this.gameState = gameState;
        this.longestRoadCalc = new LongestRoadCalculator(board);
    }

    /**
     * Hitung total VP pemain saat ini (termasuk kartu spesial & rahasia).
     */
    public int getTotalVP(Player player) {
        int buildingVp = player.getBuildingVP();
        int secretVp = player.getSecretVictoryPoints();
        int roadVp = player.hasLongestRoad() ? SPECIAL_CARD_VP : 0;
        int armyVp = player.hasLargestArmy() ? SPECIAL_CARD_VP : 0;

        int total = buildingVp + secretVp + roadVp + armyVp;

        System.out.printf("[VP CHECK] Player: %s | Total: %d (Build: %d, SecretCard: %d, Road: %d, Army: %d)%n",
                player.getName(), total, buildingVp, secretVp, roadVp, armyVp);

        return total;
    }

    /**
     * Cek apakah pemain sudah mencapai batas kemenangan.
     */
    public boolean hasWon(Player player) {
        return getTotalVP(player) >= WINNING_VP;
    }

    /**
     * Menghitung ulang panjang jalan terpanjang satu pemain.
     */
    public void updatePlayerLongestRoad(Player player) {
        player.setLongestRoadLength(longestRoadCalc.calculate(player));
    }

    /**
     * Menghitung ulang pemegang kartu "Jalan Terpanjang".
     * Dipanggil setelah pembangunan jalan atau bangunan yang memutus jalan.
     */
    public void recalculateLongestRoad() {
        List<Player> allPlayers = gameState.getAllPlayers();
        Player currentHolder = gameState.getLongestRoadHolder();
        int oldHolderLength = (currentHolder != null) ? currentHolder.getLongestRoadLength() : 0;

        // 1. Update panjang jalan untuk SEMUA pemain
        int tempGlobalMax = 0;
        for (Player p : allPlayers) {
            int len = longestRoadCalc.calculate(p);
            p.setLongestRoadLength(len);
            if (len > tempGlobalMax)
                tempGlobalMax = len;
        }
        final int globalMax = tempGlobalMax;

        // 2. Tentukan pemegang baru
        Player newHolder = currentHolder;

        if (globalMax < LONGEST_ROAD_MIN) {
            // Kasus 1: Tidak ada yang mencapai batas minimum
            newHolder = null;
        } else if (currentHolder == null) {
            // Kasus 2: Belum ada pemegang, cari pemenang unik
            List<Player> top = allPlayers.stream().filter(p -> p.getLongestRoadLength() == globalMax).toList();
            if (top.size() == 1)
                newHolder = top.get(0);
        } else {
            // Kasus 3: Sudah ada pemegang
            int currentLen = currentHolder.getLongestRoadLength();

            if (currentLen < oldHolderLength) {
                // Jalan pemegang lama terputus!
                List<Player> top = allPlayers.stream().filter(p -> p.getLongestRoadLength() == globalMax).toList();
                if (top.size() == 1) {
                    newHolder = top.get(0);
                } else if (!top.contains(currentHolder)) {
                    // Pemegang lama tidak lagi yang terpanjang dan ada seri di atasnya
                    newHolder = null;
                }
                // Jika top.contains(currentHolder) tapi ada seri, currentHolder tetap pegang
                // (seri karena terputus)
            } else {
                // Jalan pemegang lama aman atau bertambah, hanya bisa kalah jika ada yang
                // STRICTLY longer
                List<Player> strictlyLonger = allPlayers.stream()
                        .filter(p -> p.getLongestRoadLength() > currentLen)
                        .toList();
                if (strictlyLonger.size() == 1 && strictlyLonger.get(0).getLongestRoadLength() == globalMax) {
                    newHolder = strictlyLonger.get(0);
                } else if (strictlyLonger.size() > 1) {
                    // Ada beberapa pemain yang melampaui holder lama secara bersamaan (jarang tapi
                    // mungkin)
                    // Jika ada pemenang unik di antara mereka, ambil. Jika seri, kembalikan ke
                    // bank?
                    // Spec: "new contender must be strictly longer". Jika ada 2+ contender baru
                    // yang sama-sama > holder,
                    // dan mereka seri, biasanya kartu kembali ke bank.
                    newHolder = null;
                }
            }
        }

        // 3. Update state jika ada perubahan
        if (newHolder != currentHolder) {
            if (currentHolder != null)
                currentHolder.setHasLongestRoad(false);
            gameState.setLongestRoadHolder(newHolder);

            if (newHolder != null) {
                newHolder.setHasLongestRoad(true);
                gameState.logAction("Jalan Terpanjang sekarang dipegang oleh " + newHolder.getName()
                        + " (panjang: " + newHolder.getLongestRoadLength() + ").");
                bananarep.infra.GameEventBus.getInstance().publish(
                        new bananarep.infra.GameEvent(
                                bananarep.infra.GameEvent.EventType.LONGEST_ROAD_CLAIMED,
                                newHolder.getName(), newHolder.getName()));
                checkWin(newHolder);
            } else {
                String reason = (globalMax < LONGEST_ROAD_MIN) ? "panjang < 5" : "seri antar contender baru";
                gameState.logAction("Kartu Jalan Terpanjang dikembalikan ke bank (" + reason + ").");
            }
        }
    }

    public void checkWin(Player player) {
        if (hasWon(player)) {
            bananarep.infra.GameEventBus.getInstance().publish(
                    new bananarep.infra.GameEvent(bananarep.infra.GameEvent.EventType.VICTORY_DECLARED,
                            player.getName(), player.getName()));
        }
    }

    /**
     * Menghitung ulang pemegang kartu "Pasukan Terbesar".
     * Dipanggil setelah pemain memainkan Kartu Penjaga.
     */
    public void recalculateLargestArmy() {
        List<Player> allPlayers = gameState.getAllPlayers();
        Player currentHolder = gameState.getLargestArmyHolder();

        int maxKnights = (currentHolder == null) ? LARGEST_ARMY_MIN - 1 : currentHolder.getKnightCardsPlayed();
        Player newHolder = null;

        for (Player p : allPlayers) {
            if (p.getKnightCardsPlayed() > maxKnights) {
                maxKnights = p.getKnightCardsPlayed();
                newHolder = p;
            }
        }

        if (newHolder != null && newHolder != currentHolder) {
            if (newHolder != null && newHolder != currentHolder) {
                if (currentHolder != null)
                    currentHolder.setHasLargestArmy(false);
                newHolder.setHasLargestArmy(true);
                gameState.setLargestArmyHolder(newHolder);
                gameState.logAction("Pasukan Terbesar sekarang dipegang oleh " + newHolder.getName()
                        + " (jumlah: " + maxKnights + ").");
                bananarep.infra.GameEventBus.getInstance().publish(
                        new bananarep.infra.GameEvent(
                                bananarep.infra.GameEvent.EventType.LARGEST_ARMY_CLAIMED,
                                newHolder.getName(), newHolder.getName()));
                checkWin(newHolder);
            }
        }
    }

    /** Rangkuman VP semua pemain untuk ditampilkan di UI. */
    public Map<String, Integer> getAllVPSummary() {
        Map<String, Integer> summary = new LinkedHashMap<>();
        for (Player p : gameState.getAllPlayers()) {
            summary.put(p.getName(), getTotalVP(p));
        }
        return Collections.unmodifiableMap(summary);
    }
}
