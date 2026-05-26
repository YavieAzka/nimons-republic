package bananarep.interfaces;
import bananarep.model.board.ResourceType;

public interface Bank {
    public boolean hasResource(ResourceType type, int amount);
    public void takeResource(ResourceType type, int amount);
    public void returnResource(ResourceType type, int amount);
    public int getStock(ResourceType type);
    
}
