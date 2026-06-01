package bananarep.infra;

import bananarep.infra.GameEvent.EventType;
import javafx.application.Platform;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Countdown timer 90 detik untuk fase Trade/Build.
 *
 * Berjalan di background thread — tidak memblokir UI thread.
 * Berkomunikasi ke UI via Platform.runLater() (JavaFX thread-safe).
 *
 * Saat timer habis, memanggil callback onExpired yang disediakan TurnManager.
 */
public class TimerService {

    public static final int TURN_DURATION_SECONDS = 90;

    private final GameEventBus bus = GameEventBus.getInstance();
    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "timer-thread");
                t.setDaemon(true); // mati otomatis saat aplikasi ditutup
                return t;
            });

    private ScheduledFuture<?> tickFuture;
    private AtomicInteger secondsLeft = new AtomicInteger(0);
    private String activePlayerName = "";
    private Runnable onExpired; // callback ke TurnManager.endTurn()

    // ---------------------------------------------------------------
    // API utama
    // ---------------------------------------------------------------

    /**
     * Mulai countdown untuk pemain aktif.
     * @param playerName  nama pemain aktif (untuk event)
     * @param onExpired   callback yang dipanggil saat timer habis (biasanya TurnManager::endTurn)
     */
    public void start(String playerName, Runnable onExpired) {
        stop(); // pastikan timer lama sudah berhenti
        this.activePlayerName = playerName;
        this.onExpired = onExpired;
        this.secondsLeft.set(TURN_DURATION_SECONDS);

        tickFuture = scheduler.scheduleAtFixedRate(this::tick, 0, 1, TimeUnit.SECONDS);
    }

    /**
     * Mulai countdown custom
     * @param playerName  nama pemain aktif (untuk event)
     * @param seconds     waktu awal
     * @param onExpired   callback yang dipanggil saat timer habi
     */
    public void start(String playerName, int seconds, Runnable onExpired) {
        stop();
        this.activePlayerName = playerName;
        this.onExpired = onExpired;
        this.secondsLeft.set(seconds);

        tickFuture = scheduler.scheduleAtFixedRate(this::tick, 1, 1, TimeUnit.SECONDS);
    }

    /** Hentikan timer (dipanggil saat pemain end turn sebelum waktu habis). */
    public void stop() {
        if (tickFuture != null && !tickFuture.isCancelled()) {
            tickFuture.cancel(false);
            tickFuture = null;
        }
    }

    /** Hentikan semua — dipanggil saat game selesai. */
    public void shutdown() {
        stop();
        scheduler.shutdownNow();
    }

    public int getSecondsLeft() { return secondsLeft.get(); }
    public boolean isRunning() { return tickFuture != null && !tickFuture.isCancelled(); }

    // ---------------------------------------------------------------
    // Internal tick — dipanggil setiap detik di background thread
    // ---------------------------------------------------------------

    private void tick() {
        int remaining = secondsLeft.decrementAndGet();

        // Kirim TIMER_TICK ke UI via Platform.runLater agar thread-safe
        Platform.runLater(() ->
            bus.publish(new GameEvent(EventType.TIMER_TICK, activePlayerName, remaining))
        );

        if (remaining <= 0) {
            stop();
            // Panggil onExpired di UI thread agar TurnManager bisa update state JavaFX
            Platform.runLater(() -> {
                bus.publish(new GameEvent(EventType.TIMER_EXPIRED, activePlayerName, 0));
                if (onExpired != null) onExpired.run();
            });
        }
    }
}