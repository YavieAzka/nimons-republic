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
 *  1. Bangunan      — Watchtower = 1 VP, Laboratory = 2 VP
 *  2. Longest Road  — pemain pertama dengan jalan >=5 ruas dapat +2 VP (Kartu Spesial)
 *  3. Largest Army  — pemain pertama dengan >=3 Knight Card dapat +2 VP (Kartu Spesial)
 *  4. Secret VP     — dari Kartu Poin Prestasi Rahasia
 */
public class ScoreManager {

    public static final int LONGEST_ROAD_MIN   = 5;
    public static final int LARGEST_ARMY_MIN   = 3;
    public static final int SPECIAL_CARD_VP    = 2;
    public static final int WINNING_VP         = 10;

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
        int vp = 0;
        vp += player.getBuildingVP();
        vp += player.getSecretVictoryPoints();
        if (player.hasLongestRoad()) vp += SPECIAL_CARD_VP;
        if (player.hasLargestArmy()) vp += SPECIAL_CARD_VP;
        return vp;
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
        Player newHolder = null;
        int maxLen = LONGEST_ROAD_MIN - 1;
        boolean tie = false;

        for (Player p : allPlayers) {
            int len = longestRoadCalc.calculate(p);
            p.setLongestRoadLength(len);
            
            if (len > maxLen) {
                maxLen = len;
                newHolder = p;
                tie = false;
            } else if (len == maxLen && maxLen >= LONGEST_ROAD_MIN) {
                tie = true;
            }
        }

        Player currentHolder = gameState.getLongestRoadHolder();
        
        if (tie || newHolder == null) {
            if (currentHolder != null) {
                currentHolder.setHasLongestRoad(false);
                gameState.setLongestRoadHolder(null);
                gameState.logAction("Kartu Jalan Terpanjang dikembalikan ke bank.");
            }
        } else if (currentHolder != newHolder) {
            if (currentHolder != null) currentHolder.setHasLongestRoad(false);
            newHolder.setHasLongestRoad(true);
            gameState.setLongestRoadHolder(newHolder);
            gameState.logAction("Jalan Terpanjang sekarang dipegang oleh " + newHolder.getName() 
                + " (panjang: " + maxLen + ").");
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
            if (currentHolder != null) currentHolder.setHasLargestArmy(false);
            newHolder.setHasLargestArmy(true);
            gameState.setLargestArmyHolder(newHolder);
            gameState.logAction("Pasukan Terbesar sekarang dipegang oleh " + newHolder.getName() 
                + " (jumlah: " + maxKnights + ").");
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
