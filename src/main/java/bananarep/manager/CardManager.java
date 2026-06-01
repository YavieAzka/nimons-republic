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
import bananarep.phase.TradePhase;

import java.util.ArrayList;
import java.util.List;

public class CardManager {

    private final CardContext cardContext;
    private final PlayerContext playerContext;
    private final TurnContext turnContext;
    private final Deck deck;
    private final GameState gameState;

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

    public ExperimentCard drawCard(Player player) {
        if (player == null)
            throw new IllegalArgumentException("Player cannot be null");
        if (deck.isEmpty())
            return null;

        ExperimentCard card = deck.draw();
        if (card == null)
            return null;

        player.addExperimentCardBoughtThisTurn(card);
        gameState.logAction(player.getName() + " drew an Experiment Card.");
        return card;
    }

    public boolean canPlayCard(Player player, ExperimentCard card) {
        if (player == null || card == null)
            return false;

        // Harus di fase TradePhase
        if (!(turnContext.getCurrentPhase() instanceof TradePhase))
            return false;

        // Kartu harus ada di tangan
        if (!player.getExperimentCardsInHand().contains(card))
            return false;

        // Tidak boleh memainkan kartu yang baru dibeli giliran ini
        if (player.isBoughtThisTurn(card))
            return false;

        // Tidak boleh main 2 kartu non-VP dalam satu giliran
        if (cardPlayedThisTurn && !(card instanceof VictoryPointCard))
            return false;

        return true;
    }

    public void playCard(Player player, ExperimentCard card) {
        if (player == null || card == null)
            throw new IllegalArgumentException("Player dan card tidak boleh null");
        if (!canPlayCard(player, card))
            throw new IllegalStateException("Kartu tidak bisa dimainkan sekarang");

        // Hapus dari tangan — tidak perlu instanceof
        player.removeExperimentCard(card);

        // Eksekusi efek kartu
        card.applyEffect(gameState, player);

        // KnightCard: increment knight counter
        if (card instanceof KnightCard) {
            player.playKnightCard();
            gameState.recalculateLargestArmy();
        }

        // Set flag kalau bukan VictoryPointCard
        if (!(card instanceof VictoryPointCard)) {
            cardPlayedThisTurn = true;
        }

        deck.discard(card);
    }

    public void onTurnEnd() {
        cardPlayedThisTurn = false;
        // Tidak perlu instanceof — method ada di interface
        for (Player p : playerContext.getAllPlayers()) {
            p.clearBoughtThisTurnFlags();
        }
    }

    public int getKnightCount(Player player) {
        if (player == null)
            throw new IllegalArgumentException("Player cannot be null");
        return player.getKnightCardsPlayed();
    }

    public List<VictoryPointCard> getAllVictoryPointCards() {
        List<VictoryPointCard> result = new ArrayList<>();
        for (Player p : playerContext.getAllPlayers()) {
            // Tidak perlu instanceof — method ada di interface
            for (ExperimentCard card : p.getExperimentCardsInHand()) {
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

    public boolean canBuyCard(Player player) {
        if (player == null)
            return false;
        return deck != null && !deck.isEmpty()
                && player.getResourceCount(bananarep.model.board.ResourceType.ORE) >= 1
                && player.getResourceCount(bananarep.model.board.ResourceType.WHEAT) >= 1
                && player.getResourceCount(bananarep.model.board.ResourceType.BANANA) >= 1;
    }
}