package bananarep.model.card;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;

/**
 * Kartu Poin Prestasi Rahasia.
 * Bernilai 1 PP tapi tersembunyi dari pemain lain sampai pemiliknya menang.
 * ScoreManager yang menghitung VP dari kartu ini — selalu ikut dihitung,
 * tapi hanya diungkap ke UI saat game over.
 * Ada 5 kartu di deck standar.
 */
public class VictoryPointCard implements ExperimentCard {

    private boolean revealed = false;

    @Override
    public String getCardName() {
        return "Victory Point";
    }

    @Override
    public String getDescription() {
        return "+1 Poin Prestasi. Tersembunyi dari pemain lain hingga kamu menang.";
    }

    /**
     * Kartu ini tidak punya efek aktif — nilainya dihitung pasif oleh ScoreManager.
     * applyEffect() hanya mengungkap kartu (dipanggil saat game over).
     */
    @Override
    public void applyEffect(GameState state, Player player) {
        this.revealed = true;
    }

    public boolean isRevealed() {
        return revealed;
    }

    /** Dipanggil ScoreManager untuk menghitung VP — selalu +1 terlepas dari revealed atau tidak. */
    public int getVictoryPoints() {
        return 1;
    }
}
