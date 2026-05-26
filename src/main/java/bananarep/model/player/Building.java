package bananarep.model.player;

import bananarep.interfaces.Player;
public abstract class Building {
 
    private final Player owner;
 
    protected Building(Player owner) {
        if (owner == null) throw new IllegalArgumentException("Owner tidak boleh null");
        this.owner = owner;
    }
 
    public Player getOwner() { return owner; }
 
    public abstract int getVictoryPoints();
 
    public abstract int getProductionMultiplier();
 
    public abstract String getBuildingName();
 
    public abstract boolean isUpgradeable();
 
    @Override
    public String toString() {
        return getBuildingName() + "{owner=" + owner.getName() + "}";
    }
}