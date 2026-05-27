package bananarep.command;

import bananarep.interfaces.GameCommand;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.manager.BuildManager;
import bananarep.model.board.Intersection;
import bananarep.model.board.ResourceType;
import bananarep.model.player.Building;

/**
 * Command untuk mengupgrade Pos Pantau menjadi Laboratorium.
 */
public class UpgradeToLabCommand implements GameCommand {

    private final BuildManager buildManager;
    private final GameState gameState;
    private final Player player;
    private final Intersection intersection;
    private Building oldBuilding;

    public UpgradeToLabCommand(BuildManager buildManager, GameState gameState, Player player, Intersection intersection) {
        assert buildManager != null : "BuildManager tidak boleh null";
        assert gameState    != null : "GameState tidak boleh null";
        assert player       != null : "Player tidak boleh null";
        assert intersection != null : "Intersection tidak boleh null";

        this.buildManager = buildManager;
        this.gameState = gameState;
        this.player = player;
        this.intersection = intersection;
    }

    @Override
    public void executeCmd() {
        // Simpan bangunan lama (Watchtower) untuk undo
        this.oldBuilding = intersection.getBuilding();
        buildManager.buildCity(player, intersection);
    }

    @Override
    public void undoCmd() {
        // 1. Kembalikan ke bangunan lama (Watchtower)
        intersection.setBuilding(oldBuilding);
        
        // 2. Koreksi hitungan bangunan pemain
        player.incrementSettlementCount(); // Watchtower kembali
        player.decrementCityCount();       // Lab ditarik

        // 3. Kembalikan resource (Refund)
        player.addResource(ResourceType.ORE, 3);
        player.addResource(ResourceType.WHEAT, 2);
        
        gameState.getBank().takeResource(ResourceType.ORE, 3);
        gameState.getBank().takeResource(ResourceType.WHEAT, 2);
    }
}
