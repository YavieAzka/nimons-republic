package bananarep.model.card;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.model.board.ResourceType;

/**
 * Kartu Monopoli Nimon.
 * Effect: pemain menyebut satu jenis sumber daya, lalu mengambil SEMUA kartu
 * jenis itu dari semua pemain lain. Bank tidak terlibat — ini transfer antar pemain.
 */
public class MonopolyCard implements ExperimentCard {

    // Jenis resource yang dipilih — diset oleh CardDialogController sebelum applyEffect dipanggil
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
        return "Monopoly";
    }

    @Override
    public String getDescription() {
        return "Pilih satu jenis sumber daya. Ambil semua kartu jenis itu dari semua pemain lain.";
    }

    /**
     * Mengambil semua resource jenis chosenResource dari semua pemain lain,
     * lalu memberikannya ke pemain yang memainkan kartu ini.
     */
    @Override
    public void applyEffect(GameState state, Player player) {
        assert chosenResource != null : "chosenResource harus diset sebelum applyEffect dipanggil";

        for (Player other : state.getAllPlayers()) {
            if (other.equals(player)) continue;

            int amount = other.getResourceCount(chosenResource);
            if (amount > 0) {
                other.removeResource(chosenResource, amount);
                player.addResource(chosenResource, amount);
            }
        }
    }
}
