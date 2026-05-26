package bananarep.interfaces;
import bananarep.model.board.ResourceType;
import bananarep.model.player.PlayerColor;

public interface Player {
    // Identitas
    String getName();
    PlayerColor getColor();
    // Hitung bangunan
    int getRoadCount();
    int getSettlementCount();
    int getCityCount();
    void incrementRoadCount();
    void incrementSettlementCount();
    void decrementSettlementCount();  // saat upgrade ke Lab
    void incrementCityCount();

    // Sumber daya
    int getResourceCount(ResourceType type);
    void removeResource(ResourceType type, int amount);
    void addResource(ResourceType type, int amount);   // dipakai ProductionManager

    // Longest Road
    int getLongestRoadLength();
    void setLongestRoadLength(int length);
    boolean hasLongestRoad();
    void setHasLongestRoad(boolean has);
}