package bananarep.model.build;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;

/**
 * Menghitung panjang jalan berurutan terpanjang milik seorang pemain.
 *
 * Algoritma: DFS dari setiap intersection yang memiliki jalan milik player,
 * melacak path yang sudah dikunjungi. Berhenti jika intersection berikutnya
 * ditempati bangunan musuh (jalan terputus).
 *
 * Kompleksitas: O(P * 2^P) terburuk, tapi P (jumlah jalan per pemain) ≤ 15
 * sehingga praktis sangat cepat.
 *
 * Dipakai oleh BuildManager setiap kali ada pembangunan jalan atau Pos Pantau
 * baru untuk memperbarui status Kartu Spesial "Jalan Terpanjang".
 */
public class LongestRoadCalculator {

    private final Board board;

    public LongestRoadCalculator(Board board) {
        this.board = board;
    }

    /**
     * Mengembalikan panjang jalan berurutan terpanjang milik {@code player}.
     * Minimal 0, maksimal 15.
     */
    public int calculate(Player player) {
        int maxLength = 0;

        // Coba mulai DFS dari setiap intersection yang berdekatan dengan jalan player
        Set<Integer> visited = new HashSet<>();
        for (Intersection start : board.getAllIntersections()) {
            if (hasPlayerRoadAdjacent(player, start)) {
                int length = dfs(player, start, new HashSet<>());
                if (length > maxLength)
                    maxLength = length;
            }
        }
        return maxLength;
    }

    // ---------------------------------------------------------------
    // DFS rekursif
    // ---------------------------------------------------------------

    /**
     * DFS dari {@code current} intersection, menghitung panjang jalan berurutan.
     *
     * @param visitedPaths set pathId yang sudah dilalui dalam jalur ini
     * @return panjang terpanjang dari titik ini
     */
    private int dfs(Player player, Intersection current, Set<Integer> visitedPaths) {
        int best = 0;

        for (Path path : board.getPathsFromIntersection(current)) {
            // Hanya jalan milik player
            if (path.isEmpty() || !path.getOwner().equals(player))
                continue;
            // Jangan revisit path yang sama dalam satu jalur
            if (visitedPaths.contains(path.getId()))
                continue;

            // Temukan intersection di ujung lain path ini
            Intersection next = getOtherEnd(path, current);
            if (next == null)
                continue;

            // Jika ujung lain ditempati bangunan musuh → jalan terputus, berhenti
            if (!next.isEmpty() && !next.getBuilding().getOwner().equals(player)) {
                // Tetap hitung path ini, tapi tidak bisa lanjut
                visitedPaths.add(path.getId());
                best = Math.max(best, 1);
                visitedPaths.remove(path.getId());
                continue;
            }

            visitedPaths.add(path.getId());
            int length = 1 + dfs(player, next, visitedPaths);
            if (length > best)
                best = length;
            visitedPaths.remove(path.getId());
        }

        return best;
    }

    // ---------------------------------------------------------------
    // Helper
    // ---------------------------------------------------------------

    private boolean hasPlayerRoadAdjacent(Player player, Intersection intersection) {
        for (Path path : board.getPathsFromIntersection(intersection)) {
            if (!path.isEmpty() && path.getOwner().equals(player)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Dari dua ujung {@code path}, kembalikan ujung yang BUKAN {@code current}.
     */
    private Intersection getOtherEnd(Path path, Intersection current) {
        List<Intersection> ends = board.getIntersectionsOfPath(path);
        for (Intersection end : ends) {
            if (end.getId() != current.getId())
                return end;
        }
        return null;
    }
}