package bananarep.phase;

import bananarep.context.TurnContext;
import bananarep.infra.GameEvent;
import bananarep.infra.GameEvent.EventType;
import bananarep.infra.GameEventBus;
import bananarep.infra.TimerService;
import bananarep.interfaces.TurnPhase;

/**
 * Fase kedua — pemain bebas berdagang dan membangun.
 * Timer 90 detik berjalan di fase ini.
 *
 * enter()   → mulai timer, aktifkan tombol trade/build di UI
 * execute() → tidak melakukan apa-apa secara aktif; semua aksi
 *             dilakukan oleh pemain via GameFacade (build, trade, play card).
 *             TurnManager akan memanggil exit() saat pemain tekan end turn
 *             atau timer habis.
 * exit()    → hentikan timer
 */
public class TradePhase implements TurnPhase {

    private final TurnContext turnContext;
    private final TimerService timerService;
    private final Runnable onTimerExpired; // callback → TurnManager.endTurn()
    private final GameEventBus bus = GameEventBus.getInstance();

    public TradePhase(TurnContext turnContext,
                      TimerService timerService,
                      Runnable onTimerExpired) {
        this.turnContext    = turnContext;
        this.timerService   = timerService;
        this.onTimerExpired = onTimerExpired;
    }

    @Override
    public void enter() {
        String playerName = turnContext.getCurrentPlayer().getName();
        // Mulai timer — saat habis, otomatis panggil onTimerExpired
        timerService.start(playerName, onTimerExpired);
        bus.publish(new GameEvent(EventType.TURN_STARTED, playerName,
                "Fase Trade/Build dimulai"));
    }

    @Override
    public void execute() {
        // Fase ini reaktif — aksi datang dari UI via GameFacade.
        // Tidak ada loop atau polling di sini.
    }

    @Override
    public void exit() {
        timerService.stop();
    }
}