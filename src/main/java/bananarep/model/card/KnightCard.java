package bananarep.model.card;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;

public class KnightCard implements ExperimentCard {

    @Override
    public String getCardName() {
        return "Knight";
    }

    @Override
    public String getDescription() {
        return "Pindahkan Nimon Ungu ke tile manapun. " +
                "Kamu boleh mencuri 1 kartu sumber daya dari pemain yang punya bangunan di tile itu.";
    }

    @Override
    public void applyEffect(GameState state, Player player) {
        // TODO: koordinasi dengan RobberManager (selesai setelah Orang 2 done)
    }
}
