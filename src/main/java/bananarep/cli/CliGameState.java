package bananarep.cli;

import bananarep.context.CardContext;
import bananarep.context.EconomyContext;
import bananarep.context.PlayerContext;
import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.model.card.Deck;

import java.util.List;

public class CliGameState implements GameState {

    private final PlayerContext playerContext;
    private final EconomyContext economyContext;
    private final CardContext cardContext;
    private final Deck deck;
    private final bananarep.model.board.Bank bank;

    private Player longestRoadHolder = null;
    private Player largestArmyHolder = null;

    public CliGameState(PlayerContext playerContext,
                        EconomyContext economyContext,
                        CardContext cardContext,
                        Deck deck) {
        this.playerContext  = playerContext;
        this.economyContext = economyContext;
        this.cardContext    = cardContext;
        this.deck           = deck;
        this.bank           = new bananarep.model.board.Bank(economyContext);
    }

    @Override
    public List<Player> getAllPlayers() {
        return playerContext.getAllPlayers();
    }

    @Override
    public bananarep.interfaces.Bank getBank() {
        return bank;
    }

    @Override
    public void logAction(String message) {
        System.out.println("  [LOG] " + message);
    }

    @Override
    public boolean isDeckEmpty() {
        return deck.isEmpty();
    }

    @Override
    public void drawDevelopmentCard(Player player) {
        ExperimentCard card = deck.draw();
        if (card != null) {
            player.addExperimentCardBoughtThisTurn(card);
            System.out.println("  [CARD] " + player.getName() + " mendapat: " + card.getCardName());
        }
    }

    @Override
    public Player getLongestRoadHolder() { return longestRoadHolder; }

    @Override
    public void setLongestRoadHolder(Player player) { this.longestRoadHolder = player; }

    @Override
    public Player getLargestArmyHolder() { return largestArmyHolder; }

    @Override
    public void setLargestArmyHolder(Player player) { this.largestArmyHolder = player; }
}
