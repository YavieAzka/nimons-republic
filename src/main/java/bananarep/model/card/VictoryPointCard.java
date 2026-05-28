package bananarep.model.card;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;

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

    @Override
    public void applyEffect(GameState state, Player player) {
        this.revealed = true;
    }

    public boolean isRevealed() {
        return revealed;
    }

    // Dipanggil ScoreManager untuk menghitung VP — selalu +1 terlepas dari revealed
    // atau tidak.
    public int getVictoryPoints() {
        return 1;
    }
}
