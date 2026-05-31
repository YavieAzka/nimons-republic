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

    @Override
    public boolean isSetupPhase() {
        return false;
    }

    @Override
    public bananarep.context.TurnContext getTurnContext() {
        return null;
    }

    // --- Action Methods ---

    @Override
    public void buildRoad(Player player, String pathId) {
        System.out.println("  [CLI] " + player.getName() + " builds road at " + pathId);
    }

    @Override
    public void buildSettlement(Player player, String intersectionId) {
        System.out.println("  [CLI] " + player.getName() + " builds settlement at " + intersectionId);
    }

    @Override
    public void buildCity(Player player, String intersectionId) {
        System.out.println("  [CLI] " + player.getName() + " builds city at " + intersectionId);
    }

    @Override
    public void buyDevelopmentCard(Player player) {
        System.out.println("  [CLI] " + player.getName() + " buys development card");
    }

    @Override
    public void moveRobber(Player player, String targetHexId) {
        System.out.println("  [CLI] " + player.getName() + " moves robber to " + targetHexId);
    }

    @Override
    public void stealResource(Player thief, Player victim) {
        System.out.println("  [CLI] " + thief.getName() + " steals from " + victim.getName());
    }

    @Override
    public void endTurn(Player player) {
        System.out.println("  [CLI] " + player.getName() + " ends turn");
    }

    @Override
    public boolean maritimeTrade(Player player, bananarep.model.board.ResourceType giveType, int giveAmount, 
                             bananarep.model.board.ResourceType receiveType, int receiveAmount) {
        System.out.println("  [CLI] " + player.getName() + " maritime trade: " + giveAmount + " " + giveType + " for " + receiveAmount + " " + receiveType);
        return true;
    }
}
