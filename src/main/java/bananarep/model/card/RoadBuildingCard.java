package bananarep.model.card;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;

/**
 * Kartu Konstruksi Cepat (Road Building).
 * Effect: pemain boleh membangun 2 road secara gratis sesuai aturan pembangunan normal.
 * Kalau hanya tersisa 1 road di stok, hanya 1 yang bisa dibangun.
 * Kalau stok 0, kartu tetap dimainkan tapi tidak ada efek.
 */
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

    /**
     * Memberi pemain 2 "road token" gratis yang akan dikonsumsi oleh BuildManager
     * saat pemain menempatkan road via GameBoardController.
     * BuildManager yang validasi konektivitas — bukan kartu ini.
     */
    @Override
    public void applyEffect(GameState state, Player player) {
        // TODO: set flag freeRoadsRemaining = 2 di PlayerContext atau TurnContext
        // Koordinasi dengan Orang 2 (TurnContext) atau Orang 3 (BuildManager)
    }
}
