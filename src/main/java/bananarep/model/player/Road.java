package bananarep.model.player;

import bananarep.interfaces.Player;

/**
 * Pipa Transportasi milik pemain.
 * Ditempatkan di Path, 0 VP, max 15 per pemain.
 * pathId dipakai ScoreManager untuk DFS Longest Road.
 */
public class Road extends Building {

    private final int pathId;

    public Road(Player owner, int pathId) {
        super(owner);
        assert pathId >= 0 : "pathId tidak valid: " + pathId;
        this.pathId = pathId;
    }

    public int getPathId() {
        return pathId;
    }

    @Override
    public int getVictoryPoints() {
        return 0;
    }

    @Override
    public String getBuildingType() {
        return "ROAD";
    }

    @Override
    public String toString() {
        return "Road{owner=" + getOwner().getName() + ", pathId=" + pathId + "}";
    }
}