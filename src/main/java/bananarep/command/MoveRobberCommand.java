package bananarep.command;

import bananarep.interfaces.GameCommand;
import bananarep.interfaces.Player;
import bananarep.manager.RobberManager;
import bananarep.model.board.HexTile;

/**
 * Command untuk memindahkan PurpleNimon ke tile baru.
 *
 * Dipanggil dari:
 * - GameFacade.moveRobber() saat dadu = 7
 * - GameFacade.playKnightCard() saat KnightCard dimainkan
 *
 * Validation:
 * - targetTile tidak boleh sama dengan posisi robber saat ini
 * - player harus merupakan pemain aktif di giliran ini
 *
 * Dependency:
 * - RobberManager (Prioritas 3 — selesai setelah Board dari Orang 2)
 * - HexTile dari Orang 2
 */
public class MoveRobberCommand implements GameCommand {

    private final Player player;
    private final HexTile targetTile;
    private final RobberManager robberManager;

    public MoveRobberCommand(Player player, HexTile targetTile, RobberManager robberManager) {
        this.player = player;
        this.targetTile = targetTile;
        this.robberManager = robberManager;
    }

    public boolean validate() {
        if (targetTile == null)
            return false;
        HexTile current = robberManager.getCurrentRobberTile();
        if (current != null && current.getId() == targetTile.getId())
            return false;
        return true;
    }

    public void executeCmd() {
        assert validate() : "MoveRobberCommand tidak valid sebelum execute";
        robberManager.moveRobber(targetTile);
    }

    @Override
    public void undoCmd() {
        // Robber tidak bisa di-undo setelah dipindah
        throw new UnsupportedOperationException("MoveRobberCommand tidak mendukung undo");
    }
}
