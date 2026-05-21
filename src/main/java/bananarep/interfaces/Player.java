package bananarep.interfaces;
import bananarep.model.board.ResourceType;
public interface  Player {
    public String getName();
    public String getColor();
    public int getResourceCount(ResourceType type);
    public void addResource(ResourceType type, int amount);
    public void removeResource(ResourceType type, int amount);

}
