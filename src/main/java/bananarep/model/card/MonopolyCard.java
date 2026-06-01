package bananarep.model.card;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.model.board.ResourceType;

public class MonopolyCard implements ExperimentCard {
    private ResourceType chosenResource;

    public void setChosenResource(ResourceType resource) {
        assert resource != null : "Resource yang dipilih tidak boleh null";
        this.chosenResource = resource;
    }

    public ResourceType getChosenResource() {
        return chosenResource;
    }

    @Override
    public String getCardName() {
        return "Nimon Monopoly";
    }

    @Override
    public String getDescription() {
        return "Name 1 resource type. All other players must hand over every card of that type to you";
    }

    // Mengambil semua resource jenis chosenResource dari semua pemain lain, lalu
    // memberikannya ke pemain yang memainkan kartu ini.
    @Override
    public void applyEffect(GameState state, Player player) {
        assert chosenResource != null : "chosenResource harus diset sebelum applyEffect dipanggil";

        for (Player other : state.getAllPlayers()) {
            if (other.equals(player))
                continue;

            int amount = other.getResourceCount(chosenResource);
            if (amount > 0) {
                other.removeResource(chosenResource, amount);
                player.addResource(chosenResource, amount);
            }
        }
        state.logAction(player.getName() + " used a Monopoly Card and took all " + chosenResource.name()
                + " from other players.");
    }
}
