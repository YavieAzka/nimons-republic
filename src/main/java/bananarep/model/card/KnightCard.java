package bananarep.model.card;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;

/**
 * Kartu Penjaga (Knight).
 * Effect: pindahkan PurpleNimon ke tile lain, lalu opsional steal resource dari
 * pemain yang punya bangunan di tile tujuan.
 * Ada 14 kartu di deck standar.
 * Pemain yang mainkan 3+ Knight pertama dapat LargestArmyCard (dikelola ScoreManager).
 */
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

    /**
     * Logika perpindahan robber dan steal dijalankan oleh RobberManager.
     * applyEffect() di sini hanya sebagai trigger — RobberManager yang menangani
     * pemilihan tile (via StealDialogController) dan eksekusi steal.
     */
    @Override
    public void applyEffect(GameState state, Player player) {
        // RobberManager.handleKnightCard(state, player) dipanggil dari CardManager
        // setelah applyEffect() — tidak langsung di sini agar tidak circular dependency
        // ke RobberManager yang belum tentu selesai duluan.
        // TODO: koordinasi dengan RobberManager (selesai setelah Orang 2 done)
    }
}
