package bananarep.phase;

import bananarep.context.TurnContext;
import bananarep.infra.DiceService;
import bananarep.infra.GameEvent;
import bananarep.infra.GameEvent.EventType;
import bananarep.infra.GameEventBus;
import bananarep.interfaces.Player;
import bananarep.interfaces.TurnPhase;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fase setup — inisiasi papan sebelum game normal dimulai.
 *
 * Alur:
 *  1. Tentukan urutan giliran: setiap pemain lempar dadu, tertinggi jadi pertama.
 *  2. Putaran pertama (clockwise): setiap pemain tempatkan 1 Watchtower + 1 Road.
 *  3. Putaran kedua (counter-clockwise): setiap pemain tempatkan 1 Watchtower + 1 Road,
 *     lalu terima sumber daya awal dari tile di sekitar Watchtower kedua.
 *
 * Setup menerima aksi pemain via receiveAction() yang dipanggil TurnManager
 * setelah UI mengirimkan event (pemain klik intersection/path di GameBoardController).
 */
public class SetupPhase implements TurnPhase {

    public enum SetupStep {
        DETERMINE_ORDER,        // lempar dadu untuk urutan
        ROUND1_PLACE_SETTLEMENT,
        ROUND1_PLACE_ROAD,
        ROUND2_PLACE_SETTLEMENT,
        ROUND2_PLACE_ROAD,
        DONE
    }

    private final TurnContext turnContext;
    private final DiceService diceService;
    private final GameEventBus bus = GameEventBus.getInstance();

    private SetupStep currentStep = SetupStep.DETERMINE_ORDER;

    // Urutan clockwise saat setup
    private List<Player> clockwiseOrder;
    private int setupPlayerIndex = 0;

    // Simpan hasil lemparan dadu tiap pemain untuk menentukan urutan
    private final Map<String, Integer> orderRolls = new HashMap<>();

    // Flag: menunggu input dari UI (intersection/path yang dipilih)
    private boolean waitingForInput = false;
    private String pendingIntersectionId = null;
    private String pendingPathId = null;

    public SetupPhase(TurnContext turnContext, DiceService diceService) {
        this.turnContext = turnContext;
        this.diceService = diceService;
    }

    // ---------------------------------------------------------------
    // TurnPhase contract
    // ---------------------------------------------------------------

    @Override
    public void enter() {
        currentStep = SetupStep.DETERMINE_ORDER;
        setupPlayerIndex = 0;
        orderRolls.clear();
        bus.publish(new GameEvent(EventType.TURN_STARTED, "SYSTEM",
                "Setup dimulai — menentukan urutan giliran"));
        // Langsung mulai lempar dadu untuk urutan
        determineOrder();
    }

    @Override
    public void execute() {
        // Dipanggil TurnManager setiap kali ada input baru dari UI
        // (via receiveSettlementPlacement / receiveRoadPlacement)
        // Tidak ada polling — state machine reaktif terhadap input
    }

    @Override
    public void exit() {
        turnContext.setSetupPhase(false);
        bus.publish(new GameEvent(EventType.TURN_STARTED, "SYSTEM",
                "Setup selesai — permainan normal dimulai"));
    }

    // ---------------------------------------------------------------
    // API untuk TurnManager — dipanggil setelah UI mengirim input
    // ---------------------------------------------------------------

    /**
     * Dipanggil TurnManager saat pemain memilih intersection untuk Watchtower.
     * TurnManager mendapat intersectionId dari GameEvent UI (SETTLEMENT_BUILT).
     */
    public void receiveSettlementPlacement(String intersectionId) {
        if (currentStep != SetupStep.ROUND1_PLACE_SETTLEMENT
                && currentStep != SetupStep.ROUND2_PLACE_SETTLEMENT) return;

        pendingIntersectionId = intersectionId;

        // Publish event agar BuildManager (Orang 3) bisa eksekusi penempatan
        Player current = getCurrentSetupPlayer();
        bus.publish(new GameEvent(EventType.SETTLEMENT_BUILT, current.getName(), intersectionId));

        // Maju ke langkah berikutnya: tempatkan road
        currentStep = (currentStep == SetupStep.ROUND1_PLACE_SETTLEMENT)
                ? SetupStep.ROUND1_PLACE_ROAD
                : SetupStep.ROUND2_PLACE_ROAD;

        bus.publish(new GameEvent(EventType.TURN_STARTED, current.getName(),
                "Sekarang tempatkan 1 Pipa Transportasi"));
    }

    /**
     * Dipanggil TurnManager saat pemain memilih path untuk Road.
     */
    public void receiveRoadPlacement(String pathId) {
        if (currentStep != SetupStep.ROUND1_PLACE_ROAD
                && currentStep != SetupStep.ROUND2_PLACE_ROAD) return;

        pendingPathId = pathId;

        Player current = getCurrentSetupPlayer();
        bus.publish(new GameEvent(EventType.ROAD_BUILT, current.getName(), pathId));

        if (currentStep == SetupStep.ROUND2_PLACE_ROAD) {
            // Putaran kedua: setelah road, pemain dapat sumber daya awal
            // ProductionManager (Orang 2) yang handle distribusi sumber daya awal
            bus.publish(new GameEvent(EventType.RESOURCE_PRODUCED, current.getName(),
                    "initial:" + pendingIntersectionId));
        }

        advanceSetupTurn();
    }

    // ---------------------------------------------------------------
    // Internal setup flow
    // ---------------------------------------------------------------

    /**
     * Setiap pemain lempar dadu satu kali. Hasil tertinggi → pemain pertama.
     * Jika seri, kedua pemain lempar ulang.
     */
    private void determineOrder() {
        List<Player> players = turnContext.getTurnOrder();

        // Setiap pemain lempar dadu
        for (Player p : players) {
            int roll = diceService.roll();
            orderRolls.put(p.getName(), roll);
            bus.publish(new GameEvent(EventType.DICE_ROLLED, p.getName(), roll));
        }

        // Tangani seri: cari nilai tertinggi, ambil semua pemain dengan nilai itu
        int maxRoll = orderRolls.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        List<Player> tied = new ArrayList<>();
        for (Player p : players) {
            if (orderRolls.get(p.getName()) == maxRoll) tied.add(p);
        }

        // Jika seri, lempar ulang untuk yang seri saja
        while (tied.size() > 1) {
            Map<String, Integer> tieRolls = new HashMap<>();
            for (Player p : tied) {
                int roll = diceService.roll();
                tieRolls.put(p.getName(), roll);
                bus.publish(new GameEvent(EventType.DICE_ROLLED, p.getName(), roll));
            }
            int tieMax = tieRolls.values().stream().mapToInt(Integer::intValue).max().orElse(0);
            List<Player> stillTied = new ArrayList<>();
            for (Player p : tied) {
                if (tieRolls.get(p.getName()) == tieMax) stillTied.add(p);
            }
            tied = stillTied;
        }

        // Susun urutan clockwise mulai dari pemenang
        Player first = tied.get(0);
        List<Player> original = turnContext.getTurnOrder();
        int startIdx = original.indexOf(first);
        clockwiseOrder = new ArrayList<>();
        for (int i = 0; i < original.size(); i++) {
            clockwiseOrder.add(original.get((startIdx + i) % original.size()));
        }

        // Update TurnContext dengan urutan baru
        turnContext.setCurrentPlayerIndex(0);

        bus.publish(new GameEvent(EventType.TURN_STARTED, first.getName(),
                first.getName() + " memulai setup pertama"));

        // Mulai putaran pertama
        currentStep = SetupStep.ROUND1_PLACE_SETTLEMENT;
        setupPlayerIndex = 0;
    }

    /**
     * Maju ke pemain berikutnya dalam urutan setup.
     * Putaran 1: clockwise (0 → 1 → 2 → 3)
     * Putaran 2: counter-clockwise (3 → 2 → 1 → 0)
     */
    private void advanceSetupTurn() {
        int n = clockwiseOrder.size();

        if (currentStep == SetupStep.ROUND1_PLACE_ROAD) {
            // Selesai round 1 road untuk pemain ini, cek apakah sudah semua
            setupPlayerIndex++;
            if (setupPlayerIndex >= n) {
                // Semua selesai round 1, mulai round 2 dari pemain terakhir
                setupPlayerIndex = n - 1;
                currentStep = SetupStep.ROUND2_PLACE_SETTLEMENT;
            } else {
                currentStep = SetupStep.ROUND1_PLACE_SETTLEMENT;
            }
        } else if (currentStep == SetupStep.ROUND2_PLACE_ROAD) {
            setupPlayerIndex--;
            if (setupPlayerIndex < 0) {
                // Semua selesai round 2 → setup done
                currentStep = SetupStep.DONE;
                exit();
                return;
            } else {
                currentStep = SetupStep.ROUND2_PLACE_SETTLEMENT;
            }
        }

        Player next = getCurrentSetupPlayer();
        turnContext.setCurrentPlayerIndex(turnContext.getTurnOrder().indexOf(next));
        bus.publish(new GameEvent(EventType.TURN_STARTED, next.getName(),
                "Giliran " + next.getName() + " — tempatkan Pos Pantau"));
    }

    // ---------------------------------------------------------------
    // Getter
    // ---------------------------------------------------------------

    public SetupStep getCurrentStep() { return currentStep; }
    public boolean isDone() { return currentStep == SetupStep.DONE; }

    private Player getCurrentSetupPlayer() {
        return clockwiseOrder.get(setupPlayerIndex);
    }
}