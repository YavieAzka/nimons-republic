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
import bananarep.model.player.HumanPlayer;
import bananarep.phase.TradePhase;

import java.util.ArrayList;
import java.util.List;

// Mengelola semua hal terkait kartu temuan (ExperimentCard).
public class CardManager {

    private final CardContext cardContext;
    private final PlayerContext playerContext;
    private final TurnContext turnContext;
    private final Deck deck;
    private final GameState gameState;

    // Flag per giliran — apakah sudah ada kartu non-VP yang dimainkan
    private boolean cardPlayedThisTurn = false;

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

    // Tarik satu kartu dari deck dan tambahkan ke tangan pemain.
    public ExperimentCard drawCard(Player player) {
        assert player != null : "Player tidak boleh null";

        if (deck.isEmpty())
            return null;

        ExperimentCard card = deck.draw();
        if (card == null)
            return null;

        if (player instanceof HumanPlayer) {
            ((HumanPlayer) player).addExperimentCardBoughtThisTurn(card);
        }
        return card;
    }

    // Validasi apakah pemain boleh memainkan kartu ini sekarang.
    public boolean canPlayCard(Player player, ExperimentCard card) {
        if (player == null || card == null)
            return false;

        // Cek fase — harus TradePhase
        if (!(turnContext.getCurrentPhase() instanceof TradePhase))
            return false;

        // Cek kartu ada di tangan player
        if (!(player instanceof HumanPlayer))
            return false;
        HumanPlayer hp = (HumanPlayer) player;
        if (!hp.getExperimentCardsInHand().contains(card))
            return false;

        // Cek kartu bukan baru dibeli giliran ini
        if (hp.isBoughtThisTurn(card))
            return false;

        // Cek belum ada kartu non-VP dimainkan di giliran ini
        if (cardPlayedThisTurn && !(card instanceof VictoryPointCard))
            return false;

        return true;
    }

    // Eksekusi memainkan kartu.
    public void playCard(Player player, ExperimentCard card) {
        assert player != null && card != null : "Player dan card tidak boleh null";
        assert canPlayCard(player, card) : "Kartu tidak bisa dimainkan sekarang";

        HumanPlayer hp = (HumanPlayer) player;

        // Hapus dari tangan
        hp.removeExperimentCard(card);

        // Eksekusi efek kartu
        card.applyEffect(gameState, player);

        // Kalau KnightCard — increment knight count di player
        if (card instanceof KnightCard) {
            player.playKnightCard();
        }

        // Set flag kalau bukan VictoryPointCard
        if (!(card instanceof VictoryPointCard)) {
            cardPlayedThisTurn = true;
        }

        // Masukkan ke discard pile
        deck.discard(card);
    }

    public void onTurnEnd() {
        cardPlayedThisTurn = false;
        // Reset boughtThisTurn flag semua pemain
        for (Player p : playerContext.getAllPlayers()) {
            if (p instanceof HumanPlayer) {
                ((HumanPlayer) p).clearBoughtThisTurnFlags();
            }
        }
    }

    public int getKnightCount(Player player) {
        assert player != null : "Player tidak boleh null";
        return player.getKnightCardsPlayed();
    }

    public List<VictoryPointCard> getAllVictoryPointCards() {
        List<VictoryPointCard> result = new ArrayList<>();
        for (Player p : playerContext.getAllPlayers()) {
            if (!(p instanceof HumanPlayer))
                continue;
            for (ExperimentCard card : ((HumanPlayer) p).getExperimentCardsInHand()) {
                if (card instanceof VictoryPointCard) {
                    result.add((VictoryPointCard) card);
                }
            }
        }
        return result;
    }

    public boolean isCardPlayedThisTurn() {
        return cardPlayedThisTurn;
    }
}