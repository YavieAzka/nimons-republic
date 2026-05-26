package bananarep.interfaces;

/**
 * Kontrak strategi untuk pemain bot.
 * Implementasi disediakan via plugin .jar yang di-load saat lobby.
 */
public interface PlayerStrategy {

    /**
     * Dipanggil setiap giliran bot setelah dadu dilempar.
     * Bot memutuskan sendiri semua aksi (build, trade, beli kartu).
     */
    void takeTurn(GameState state, Player player);

    /** Nama strategi untuk ditampilkan di lobby. Contoh: "Greedy Bot" */
    String getStrategyName();
}
