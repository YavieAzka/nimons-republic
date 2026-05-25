package bananarep.model.player;

import bananarep.interfaces.Player;

public class Building {
    protected Player owner;
    protected int victoryPoints;
    //TODO: Implements building, ini biar board bisa dicompile, bisa disesuain lagi
    public Player getOwner(){
        return this.owner;
    }   

    public int getVictoryPoints(){
        return this.victoryPoints;
    }

}
