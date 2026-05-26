package bananarep.model.player;

/**
 * Pos Pantau — bangunan dasar pemain.
 * Bernilai 1 VP, max 5 per pemain, bisa di-upgrade ke Laboratory.
 */
public class Watchtower extends Building {

    private final int intersectionId;
    private boolean upgraded = false;

    public Watchtower(PlayerColor ownerColor, int intersectionId) {
        super(ownerColor);
        assert intersectionId >= 0 : "intersectionId tidak valid";
        this.intersectionId = intersectionId;
    }

    public int getIntersectionId() { return intersectionId; }

    public void markUpgraded()  { this.upgraded = true; }
    public boolean isUpgraded() { return upgraded; }

    @Override
    public int getVictoryPoints() {
        return upgraded ? 0 : 1;
    }

    @Override
    public String getBuildingType() { return "WATCHTOWER"; }

    @Override
    public String toString() {
        return "Watchtower{owner=" + getOwnerColor()
                + ", intersectionId=" + intersectionId
                + ", upgraded=" + upgraded + "}";
    }
}