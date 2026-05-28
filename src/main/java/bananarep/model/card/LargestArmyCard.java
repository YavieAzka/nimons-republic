package bananarep.model.card;

import bananarep.interfaces.Player;

public class LargestArmyCard {

    public static final int MINIMUM_KNIGHTS = 3;
    public static final int VICTORY_POINTS = 2;

    private Player owner;
    private int currentKnightCount;

    public LargestArmyCard() {
        this.owner = null;
        this.currentKnightCount = 0;
    }

    public Player getOwner() {
        return owner;
    }

    public int getCurrentKnightCount() {
        return currentKnightCount;
    }

    public int getVictoryPoints() {
        return VICTORY_POINTS;
    }

    public boolean hasOwner() {
        return owner != null;
    }

    // Dipanggil ScoreManager saat pemilik kartu berganti.
    public void transferTo(Player newOwner, int knightCount) {
        assert newOwner != null : "Owner baru tidak boleh null";
        assert knightCount >= MINIMUM_KNIGHTS : "Harus mainkan minimal " + MINIMUM_KNIGHTS + " Knight";
        this.owner = newOwner;
        this.currentKnightCount = knightCount;
    }

    // Dipanggil ScoreManager saat pemilik sekarang mainkan Knight lagi.
    public void updateKnightCount(int count) {
        assert count >= currentKnightCount : "Count baru tidak boleh kurang dari sekarang";
        this.currentKnightCount = count;
    }
}
