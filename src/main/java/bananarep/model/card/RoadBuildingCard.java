package bananarep.model.card;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;

public class RoadBuildingCard implements ExperimentCard {

    @Override
    public String getCardName() {
        return "Road Building";
    }

    @Override
    public String getDescription() {
        return "Place 2 Transport Pipes anywhere for free, following normal road-building rules";
    }

    @Override
    public void applyEffect(GameState state, Player player) {
        state.getTurnContext().setFreeRoadsRemaining(2);
        bananarep.infra.GameEventBus.getInstance().publish(
                new bananarep.infra.GameEvent(
                        bananarep.infra.GameEvent.EventType.ROAD_BUILDING_PLAYED,
                        player.getName(),
                        null));
        state.logAction(player.getName() + " used a Road Building Card and can place 2 free roads.");
    }
}
