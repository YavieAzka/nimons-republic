package bananarep.command;

import bananarep.interfaces.GameCommand;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.manager.BuildManager;
import bananarep.model.board.Path;
import bananarep.model.board.ResourceType;

/**
 * Command untuk membangun Pipa Transportasi (Road).
 */
public class BuildRoadCommand implements GameCommand {

    private final BuildManager buildManager;
    private final GameState gameState;
    private final Player player;
    private final Path path;
    private final boolean freeRoad;

    public BuildRoadCommand(BuildManager buildManager, GameState gameState, Player player, Path path, boolean freeRoad) {
        assert buildManager != null : "BuildManager tidak boleh null";
        assert gameState    != null : "GameState tidak boleh null";
        assert player       != null : "Player tidak boleh null";
        assert path         != null : "Path tidak boleh null";
        
        this.buildManager = buildManager;
        this.gameState = gameState;
        this.player = player;
        this.path = path;
        this.freeRoad = freeRoad;
    }

    @Override
    public void executeCmd() {
        buildManager.buildRoad(player, path, freeRoad);
    }

    @Override
    public void undoCmd() {
        // 1. Kosongkan path
        path.setRoad(null);
        
        // 2. Kurangi hitungan bangunan pemain
        player.decrementRoadCount();

        // 3. Kembalikan resource (Refund)
        if (!freeRoad) {
            // Player dapat kembali, Bank berkurang
            player.addResource(ResourceType.WOOD, 1);
            player.addResource(ResourceType.BRICK, 1);
            gameState.getBank().takeResource(ResourceType.WOOD, 1);
            gameState.getBank().takeResource(ResourceType.BRICK, 1);
        }
    }
}
