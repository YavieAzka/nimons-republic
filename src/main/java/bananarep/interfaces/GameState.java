package bananarep.interfaces;

import java.util.List;    // interface → dari interfaces

public interface GameState {

    List<Player> getAllPlayers();
    Bank getBank();

    // --- Tambahan untuk BuildManager ---
    void logAction(String message);

    boolean isDeckEmpty();

    void drawDevelopmentCard(Player player);

    Player getLongestRoadHolder();

    void setLongestRoadHolder(Player player);

    Player getLargestArmyHolder();

    void setLargestArmyHolder(Player player);
    }