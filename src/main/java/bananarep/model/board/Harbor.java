package bananarep.model.board;

public class Harbor {
    private final ResourceType resourceType;
    private final int tradeRatio;
    private final int intersectionIdA;
    private final int intersectionIdB;

    public Harbor(ResourceType resourceType, int tradeRatio, 
                  int intersectionIdA, int intersectionIdB) {
        this.resourceType = resourceType;
        this.tradeRatio = tradeRatio;
        this.intersectionIdA = intersectionIdA;
        this.intersectionIdB = intersectionIdB;
    }

    public ResourceType getResourceType() { return resourceType; }
    public int getTradeRatio() { return tradeRatio; }
    public int getIntersectionIdA() { return intersectionIdA; }
    public int getIntersectionIdB() { return intersectionIdB; }

    public boolean isGeneral() { return tradeRatio == 3; }
}