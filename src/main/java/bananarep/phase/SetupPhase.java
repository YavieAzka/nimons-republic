package bananarep.phase;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import bananarep.context.TurnContext;
import bananarep.infra.DiceService;
import bananarep.infra.GameEvent;
import bananarep.infra.GameEvent.EventType;
import bananarep.infra.GameEventBus;
import bananarep.interfaces.Player;
import bananarep.interfaces.TurnPhase;

public class SetupPhase implements TurnPhase {

    public enum SetupStep {
        DETERMINE_ORDER,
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
    private List<Player> clockwiseOrder;
    private int setupPlayerIndex = 0;

    // --- State untuk Penentuan Urutan Lempar Dadu Manual ---
    private List<Player> playersToRoll;
    private int rollIndex = 0;
    private final Map<Player, Integer> currentRolls = new HashMap<>();
    // -------------------------------------------------------

    private String pendingIntersectionId = null;
    private String pendingPathId = null;

    public SetupPhase(TurnContext turnContext, DiceService diceService) {
        this.turnContext = turnContext;
        this.diceService = diceService;
    }

    @Override
    public void enter() {
        currentStep = SetupStep.DETERMINE_ORDER;
        // Salin semua pemain ke antrean pelempar dadu
        playersToRoll = new ArrayList<>(turnContext.getTurnOrder());
        rollIndex = 0;
        currentRolls.clear();
        promptNextRoller();
    }

    @Override
    public void execute() {}

    @Override
    public void exit() {
        turnContext.setSetupPhase(false);
        Player first = turnContext.getCurrentPlayer();
        bus.publish(new GameEvent(EventType.TURN_STARTED, "SYSTEM",
                "Setup Selesai! Permainan normal dimulai. " + first.getName() + " mendapatkan giliran pertama."));
    }

    // --- LOGIKA PENENTUAN URUTAN (BARU) ---

    private void promptNextRoller() {
        Player p = playersToRoll.get(rollIndex);
        turnContext.setCurrentPlayerIndex(turnContext.getTurnOrder().indexOf(p));
        // Publikasikan event agar UI meng-enable tombol Roll dan mengubah nama pemain
        bus.publish(new GameEvent(EventType.TURN_STARTED, p.getName(),
                "Lempar dadu untuk menentukan siapa yang jalan duluan!"));
    }

    public void handleSetupRoll() {
        if (currentStep != SetupStep.DETERMINE_ORDER) return;

        Player current = playersToRoll.get(rollIndex);
        int roll = diceService.roll();
        currentRolls.put(current, roll);

        // Print ke terminal sesuai permintaan Anda
        System.out.println("[SETUP] " + current.getName() + " melempar dadu dan mendapat angka: " + roll);
        bus.publish(new GameEvent(EventType.DICE_ROLLED, current.getName(), roll));

        rollIndex++;
        if (rollIndex < playersToRoll.size()) {
            promptNextRoller(); // Panggil pemain selanjutnya untuk lempar dadu
        } else {
            evaluateRolls(); // Semua sudah melempar, tentukan pemenang
        }
    }

    private void evaluateRolls() {
        int maxRoll = currentRolls.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        List<Player> tied = new ArrayList<>();
        for (Player p : playersToRoll) {
            if (currentRolls.get(p) == maxRoll) tied.add(p);
        }

        if (tied.size() > 1) {
            System.out.println("\n[SETUP] WAH! Terjadi hasil seri antara " + tied.size() + " pemain. Lempar ulang!");
            // Reset antrean hanya untuk pemain yang seri
            playersToRoll = tied;
            rollIndex = 0;
            currentRolls.clear();
            promptNextRoller();
        } else {
            Player first = tied.get(0);
            System.out.println("\n[SETUP] *** Urutan pertama dimenangkan oleh: " + first.getName() + " ***\n");

            // Susun ulang urutan clockwise dimulai dari si pemenang
            List<Player> original = turnContext.getTurnOrder();
            int startIdx = original.indexOf(first);
            clockwiseOrder = new ArrayList<>();
            for (int i = 0; i < original.size(); i++) {
                clockwiseOrder.add(original.get((startIdx + i) % original.size()));
            }

            // Maju ke fase penempatan Pos Pantau
            currentStep = SetupStep.ROUND1_PLACE_SETTLEMENT;
            setupPlayerIndex = 0;
            
            // Set index pemain ke si pemenang
            turnContext.setCurrentPlayerIndex(turnContext.getTurnOrder().indexOf(first));
            bus.publish(new GameEvent(EventType.TURN_STARTED, first.getName(),
                    first.getName() + " memenangkan urutan! Tempatkan Pos Pantau pertama."));
        }
    }

    // --- LOGIKA PENEMPATAN BANGUNAN TETAP SAMA SEPERTI SEBELUMNYA ---

    public void receiveSettlementPlacement(String intersectionId) {
        if (currentStep != SetupStep.ROUND1_PLACE_SETTLEMENT && currentStep != SetupStep.ROUND2_PLACE_SETTLEMENT) return;
        pendingIntersectionId = intersectionId;
        Player current = getCurrentSetupPlayer();
        bus.publish(new GameEvent(EventType.SETTLEMENT_BUILT, current.getName(), intersectionId));
        currentStep = (currentStep == SetupStep.ROUND1_PLACE_SETTLEMENT) ? SetupStep.ROUND1_PLACE_ROAD : SetupStep.ROUND2_PLACE_ROAD;
        bus.publish(new GameEvent(EventType.TURN_STARTED, current.getName(), "Sekarang tempatkan 1 Pipa Transportasi"));
    }

    public void receiveRoadPlacement(String pathId) {
        if (currentStep != SetupStep.ROUND1_PLACE_ROAD && currentStep != SetupStep.ROUND2_PLACE_ROAD) return;
        pendingPathId = pathId;
        Player current = getCurrentSetupPlayer();
        bus.publish(new GameEvent(EventType.ROAD_BUILT, current.getName(), pathId));
        if (currentStep == SetupStep.ROUND2_PLACE_ROAD) {
            bus.publish(new GameEvent(EventType.RESOURCE_PRODUCED, current.getName(), "initial:" + pendingIntersectionId));
        }
        advanceSetupTurn();
    }

    private void advanceSetupTurn() {
        int n = clockwiseOrder.size();
        if (currentStep == SetupStep.ROUND1_PLACE_ROAD) {
            setupPlayerIndex++;
            if (setupPlayerIndex >= n) {
                setupPlayerIndex = n - 1;
                currentStep = SetupStep.ROUND2_PLACE_SETTLEMENT;
                Player current = getCurrentSetupPlayer();
                bus.publish(new GameEvent(EventType.TURN_STARTED, current.getName(), 
                    "Round 1 Selesai. " + current.getName() + " mendapatkan giliran lagi (Snake Draft). Tempatkan Pos Pantau kedua."));
                return;
            } else {
                currentStep = SetupStep.ROUND1_PLACE_SETTLEMENT;
            }
        } else if (currentStep == SetupStep.ROUND2_PLACE_ROAD) {
            setupPlayerIndex--;
            if (setupPlayerIndex < 0) {
                currentStep = SetupStep.DONE;
                exit();
                return;
            } else {
                currentStep = SetupStep.ROUND2_PLACE_SETTLEMENT;
            }
        }
        Player next = getCurrentSetupPlayer();
        turnContext.setCurrentPlayerIndex(turnContext.getTurnOrder().indexOf(next));
        bus.publish(new GameEvent(EventType.TURN_STARTED, next.getName(), "Giliran " + next.getName() + " — tempatkan Pos Pantau"));
    }

    public SetupStep getCurrentStep() { return currentStep; }
    public boolean isDone() { return currentStep == SetupStep.DONE; }
    private Player getCurrentSetupPlayer() { return clockwiseOrder.get(setupPlayerIndex); }
    public String getPendingIntersectionId() {
        return pendingIntersectionId;
    }
}