import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameCommand;
import bananarep.interfaces.Player;
import bananarep.manager.BuildManager;

public class BuyCardCommand implements GameCommand {
    private final Player player;
    private final BuildManager buildManager;

    public BuyCardCommand(Player player, BuildManager buildManager) {
        this.player = player;
        this.buildManager = buildManager;
    }

    @Override
    public void executeCmd() {
        buildManager.buyDevelopmentCard(player);
    }

    @Override
    public void undoCmd() {
        throw new UnsupportedOperationException("Pembelian kartu temuan tidak dapat dibatalkan");
    }
}