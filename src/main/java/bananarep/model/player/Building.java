package bananarep.model.player;

/**
 * Abstract base class for all buildings.
 */
public abstract class Building {
    private final PlayerColor ownerColor;

    public Building(PlayerColor ownerColor) {
        this.ownerColor = ownerColor;
    }

    public PlayerColor getOwnerColor() {
        return ownerColor;
    }

    public abstract int getVictoryPoints();
    public abstract String getBuildingType();
}
