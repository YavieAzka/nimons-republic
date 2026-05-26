package bananarep.model.player;
 
import bananarep.interfaces.Player;

public class Watchtower extends Building {
 
    public Watchtower(Player owner) {
        super(owner);
    }
 
    @Override
    public int getVictoryPoints() {
        return 1;
    }
 
    @Override
    public int getProductionMultiplier() {
        return 1;
    }
 
    @Override
    public String getBuildingName() {
        return "Pos Pantau";
    }
 
    @Override
    public boolean isUpgradeable() {
        return true;
    }
}