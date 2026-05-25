package bananarep.model.card;

import bananarep.interfaces.Player;

/**
 * Kartu Spesial Jalan Terpanjang.
 * Tidak dibeli dari deck — diraih otomatis oleh pemain pertama yang
 * memiliki rangkaian pipa ≥ 5 ruas tanpa putus.
 * Bernilai 2 PP. Bisa berpindah tangan jika pemain lain melampaui panjang saat ini.
 *
 * Pengelolaan (siapa pemegang, kapan berpindah) ada di ScoreManager (Orang 3).
 * Kelas ini hanya data.
 */
public class LongestRoadCard {

    public static final int MINIMUM_LENGTH = 5;
    public static final int VICTORY_POINTS = 2;

    private Player owner;        // null jika belum ada yang memenuhi syarat
    private int currentLength;   // panjang jalan terpanjang pemegang saat ini

    public LongestRoadCard() {
        this.owner = null;
        this.currentLength = 0;
    }

    public Player getOwner() { return owner; }
    public int getCurrentLength() { return currentLength; }
    public int getVictoryPoints() { return VICTORY_POINTS; }

    public boolean hasOwner() { return owner != null; }

    /** Dipanggil ScoreManager saat pemilik kartu berganti. */
    public void transferTo(Player newOwner, int newLength) {
        assert newOwner != null : "Owner baru tidak boleh null";
        assert newLength >= MINIMUM_LENGTH : "Panjang jalan harus minimal " + MINIMUM_LENGTH;
        this.owner = newOwner;
        this.currentLength = newLength;
    }

    /** Dipanggil ScoreManager saat jalan terpanjang pemilik sekarang bertambah. */
    public void updateLength(int newLength) {
        assert newLength >= currentLength : "Panjang baru tidak boleh lebih pendek dari sekarang";
        this.currentLength = newLength;
    }
}
