package bananarep.model.player;


public abstract class Building {

    private final PlayerColor ownerColor;

    public Building(PlayerColor ownerColor) {
        assert ownerColor != null : "ownerColor tidak boleh null";
        this.ownerColor = ownerColor;
    }

    public PlayerColor getOwnerColor() {
        return ownerColor;
    }

    public abstract int getVictoryPoints();
    public abstract String getBuildingType();
}