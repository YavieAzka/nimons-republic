package bananarep.command;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameCommand;
import bananarep.interfaces.Player;
import bananarep.manager.CardManager;

// Command untuk memainkan satu ExperimentCard dari tangan pemain.
public class PlayCardCommand implements GameCommand {

    private final Player player;
    private final ExperimentCard card;
    private final CardManager cardManager;

    public PlayCardCommand(Player player, ExperimentCard card, CardManager cardManager) {
        this.player = player;
        this.card = card;
        this.cardManager = cardManager;
    }

    public boolean validate() {
        return cardManager.canPlayCard(player, card);
    }

    @Override
    public void executeCmd() {
        assert validate() : "PlayCardCommand tidak valid sebelum execute";
        cardManager.playCard(player, card);
    }

    @Override
    public void undoCmd() {
        throw new UnsupportedOperationException("PlayCardCommand tidak mendukung undo");
    }
}