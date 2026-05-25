package bananarep.model.card;

import bananarep.interfaces.Player;

/**
 * Kartu Spesial Pasukan Terbesar.
 * Tidak dibeli dari deck — diraih otomatis oleh pemain pertama yang
 * memainkan 3 KnightCard.
 * Bernilai 2 PP. Bisa berpindah tangan jika pemain lain memainkan lebih banyak Knight.
 *
 * Pengelolaan (siapa pemegang, kapan berpindah) ada di ScoreManager (Orang 3).
 * Tracking jumlah knight per pemain ada di CardContext.
 * Kelas ini hanya data.
 */
public class LargestArmyCard {

    public static final int MINIMUM_KNIGHTS = 3;
    public static final int VICTORY_POINTS = 2;

    private Player owner;          // null jika belum ada yang memenuhi syarat
    private int currentKnightCount; // jumlah knight yang sudah dimainkan pemegang saat ini

    public LargestArmyCard() {
        this.owner = null;
        this.currentKnightCount = 0;
    }

    public Player getOwner() { return owner; }
    public int getCurrentKnightCount() { return currentKnightCount; }
    public int getVictoryPoints() { return VICTORY_POINTS; }

    public boolean hasOwner() { return owner != null; }

    /** Dipanggil ScoreManager saat pemilik kartu berganti. */
    public void transferTo(Player newOwner, int knightCount) {
        assert newOwner != null : "Owner baru tidak boleh null";
        assert knightCount >= MINIMUM_KNIGHTS : "Harus mainkan minimal " + MINIMUM_KNIGHTS + " Knight";
        this.owner = newOwner;
        this.currentKnightCount = knightCount;
    }

    /** Dipanggil ScoreManager saat pemilik sekarang mainkan Knight lagi. */
    public void updateKnightCount(int count) {
        assert count >= currentKnightCount : "Count baru tidak boleh kurang dari sekarang";
        this.currentKnightCount = count;
    }
}
