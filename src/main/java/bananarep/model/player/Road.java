package bananarep.model.player;
import bananarep.interfaces.Player;
public class Road {
 
    private final Player owner;
 
    public Road(Player owner) {
        if (owner == null) throw new IllegalArgumentException("Owner tidak boleh null");
        this.owner = owner;
    }
 
    public Player getOwner() { return owner; }
 
    @Override
    public String toString() {
        return "Road{owner=" + owner.getName() + "}";
    }
}