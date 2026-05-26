package bananarep.command;

import bananarep.interfaces.GameCommand;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.manager.BuildManager;
import bananarep.model.board.Intersection;
import bananarep.model.board.ResourceType;

/**
 * Command untuk membangun Pos Pantau (Watchtower/Settlement).
 */
public class BuildWatchtowerCommand implements GameCommand {

    private final BuildManager buildManager;
    private final GameState gameState;
    private final Player player;
    private final Intersection intersection;
    private final boolean setupPhase;

    public BuildWatchtowerCommand(BuildManager buildManager, GameState gameState, Player player, Intersection intersection, boolean setupPhase) {
        assert buildManager != null : "BuildManager tidak boleh null";
        assert gameState    != null : "GameState tidak boleh null";
        assert player       != null : "Player tidak boleh null";
        assert intersection != null : "Intersection tidak boleh null";

        this.buildManager = buildManager;
        this.gameState = gameState;
        this.player = player;
        this.intersection = intersection;
        this.setupPhase = setupPhase;
    }

    @Override
    public void executeCmd() {
        buildManager.buildSettlement(player, intersection, setupPhase);
    }

    @Override
    public void undoCmd() {
        // 1. Kosongkan intersection
        intersection.setBuilding(null);
        
        // 2. Kurangi hitungan bangunan pemain
        player.decrementSettlementCount();

        // 3. Kembalikan resource (Refund)
        if (!setupPhase) {
            player.addResource(ResourceType.WOOD, 1);
            player.addResource(ResourceType.BRICK, 1);
            player.addResource(ResourceType.BANANA, 1);
            player.addResource(ResourceType.WHEAT, 1);
            
            gameState.getBank().takeResource(ResourceType.WOOD, 1);
            gameState.getBank().takeResource(ResourceType.BRICK, 1);
            gameState.getBank().takeResource(ResourceType.BANANA, 1);
            gameState.getBank().takeResource(ResourceType.WHEAT, 1);
        }
    }
}
