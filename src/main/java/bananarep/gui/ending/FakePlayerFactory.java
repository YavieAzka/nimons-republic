package bananarep.gui.ending;

import java.util.ArrayList;
import java.util.List;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.Player;
import bananarep.model.board.ResourceType;
import bananarep.model.player.PlayerColor;

/**
 * Provides fake Player data so EndingScreen can be previewed
 * without a real game session.
 */
public class FakePlayerFactory {

    public static List<Player> build() {
        List<Player> players = new ArrayList<>();
        players.add(fake("DandelionKing", PlayerColor.BLUE, 2, 2, true,  false, 2));
        players.add(fake("BananaLord",    PlayerColor.RED, 1, 3, false, true,  3));
        players.add(fake("TropiQueen",    PlayerColor.GREEN, 3, 1, false, false, 1));
        players.add(fake("CocoNutter",    PlayerColor.YELLOW, 0, 1, false, false, 2));
        return players;
    }

    private static Player fake(
        String name, PlayerColor color,
        int watchtowerCount, int labCount,
        boolean longestRoad, boolean largestArmy,
        int secret
    ) {
        return new Player() {
            @Override public String getName()             { return name; }
            @Override public PlayerColor getColor()       { return color; }
            @Override public PlayerColor getPlayerColor() { return color; }
            
            @Override public int getRoadCount()           { return 5; }
            @Override public int getSettlementCount()     { return watchtowerCount; }
            @Override public int getCityCount()           { return labCount; }
            
            @Override public void incrementRoadCount() {}
            @Override public void decrementRoadCount() {}
            @Override public void incrementSettlementCount() {}
            @Override public void decrementSettlementCount() {}
            @Override public void incrementCityCount() {}
            @Override public void decrementCityCount() {}
            
            @Override public int getResourceCount(ResourceType type) { return 0; }
            @Override public void removeResource(ResourceType type, int amount) {}
            @Override public void addResource(ResourceType type, int amount) {}
            @Override public int getTotalResourceCount() { return 0; }
            
            @Override public int getLongestRoadLength() { return 5; }
            @Override public void setLongestRoadLength(int l) {}
            @Override public boolean hasLongestRoad()     { return longestRoad; }
            @Override public void setHasLongestRoad(boolean b) {}
            
            @Override public int getKnightCardsPlayed()   { return 0; }
            @Override public void playKnightCard() {}
            @Override public boolean hasLargestArmy()     { return largestArmy; }
            @Override public void setHasLargestArmy(boolean b) {}
            
            @Override public int getBuildingVP()          { return watchtowerCount + labCount * 2; }
            @Override public int getWatchtowerVP()        { return watchtowerCount; }
            @Override public int getLaboratoryVP()        { return labCount * 2; }
            @Override public int getSecretVictoryPoints() { return secret; }
            @Override public void addSecretVP(int amount) {}
            
            @Override public List<ExperimentCard> getExperimentCardsInHand() { return new ArrayList<>(); }
            @Override public void addExperimentCardBoughtThisTurn(ExperimentCard card) {}
            @Override public boolean removeExperimentCard(ExperimentCard card) { return false; }
            @Override public boolean isBoughtThisTurn(ExperimentCard card) { return false; }
            @Override public void clearBoughtThisTurnFlags() {}
        };
    }
}
