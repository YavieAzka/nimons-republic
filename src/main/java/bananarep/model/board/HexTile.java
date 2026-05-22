package bananarep.model.board;


public class HexTile {
    private int id;
    private int numToken;
    private TerrainType terrain;
    private boolean hasRobber;

    public HexTile(int id, int numToken, TerrainType terrain, boolean hasRobber){
        this.id = id; this.numToken = numToken; this.terrain = terrain; this.hasRobber = hasRobber;
    }

    public int getId(){ return id;}

    public int getNumToken() {return numToken;}

    public TerrainType getTerrain() {return terrain;}

    public boolean getHasRobber() {return hasRobber;}

    public boolean isProducing(){
        return !hasRobber && terrain != TerrainType.DESERT;
    }

    public void setHasRobber(Boolean has){hasRobber = has;}

    public ResourceType produceResource(){
        switch (terrain) {
            case FOREST:   return ResourceType.WOOD;
            case HILL:     return ResourceType.BRICK;
            case FIELD:    return ResourceType.WHEAT;
            case MOUNTAIN: return ResourceType.ORE;
            case BANANAGARDEN: return ResourceType.BANANA;
            default:       return null;
        }
    }
}
