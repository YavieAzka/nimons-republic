package bananarep.interfaces;

import java.util.List;
import bananarep.model.board.ResourceType;
import bananarep.context.TurnContext;
import java.util.Map;
import java.util.Collections;
import bananarep.interfaces.ExperimentCard;

public interface GameState {

    List<Player> getAllPlayers();
    Bank getBank();

    // --- State Queries ---
    boolean isDeckEmpty();
    Player getLongestRoadHolder();
    Player getLargestArmyHolder();
    boolean isSetupPhase();
    TurnContext getTurnContext();
    
    default boolean isDebugFreeBuild() { return false; }
    default void setDebugFreeBuild(boolean debug) {}
    
    default int getTotalVP(Player player) { return 0; }
    default boolean hasWon(Player player) { return false; }
    
    // --- Actions ---
    void logAction(String message);
    void drawDevelopmentCard(Player player);
    
    // Card
    default void playCard(Player player, ExperimentCard card) {}
    
    // Building Queries
    default boolean canBuildRoad(Player player) { return false; }
    default boolean canBuildSettlement(Player player) { return false; }
    default boolean canBuildCity(Player player) { return false; }
    default boolean canBuyDevelopmentCard(Player player) { return false; }
    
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
    boolean maritimeTrade(Player player, ResourceType giveType, int giveAmount, ResourceType receiveType, int receiveAmount);
    
    default int getBestPortRatio(Player player, ResourceType type) { return 4; }
    default boolean acceptPlayerTrade(Player offering, Player requested, Map<ResourceType, Integer> offerMap, Map<ResourceType, Integer> requestMap) { return false; }
    default List<Player> getEligibleTradeTargets(Player player, Map<ResourceType, Integer> requestMap) { return Collections.emptyList(); }
    default boolean canDoMaritimeTrade(Player player, ResourceType offerResource, ResourceType receiveResource) { return false; }
    
    // Setters for achievements
    void setLongestRoadHolder(Player player);
    void setLargestArmyHolder(Player player);
    
    default void recalculateLargestArmy() {}
}
