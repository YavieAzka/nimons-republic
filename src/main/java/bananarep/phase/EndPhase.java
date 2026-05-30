package bananarep.phase;

import bananarep.context.TurnContext;
import bananarep.infra.GameEventBus;
import bananarep.interfaces.TurnPhase;

/**
 * Fase ketiga — akhir giliran.
 *
 * enter()   → tidak ada yang perlu dipersiapkan
 * execute() → cek kemenangan via ScoreManager (dipanggil TurnManager),
 *             lalu advance ke pemain berikutnya
 * exit()    → publish event TURN_ENDED
 *
 * Catatan: pengecekan kemenangan (ScoreManager) dilakukan di TurnManager
 * sebelum memanggil execute(), bukan di dalam EndPhase itu sendiri.
 * EndPhase hanya bertanggung jawab memajukan giliran.
 */
public class EndPhase implements TurnPhase {

    private final TurnContext turnContext;
    private final GameEventBus bus = GameEventBus.getInstance();

    public EndPhase(TurnContext turnContext) {
        this.turnContext = turnContext;
    }

    @Override
    public void enter() {
        // Tidak ada yang perlu dipersiapkan
    }

    @Override
    public void execute() {
        turnContext.advanceTurn();
    }

    @Override
    public void exit() {
        // Tidak ada cleanup
    }
}