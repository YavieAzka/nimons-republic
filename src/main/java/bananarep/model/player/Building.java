package bananarep.model.player;

import bananarep.interfaces.Player;

public abstract class Building {

    private final Player owner;

    public Building(Player owner) {
        assert owner != null : "owner tidak boleh null";
        this.owner = owner;
    }

    public Player getOwner() {
        return owner;
    }

    public abstract int getVictoryPoints();

    public abstract String getBuildingType();
}
