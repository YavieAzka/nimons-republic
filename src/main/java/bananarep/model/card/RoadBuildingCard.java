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
        return "Bangun 2 Pipa Transportasi secara gratis. " +
                "Penempatan mengikuti aturan pembangunan normal (harus terhubung dengan pipa/bangunanmu).";
    }

    // Memberi pemain 2 "road token" gratis yang akan dikonsumsi oleh BuildManager
    @Override
    public void applyEffect(GameState state, Player player) {
        // TODO: set flag freeRoadsRemaining = 2 di PlayerContext atau TurnContext
        // Koordinasi dengan Orang 2 (TurnContext) atau Orang 3 (BuildManager)
    }
}
