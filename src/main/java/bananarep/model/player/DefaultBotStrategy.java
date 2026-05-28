package bananarep.model.player;

import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.interfaces.PlayerStrategy;

/**
 * Strategi bot bawaan — fallback kalau tidak ada plugin .jar yang diload.
 * Bot pasif: tidak melakukan aksi, langsung end turn.
 *
 * Berguna juga sebagai contoh implementasi PlayerStrategy untuk demo/testing.
 */
public class DefaultBotStrategy implements PlayerStrategy {

    @Override
    public void takeTurn(GameState state, Player player) {
        // Pasif — tidak melakukan apa-apa, GameEngine otomatis end turn
    }

    @Override
    public String getStrategyName() {
        return "Default Bot (Passive)";
    }
}