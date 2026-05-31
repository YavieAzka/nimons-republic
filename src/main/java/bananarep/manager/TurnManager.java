package bananarep.manager;

import bananarep.context.TurnContext;
import bananarep.infra.DiceService;
import bananarep.infra.GameEventBus;
import bananarep.infra.TimerService;
import bananarep.interfaces.Player;
import bananarep.phase.EndPhase;
import bananarep.phase.RollPhase;
import bananarep.phase.SetupPhase;
import bananarep.phase.TradePhase;

/**
 * Penggerak utama alur giliran permainan.
 *
 * TurnManager adalah satu-satunya kelas yang tahu urutan fase:
 * SetupPhase → (game normal) → RollPhase → TradePhase → EndPhase → RollPhase →
 * ...
 *
 * Ia menerima perintah dari GameFacade dan mendelegasikan ke fase yang aktif.
 * Ia juga bereaksi terhadap hasil dadu (melalui RollPhase) untuk memutuskan
 * apakah ProductionManager atau RobberManager yang dipanggil.
 *
 * Dependency ke ProductionManager dan RobberManager diinjeksikan sebagai
 * Runnable agar TurnManager tidak tightly coupled ke implementasi mereka
 * (yang dikerjakan oleh orang yang sama / orang lain).
 */
public class TurnManager {

    private final TurnContext turnContext;
    private final DiceService diceService;
    private final TimerService timerService;
    private final GameEventBus bus = GameEventBus.getInstance();

    // Fase-fase yang diinstansiasi sekali dan dipakai ulang
    private final SetupPhase setupPhase;
    private RollPhase rollPhase; // dibuat ulang tiap giliran agar state (rolled) reset
    private TradePhase tradePhase;
    private EndPhase endPhase;

    // Callback ke Manager lain — diinjeksikan agar tidak tight coupling
    // Dipanggil setelah dadu dilempar (bukan 7)
    private Runnable onProduction;
    // Dipanggil saat dadu = 7
    private Runnable onRobberActivated;
    // Dipanggil saat EndPhase untuk cek kemenangan
    private Runnable onCheckVictory;

    public TurnManager(TurnContext turnContext,
            DiceService diceService,
            TimerService timerService) {
        this.turnContext = turnContext;
        this.diceService = diceService;
        this.timerService = timerService;

        this.setupPhase = new SetupPhase(turnContext, diceService);
        this.endPhase = new EndPhase(turnContext);
    }

    // ---------------------------------------------------------------
    // Injeksi callback ke Manager lain
    // ---------------------------------------------------------------

    public void setOnProduction(Runnable onProduction) {
        this.onProduction = onProduction;
    }

    public void setOnRobberActivated(Runnable onRobberActivated) {
        this.onRobberActivated = onRobberActivated;
    }

    public void setOnCheckVictory(Runnable onCheckVictory) {
        this.onCheckVictory = onCheckVictory;
    }

    // ---------------------------------------------------------------
    // Inisiasi game
    // ---------------------------------------------------------------

    /**
     * Memulai game — masuk ke SetupPhase.
     * Dipanggil oleh GameFacade setelah semua pemain siap (dari LobbyController).
     */
    public void startGame() {
        turnContext.setSetupPhase(true);
        setupPhase.enter();
        turnContext.setCurrentPhase(setupPhase);
    }

    /**
     * Dipanggil TurnManager sendiri (via SetupPhase.exit()) atau GameFacade
     * setelah setup selesai untuk memulai giliran normal pertama.
     */
    public void startNormalPlay() {
        turnContext.setSetupPhase(false);
        beginNextTurn();
    }

    // ---------------------------------------------------------------
    // API utama — dipanggil dari GameFacade
    // ---------------------------------------------------------------

    /**
     * Eksekusi lemparan dadu untuk pemain aktif.
     * GameFacade memanggil ini setelah menerima input dari UI.
     */
    public void rollDice() {
        // 1. Cek apakah ini Setup Phase untuk penentuan urutan dadu
        if (turnContext.isSetupPhase()) {
            if (setupPhase.getCurrentStep() == SetupPhase.SetupStep.DETERMINE_ORDER) {
                setupPhase.handleSetupRoll();
            }
            return; // Hentikan eksekusi, biarkan SetupPhase yang mengurusnya
        }

        // 2. Jika bukan Setup Phase, pastikan kita di RollPhase normal
        if (!(turnContext.getCurrentPhase() instanceof RollPhase))
            return;

        rollPhase.execute();
        int total = rollPhase.getLastRollTotal();
        rollPhase.exit();

        if (total == 7) {
            if (onRobberActivated != null)
                onRobberActivated.run();
        } else {
            if (onProduction != null)
                onProduction.run();
        }

        transitionToTradePhase();
    }

    // ── Jalur Khusus untuk Setup Phase ──

    public void handleSetupBuildSettlement(String intersectionId) {
        if (turnContext.isSetupPhase() && setupPhase != null) {
            setupPhase.receiveSettlementPlacement(intersectionId);
        }
    }

    public void handleSetupBuildRoad(String pathId) {
        if (turnContext.isSetupPhase() && setupPhase != null) {
            setupPhase.receiveRoadPlacement(pathId);
            if (setupPhase.isDone()) {
                startNormalPlay();
            }
        }
    }

    /**
     * Pemain aktif mengakhiri gilirannya.
     * Dipanggil dari GameFacade saat tombol End Turn ditekan,
     * atau otomatis dari TimerService saat waktu habis.
     */
    public void endTurn() {
        if (turnContext.isSetupPhase())
            return;

        // Pastikan kita sedang di TradePhase sebelum end turn
        if (turnContext.getCurrentPhase() instanceof TradePhase) {
            tradePhase.exit();
        }

        // Cek kemenangan sebelum pindah giliran
        if (onCheckVictory != null)
            onCheckVictory.run();

        // Eksekusi EndPhase — advance ke pemain berikutnya
        endPhase.enter();
        endPhase.execute();
        endPhase.exit();

        // Mulai giliran berikutnya
        beginNextTurn();
    }

    /**
     * Diteruskan dari SetupPhase saat pemain memilih intersection.
     */
    public void receiveSetupSettlement(String intersectionId) {
        if (turnContext.isSetupPhase()) {
            setupPhase.receiveSettlementPlacement(intersectionId);
            if (setupPhase.isDone())
                startNormalPlay();
        }
    }

    /**
     * Diteruskan dari SetupPhase saat pemain memilih path.
     */
    public void receiveSetupRoad(String pathId) {
        if (turnContext.isSetupPhase()) {
            setupPhase.receiveRoadPlacement(pathId);
            if (setupPhase.isDone())
                startNormalPlay();
        }
    }

    // ---------------------------------------------------------------
    // Internal — transisi antar fase
    // ---------------------------------------------------------------

    private void beginNextTurn() {
        // Buat RollPhase baru agar state 'rolled' reset
        rollPhase = new RollPhase(turnContext, diceService);
        turnContext.setCurrentPhase(rollPhase);
        turnContext.resetFreeRoads();
        rollPhase.enter();
    }

    private void transitionToTradePhase() {
        // Buat TradePhase baru dengan callback end turn ke TurnManager
        tradePhase = new TradePhase(turnContext, timerService, this::endTurn);
        turnContext.setCurrentPhase(tradePhase);
        tradePhase.enter();
    }

    // ---------------------------------------------------------------
    // Getter untuk GameFacade / UI
    // ---------------------------------------------------------------

    public Player getCurrentPlayer() {
        return turnContext.getCurrentPlayer();
    }

    public boolean isSetupPhase() {
        return turnContext.isSetupPhase();
    }

    public SetupPhase getSetupPhase() {
        return setupPhase;
    }

    /** Apakah pemain aktif sudah roll dadu di giliran ini? */
    public boolean hasRolledThisTurn() {
        return rollPhase != null && rollPhase.hasRolled();
    }

    /**
     * Total hasil dadu terakhir — dipakai ProductionManager untuk tahu tile mana
     * yang berproduksi.
     */
    public int getLastDiceTotal() {
        return rollPhase != null ? rollPhase.getLastRollTotal() : 0;
    }

    public String getPendingSetupIntersectionId() {
        if (turnContext.isSetupPhase() && setupPhase != null) {
            return setupPhase.getPendingIntersectionId();
        }
        return null;
    }
}