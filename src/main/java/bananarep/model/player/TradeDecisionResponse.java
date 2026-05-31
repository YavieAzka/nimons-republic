package bananarep.model.player;

import java.util.Map;

import bananarep.model.board.ResourceType;

/**
 * Encapsulates trade response (sort of).
 */
public class TradeDecisionResponse {

    public enum Decision {
        ACCEPT,
        REJECT,
        COUNTER
    }

    private final Decision decision;
    private final Map<ResourceType, Integer> counterOfferMap;
    private final Map<ResourceType, Integer> counterRequestMap;

    public TradeDecisionResponse(Decision decision, 
                                 Map<ResourceType, Integer> counterOfferMap, 
                                 Map<ResourceType, Integer> counterRequestMap){
        this.decision = decision;
        this.counterOfferMap = counterOfferMap;
        this.counterRequestMap = counterRequestMap;
    }

    public Decision getDecision() { return decision; }

    public Map<ResourceType, Integer> getCounterOfferMap() { return counterOfferMap; }

    public Map<ResourceType, Integer> getCounterRequestMap() { return counterRequestMap; }
}
