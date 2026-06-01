package bananarep.model.card;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;

public class VictoryPointCard implements ExperimentCard {

    private boolean revealed = false;

    @Override
    public String getCardName() {
        return "Secret VP";
    }

    @Override
    public String getDescription() {
        return "Worth 1 Victory Point. Kept hidden until the game ends or you declare victory.";
    }

    @Override
    public void applyEffect(GameState state, Player player) {
        this.revealed = true;
        state.logAction(player.getName() + " revealed a Secret Victory Point Card.");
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
