package bananarep.model.player;

/**
 * Pipa Transportasi milik pemain.
 * Ditempatkan di Path, 0 VP, max 15 per pemain.
 * pathId dipakai ScoreManager untuk DFS Longest Road.
 */
public class Road extends Building {

    private final int pathId;

    public Road(PlayerColor ownerColor, int pathId) {
        super(ownerColor);
        assert pathId >= 0 : "pathId tidak valid: " + pathId;
        this.pathId = pathId;
    }

    public int getPathId() { return pathId; }

    @Override
    public int getVictoryPoints() { return 0; }

    @Override
    public String getBuildingType() { return "ROAD"; }

    @Override
    public String toString() {
        return "Road{owner=" + getOwnerColor() + ", pathId=" + pathId + "}";
    }
}