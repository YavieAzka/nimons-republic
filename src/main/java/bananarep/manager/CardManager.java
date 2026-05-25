package bananarep.manager;

import bananarep.context.CardContext;
import bananarep.context.PlayerContext;
import bananarep.context.TurnContext;
import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.model.card.Deck;
import bananarep.model.card.KnightCard;
import bananarep.model.card.VictoryPointCard;

import java.util.List;

/**
 * Mengelola semua hal terkait kartu temuan (ExperimentCard).
 *
 * Tanggung jawab:
 * 1. Draw kartu dari Deck dan tambahkan ke tangan pemain
 * 2. Validasi kapan kartu boleh dimainkan (aturan giliran)
 * 3. Eksekusi applyEffect() dan update state yang relevan
 * 4. Tracking kartu yang sudah dimainkan per giliran
 *
 * Dependency:
 * - CardContext  : deck, discard pile, jumlah knight dimainkan per pemain
 * - PlayerContext: tangan kartu setiap pemain
 * - TurnContext  : fase saat ini, flag cardPlayedThisTurn
 * - GameState    : diteruskan ke applyEffect() setiap kartu
 *
 * Selesaikan setelah:
 * - Orang 3 selesai HumanPlayer (agar tangan kartu bisa dimanipulasi)
 * - Deck dan semua card class selesai (Prioritas 2)
 */
public class CardManager {

    private final CardContext cardContext;
    private final PlayerContext playerContext;
    private final TurnContext turnContext;
    private final Deck deck;
    private final GameState gameState;

    public CardManager(CardContext cardContext,
                       PlayerContext playerContext,
                       TurnContext turnContext,
                       Deck deck,
                       GameState gameState) {
        this.cardContext = cardContext;
        this.playerContext = playerContext;
        this.turnContext = turnContext;
        this.deck = deck;
        this.gameState = gameState;
    }

    /**
     * Tarik satu kartu dari deck dan tambahkan ke tangan pemain.
     * Kartu yang baru dibeli tidak bisa langsung dimainkan di giliran yang sama.
     * @param player pemain yang membeli kartu
     * @return kartu yang ditarik, null jika deck kosong
     */
    public ExperimentCard drawCard(Player player) {
        assert player != null : "Player tidak boleh null";
        // TODO: cek deck tidak kosong
        // TODO: deck.draw()
        // TODO: tambahkan ke tangan player (HumanPlayer.addCard())
        // TODO: tandai kartu sebagai boughtThisTurn = true
        throw new UnsupportedOperationException("TODO: implementasi drawCard");
    }

    /**
     * Validasi apakah pemain boleh memainkan kartu ini sekarang.
     * Dipanggil PlayCardCommand.validate() sebelum execute.
     */
    public boolean canPlayCard(Player player, ExperimentCard card) {
        // TODO: cek card ada di tangan player
        // TODO: cek card bukan baru dibeli giliran ini
        // TODO: cek belum ada kartu non-VP dimainkan di giliran ini
        // TODO: cek fase == TradePhase
        throw new UnsupportedOperationException("TODO: implementasi canPlayCard");
    }

    /**
     * Eksekusi memainkan kartu — panggil applyEffect() lalu update state.
     * Dipanggil PlayCardCommand.execute() setelah validate() == true.
     */
    public void playCard(Player player, ExperimentCard card) {
        assert player != null && card != null : "Player dan card tidak boleh null";
        assert canPlayCard(player, card) : "Kartu tidak bisa dimainkan sekarang";
        // TODO: hapus kartu dari tangan player
        // TODO: card.applyEffect(gameState, player)
        // TODO: kalau KnightCard → increment knightCardsPlayed di CardContext
        // TODO: kalau KnightCard → RobberManager.handleKnightCard() (koordinasi Prioritas 3)
        // TODO: kalau bukan VictoryPointCard → set cardPlayedThisTurn = true di TurnContext
        // TODO: deck.discard(card)
        throw new UnsupportedOperationException("TODO: implementasi playCard");
    }

    /**
     * Reset flag kartu per giliran (boughtThisTurn, cardPlayedThisTurn).
     * Dipanggil TurnManager saat giliran berganti.
     */
    public void onTurnEnd() {
        // TODO: reset semua flag boughtThisTurn di tangan semua pemain
        // TODO: reset cardPlayedThisTurn di TurnContext
        throw new UnsupportedOperationException("TODO: implementasi onTurnEnd");
    }

    /**
     * Berapa knight yang sudah dimainkan pemain ini sepanjang game.
     * Dipanggil ScoreManager untuk cek LargestArmy.
     */
    public int getKnightCount(Player player) {
        // TODO: ambil dari CardContext.knightCountPerPlayer
        throw new UnsupportedOperationException("TODO: implementasi getKnightCount");
    }

    /**
     * Kembalikan semua VictoryPointCard dari semua pemain (untuk revealed saat game over).
     * Dipanggil ScoreManager.revealAll().
     */
    public List<VictoryPointCard> getAllVictoryPointCards() {
        // TODO: iterasi playerContext.getAllPlayers()
        // TODO: filter tangan masing-masing untuk VictoryPointCard
        throw new UnsupportedOperationException("TODO: implementasi getAllVictoryPointCards");
    }
}
