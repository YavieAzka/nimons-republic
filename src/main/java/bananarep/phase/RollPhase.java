package bananarep.phase;

import bananarep.context.TurnContext;
import bananarep.infra.DiceService;
import bananarep.infra.GameEvent;
import bananarep.infra.GameEvent.EventType;
import bananarep.infra.GameEventBus;
import bananarep.interfaces.TurnPhase;

/**
 * Fase pertama dalam satu giliran — pemain harus lempar dadu.
 *
 * enter()   → notifikasi UI bahwa giliran dimulai, aktifkan tombol roll
 * execute() → eksekusi lemparan dadu, publish hasil ke event bus
 *             TurnManager kemudian membaca hasilnya dan memutuskan:
 *             - bukan 7 → panggil ProductionManager, transisi ke TradePhase
 *             - 7       → aktifkan RobberManager (discard + move), transisi ke TradePhase setelahnya
 * exit()    → nonaktifkan tombol roll
 */
public class RollPhase implements TurnPhase {

    private final TurnContext turnContext;
    private final DiceService diceService;
    private final GameEventBus bus = GameEventBus.getInstance();

    // Hasil dadu disimpan agar TurnManager bisa membacanya setelah execute()
    private int lastRollTotal = 0;
    private boolean rolled = false;

    public RollPhase(TurnContext turnContext, DiceService diceService) {
        this.turnContext = turnContext;
        this.diceService = diceService;
    }

    @Override
    public void enter() {
        rolled = false;
        lastRollTotal = 0;
        String playerName = turnContext.getCurrentPlayer().getName();
        bus.publish(new GameEvent(EventType.TURN_STARTED, playerName,
                "Giliran " + playerName + " — lempar dadu"));
    }

    @Override
    public void execute() {
        if (rolled) return; // idempoten — satu giliran hanya boleh roll sekali

        lastRollTotal = diceService.roll();
        rolled = true;

        String playerName = turnContext.getCurrentPlayer().getName();

        if (lastRollTotal == 7) {
            bus.publish(new GameEvent(EventType.DICE_SEVEN_ROLLED, playerName, lastRollTotal));
        } else {
            bus.publish(new GameEvent(EventType.DICE_ROLLED, playerName, lastRollTotal));
        }
    }

    @Override
    public void exit() {
        // Tidak ada cleanup khusus — UI update via event
    }

    // ---------------------------------------------------------------
    // Getter untuk TurnManager
    // ---------------------------------------------------------------

    public int getLastRollTotal() { return lastRollTotal; }
    public boolean hasRolled() { return rolled; }
}