package bananarep.model.player;

import bananarep.interfaces.Player;


public class Laboratory extends Building {

    public Laboratory(Player owner) {
        super(owner);
    }

    @Override
    public int getVictoryPoints() {
        return 2;
    }

    @Override
    public int getProductionMultiplier() {
        return 2;
    }

    @Override
    public String getBuildingName() {
        return "Laboratorium";
    }

    @Override
    public boolean isUpgradeable() {
        return false; 
    }
}