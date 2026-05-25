package bananarep.command;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameCommand;
import bananarep.interfaces.Player;
import bananarep.manager.CardManager;

/**
 * Command untuk memainkan satu ExperimentCard dari tangan pemain.
 *
 * Aturan validasi (sesuai spesifikasi):
 * 1. Kartu harus ada di tangan pemain
 * 2. Kartu tidak boleh baru dibeli di giliran yang sama (flag boughtThisTurn)
 * 3. Pemain hanya boleh memainkan 1 kartu per giliran (kecuali
 * VictoryPointCard)
 * 4. Harus dalam fase TradePhase (bukan RollPhase atau EndPhase)
 *
 * Dependency:
 * - CardManager (Prioritas 4 — selesai setelah HumanPlayer dari Orang 3)
 * - TurnContext dari Orang 2 (untuk cek fase giliran)
 */
public class PlayCardCommand implements GameCommand {

    private final Player player;
    private final ExperimentCard card;
    private final CardManager cardManager;

    public PlayCardCommand(Player player, ExperimentCard card, CardManager cardManager) {
        this.player = player;
        this.card = card;
        this.cardManager = cardManager;
    }

    // @Override
    public boolean validate() {
        // TODO: cek card ada di tangan player
        // TODO: cek card.boughtThisTurn == false
        // TODO: cek belum ada kartu lain dimainkan giliran ini (kecuali VP card)
        // TODO: cek currentPhase == TradePhase via TurnContext
        throw new UnsupportedOperationException("TODO: implementasi validate");
    }

    @Override
    public void executeCmd() {
        assert validate() : "PlayCardCommand tidak valid sebelum execute";
        // TODO: cardManager.playCard(player, card)
        // TODO: publish GameEvent DEV_CARD_PLAYED via GameEventBus
        throw new UnsupportedOperationException("TODO: implementasi execute");
    }

    @Override
    public void undoCmd() {
        // Kartu tidak bisa di-undo setelah efeknya diterapkan
        throw new UnsupportedOperationException("PlayCardCommand tidak mendukung undo");
    }
}
