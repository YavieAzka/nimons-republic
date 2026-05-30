package bananarep.interfaces;

import java.util.List;
import bananarep.model.board.ResourceType;
import bananarep.context.TurnContext;
import java.util.Map;

public interface GameState {

    List<Player> getAllPlayers();
    Bank getBank();

    // --- State Queries ---
    boolean isDeckEmpty();
    Player getLongestRoadHolder();
    Player getLargestArmyHolder();
    boolean isSetupPhase();
    TurnContext getTurnContext();
    
    // --- Actions ---
    void logAction(String message);
    void drawDevelopmentCard(Player player);
    
    // Building
    void buildRoad(Player player, String pathId);
    void buildSettlement(Player player, String intersectionId);
    void buildCity(Player player, String intersectionId);
    void buyDevelopmentCard(Player player);
    
    // Robber
    void moveRobber(Player player, String targetHexId);
    void stealResource(Player thief, Player victim);
    
    // Turn Management
    void endTurn(Player player);
    
    // Trade
    void maritimeTrade(Player player, ResourceType giveType, int giveAmount, ResourceType receiveType, int receiveAmount);
    
    // Setters for achievements
    void setLongestRoadHolder(Player player);
    void setLargestArmyHolder(Player player);
}