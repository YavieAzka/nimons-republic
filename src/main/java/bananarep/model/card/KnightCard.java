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
        bananarep.infra.GameEventBus.getInstance().publish(
                new bananarep.infra.GameEvent(
                        bananarep.infra.GameEvent.EventType.KNIGHT_ACTIVATED,
                        player.getName(),
                        null));
    }
}
