package bananarep.model.player;

import bananarep.interfaces.Player;

/**
 * Laboratorium — upgrade dari Watchtower.
 * Bernilai 2 VP, max 4 per pemain, menghasilkan 2 resource per produksi.
 */
public class Laboratory extends Building {

    private final int intersectionId;
    private final Watchtower sourceWatchtower;

    public Laboratory(Player owner, Watchtower sourceWatchtower) {
        super(owner);
        assert sourceWatchtower != null : "sourceWatchtower tidak boleh null";
        this.sourceWatchtower = sourceWatchtower;
        this.intersectionId = sourceWatchtower.getIntersectionId();
    }

    public int getIntersectionId() {
        return intersectionId;
    }

    public Watchtower getSourceWatchtower() {
        return sourceWatchtower;
    }

    @Override
    public int getVictoryPoints() {
        return 2;
    }

    @Override
    public String getBuildingType() {
        return "LABORATORY";
    }

    @Override
    public String toString() {
        return "Laboratory{owner=" + getOwner().getName()
                + ", intersectionId=" + intersectionId + "}";
    }
}