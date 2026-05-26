package bananarep.command;

import bananarep.interfaces.GameCommand;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.manager.BuildManager;

/**
 * Command untuk membeli Kartu Temuan Dr. Neroifa.
 */
public class BuyCardCommand implements GameCommand {

    private final BuildManager buildManager;
    private final GameState gameState;
    private final Player player;

    public BuyCardCommand(BuildManager buildManager, GameState gameState, Player player) {
        assert buildManager != null : "BuildManager tidak boleh null";
        assert gameState    != null : "GameState tidak boleh null";
        assert player       != null : "Player tidak boleh null";

        this.buildManager = buildManager;
        this.gameState = gameState;
        this.player = player;
    }

    @Override
    public void executeCmd() {
        buildManager.buyDevelopmentCard(player);
    }

    @Override
    public void undoCmd() {
        // Kartu temuan yang sudah ditarik dari deck tidak bisa dikembalikan 
        // karena akan merusak urutan deck yang bersifat acak dan state kartu pemain.
        throw new UnsupportedOperationException("Pembelian Kartu Temuan tidak dapat dibatalkan (undo).");
    }
}
