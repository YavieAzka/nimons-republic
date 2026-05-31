package bananarep.context;

import bananarep.interfaces.Player;
import bananarep.interfaces.TurnPhase;
import java.util.List;

public class TurnContext {
    private List<Player> turnOrder;
    private int currentPlayerIndex;
    private TurnPhase currentPhase;
    private boolean isSetupPhase;
    private int freeRoadsRemaining = 0;
    private boolean debugFreeBuild = false;

    public TurnContext(List<Player> turnOrder) {
        this.turnOrder = turnOrder;
        this.currentPlayerIndex = 0;
        this.isSetupPhase = true;
    }

    public Player getCurrentPlayer() {
        return turnOrder.get(currentPlayerIndex);
    }

    public List<Player> getTurnOrder() {
        return turnOrder;
    }

    public TurnPhase getCurrentPhase() {
        return currentPhase;
    }

    public boolean isSetupPhase() {
        return isSetupPhase;
    }

    public void setCurrentPhase(TurnPhase phase) {
        this.currentPhase = phase;
    }

    public void setSetupPhase(boolean setupPhase) {
        this.isSetupPhase = setupPhase;
    }

    public void advanceTurn() {
        currentPlayerIndex = (currentPlayerIndex + 1) % turnOrder.size();
    }

    public int getCurrentPlayerIndex() {
        return currentPlayerIndex;
    }

    public void setCurrentPlayerIndex(int index) {
        this.currentPlayerIndex = index;
    }

    public int getFreeRoadsRemaining() {
        return freeRoadsRemaining;
    }

    public void setFreeRoadsRemaining(int n) {
        this.freeRoadsRemaining = n;
    }

    public void consumeFreeRoad() {
        if (freeRoadsRemaining > 0)
            freeRoadsRemaining--;
    }

    public void resetFreeRoads() {
        this.freeRoadsRemaining = 0;
    }

    public boolean isDebugFreeBuild() {
        return debugFreeBuild;
    }

    public void setDebugFreeBuild(boolean debugFreeBuild) {
        this.debugFreeBuild = debugFreeBuild;
    }
}
