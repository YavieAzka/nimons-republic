package bananarep.plugin;

import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.interfaces.PlayerStrategy;
import bananarep.model.board.ResourceType;

/**
 * A simple bot strategy for testing the automated plugin system.
 * It attempts to build a road if it has the resources.
 */
public class TestBotStrategy implements PlayerStrategy {

    @Override
    public void takeTurn(GameState state, Player player) {
        System.out.println("[TestBot] " + player.getName() + " is taking its automated turn!");
        
        // Simple logic: if has wood and brick, try to build a road at path 0 (just for testing)
        if (player.getResourceCount(ResourceType.WOOD) >= 1 && player.getResourceCount(ResourceType.BRICK) >= 1) {
            System.out.println("[TestBot] " + player.getName() + " has resources for a road. Attempting to build at path 0...");
            try {
                state.buildRoad(player, "0");
            } catch (Exception e) {
                System.err.println("[TestBot] Build road failed: " + e.getMessage());
            }
        } else {
            System.out.println("[TestBot] " + player.getName() + " does not have enough resources to build anything.");
        }
    }

    @Override
    public String getStrategyName() {
        return "Test Automation Bot (Active)";
    }
}
