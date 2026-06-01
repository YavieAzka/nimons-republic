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
        return "Move the Purple Nimon to any terrain. Steal 1 random resource from a player adjacent to its new location.";
    }

    @Override
    public void applyEffect(GameState state, Player player) {
        bananarep.infra.GameEventBus.getInstance().publish(
                new bananarep.infra.GameEvent(
                        bananarep.infra.GameEvent.EventType.KNIGHT_ACTIVATED,
                        player.getName(),
                        null));
        state.logAction(player.getName() + " used a Knight Card! The Purple Nimon moved.");
    }
}
