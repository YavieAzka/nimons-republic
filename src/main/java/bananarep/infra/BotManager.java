package bananarep.infra;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

import bananarep.interfaces.Player;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;
import bananarep.model.board.ResourceType;
import bananarep.model.player.BotPlayer;
import javafx.animation.PauseTransition;
import javafx.util.Duration;

/**
 * BotManager — Orkestrator otomatisasi untuk BotPlayer.
 * Menangani giliran bot tanpa perlu interaksi UI.
 */
public class BotManager {

    private static BotManager instance;
    private GameFacade facade;
    private final GameEventBus bus = GameEventBus.getInstance();

    private BotManager(GameFacade facade) {
        this.facade = facade;
        subscribeToEvents();
    }

    public static void init(GameFacade facade) {
        if (instance == null) {
            instance = new BotManager(facade);
        } else {
            // Update facade agar bot beraksi pada papan yang baru
            instance.facade = facade;
            // Reset state internal
            instance.lastProcessedKey.clear();
        }
    }

    private void subscribeToEvents() {
        bus.subscribe(GameEvent.EventType.TURN_STARTED, this::handleTurnStarted);
        bus.subscribe(GameEvent.EventType.DICE_SEVEN_ROLLED, this::handleDiceSeven);
    }

    private final Map<Player, String> lastProcessedKey = new HashMap<>();
    private boolean isExecutingTurn = false;

    private void handleTurnStarted(GameEvent e) {
        Player current = facade.getCurrentPlayer();
        if (!(current instanceof BotPlayer bot)) return;

        String source = e.getSource() != null ? e.getSource().trim() : "";
        String botName = bot.getName() != null ? bot.getName().trim() : "";

        // Robust name check
        if (!source.equalsIgnoreCase(botName)) {
            return;
        }

        String instruction = e.getPayload() != null ? e.getPayload().toString() : "";
        
        // Buat key yang unik: NamaBot + Instruksi + (Step jika setup)
        // Dadu tie-breaker tetap aman karena instruksi/step akan berubah jika terjadi tie.
        String uniqueKey = botName + "|" + instruction;
        if (facade.isSetupPhase()) {
            try {
                uniqueKey += "|" + facade.getTurnManager().getSetupPhase().getCurrentStep();
            } catch (Exception ex) {
                // Ignore
            }
        }

        if (uniqueKey.equals(lastProcessedKey.get(bot))) {
            return;
        }
        lastProcessedKey.put(bot, uniqueKey);
        isExecutingTurn = false; // Reset flag for new turn event

        System.out.println("[BotManager] Turn started for bot: " + botName + ". Instruction: " + instruction);

        PauseTransition pause = new PauseTransition(Duration.seconds(1.5));
        pause.setOnFinished(ev -> {
            try {
                Player nowCurrent = facade.getCurrentPlayer();
                if (nowCurrent == null || !nowCurrent.getName().trim().equalsIgnoreCase(botName)) {
                    System.out.println("[BotManager] Bot " + botName + " is no longer active after pause. Current: " + 
                        (nowCurrent != null ? nowCurrent.getName() : "null"));
                    return;
                }

                if (facade.isSetupPhase()) {
                    executeSetupTurn(bot, instruction);
                } else {
                    executeNormalTurn(bot);
                }
            } catch (Exception ex) {
                System.err.println("[BotManager] CRITICAL ERROR for " + botName + ": " + ex.getMessage());
                ex.printStackTrace();
                if (!facade.isSetupPhase()) facade.endTurn(bot);
            }
        });
        pause.play();
    }

    private void executeSetupTurn(BotPlayer bot, String instruction) {
        bananarep.phase.SetupPhase.SetupStep step = facade.getTurnManager().getSetupPhase().getCurrentStep();
        System.out.println("[BotManager] executeSetupTurn for " + bot.getName() + " | Step: " + step);
        
        switch (step) {
            case DETERMINE_ORDER -> {
                System.out.println("[BotManager] Bot " + bot.getName() + " rolling for order.");
                facade.rollDice(bot, 0, 0);
            }
            case ROUND1_PLACE_SETTLEMENT, ROUND2_PLACE_SETTLEMENT -> {
                List<Intersection> allInters = facade.getBoard().getAllIntersections();
                List<Intersection> validIntersections = allInters.stream()
                        .filter(i -> isIntersectionValidForSettlement(i))
                        .collect(Collectors.toList());
                
                if (!validIntersections.isEmpty()) {
                    Collections.shuffle(validIntersections);
                    Intersection choice = validIntersections.get(0);
                    System.out.println("[BotManager] Bot " + bot.getName() + " building Pos Pantau at " + choice.getId());
                    facade.buildSettlement(bot, String.valueOf(choice.getId()));
                } else {
                    System.err.println("[BotManager] FATAL: No valid intersection found for " + bot.getName());
                }
            }
            case ROUND1_PLACE_ROAD, ROUND2_PLACE_ROAD -> {
                String pendingId = facade.getPendingSetupIntersectionId();
                if (pendingId != null) {
                    Intersection inter = facade.getBoard().getIntersectionById(Integer.parseInt(pendingId));
                    List<Path> validPaths = facade.getBoard().getPathsFromIntersection(inter).stream()
                            .filter(p -> p.isEmpty())
                            .collect(Collectors.toList());
                    
                    if (!validPaths.isEmpty()) {
                        Collections.shuffle(validPaths);
                        Path choice = validPaths.get(0);
                        System.out.println("[BotManager] Bot " + bot.getName() + " building Pipa Transportasi at path " + choice.getId());
                        facade.buildRoad(bot, String.valueOf(choice.getId()));
                    } else {
                        System.err.println("[BotManager] FATAL: No valid path found at " + pendingId + " for " + bot.getName());
                    }
                }
            }
            default -> {}
        }
    }

    private void executeNormalTurn(BotPlayer bot) {
        if (isExecutingTurn) {
            System.out.println("[BotManager] Already executing turn for " + bot.getName() + ", skip.");
            return;
        }

        // 1. Roll dice jika belum
        if (!facade.hasRolledThisTurn()) {
            System.out.println("[BotManager] Bot " + bot.getName() + " rolling dice.");
            facade.rollDice(bot, 0, 0);
            
            // Tunggu sebentar setelah roll sebelum melakukan aksi lain
            PauseTransition pause = new PauseTransition(Duration.seconds(1.0));
            pause.setOnFinished(e -> {
                if (facade.getCurrentPlayer() == bot) {
                    executeNormalTurn(bot);
                }
            });
            pause.play();
            return;
        }

        isExecutingTurn = true;
        // 2. Eksekusi strategi bot (pembangunan, perdagangan, main kartu)
        System.out.println("[BotManager] Bot " + bot.getName() + " calling strategy.takeTurn()");
        bot.executeTurn(facade);

        // 3. Akhiri giliran
        System.out.println("[BotManager] Bot " + bot.getName() + " ending turn.");
        PauseTransition endPause = new PauseTransition(Duration.seconds(1.0));
        endPause.setOnFinished(e -> {
            isExecutingTurn = false;
            if (facade.getCurrentPlayer() == bot) {
                facade.endTurn(bot);
            } else {
                System.out.println("[BotManager] Bot " + bot.getName() + " sudah bukan player aktif, skip endTurn.");
            }
        });
        endPause.play();
    }

    private void handleDiceSeven(GameEvent e) {
        // Cek semua bot, apakah ada yang perlu discard
        Map<Player, Integer> reqs = facade.getDiscardRequirements();
        for (Map.Entry<Player, Integer> entry : reqs.entrySet()) {
            if (entry.getKey() instanceof BotPlayer bot) {
                executeBotDiscard(bot, entry.getValue());
            }
        }

        // Jika bot yang melempar 7, gerakkan robber
        Player current = facade.getCurrentPlayer();
        if (current instanceof BotPlayer bot) {
            PauseTransition pause = new PauseTransition(Duration.seconds(1.2));
            pause.setOnFinished(ev -> executeBotMoveRobber(bot));
            pause.play();
        }
    }

    private void executeBotDiscard(BotPlayer bot, int amount) {
        Map<ResourceType, Integer> toDiscard = new EnumMap<>(ResourceType.class);
        List<ResourceType> available = new ArrayList<>();
        for (ResourceType type : ResourceType.values()) {
            for (int i = 0; i < bot.getResourceCount(type); i++) {
                available.add(type);
            }
        }
        
        Collections.shuffle(available);
        for (int i = 0; i < amount && i < available.size(); i++) {
            ResourceType type = available.get(i);
            toDiscard.put(type, toDiscard.getOrDefault(type, 0) + 1);
        }
        
        facade.executeDiscard(bot, toDiscard);
    }

    private void executeBotMoveRobber(BotPlayer bot) {
        // Cari tile acak yang ada bangunan lawan
        List<HexTile> targetTiles = facade.getBoard().getAllTiles().stream()
                .filter(t -> !t.getHasRobber() && t.getNumToken() > 0) // Jangan pindahkan ke tile yang sama atau desert
                .filter(t -> hasOpponentBuilding(t, bot))
                .collect(Collectors.toList());

        if (targetTiles.isEmpty()) {
            // Fallback: tile mana saja yang bukan tempat robber sekarang
            targetTiles = facade.getBoard().getAllTiles().stream()
                    .filter(t -> !t.getHasRobber())
                    .collect(Collectors.toList());
        }

        if (!targetTiles.isEmpty()) {
            HexTile choice = targetTiles.get(new Random().nextInt(targetTiles.size()));
            facade.moveRobber(bot, choice.getId());
            
            // Cek apakah bisa mencuri
            List<Player> candidates = facade.getStealCandidates(choice.getId(), bot);
            if (!candidates.isEmpty()) {
                Player victim = candidates.get(new Random().nextInt(candidates.size()));
                facade.stealResource(bot, victim);
            }
        }
    }

    private boolean hasOpponentBuilding(HexTile tile, Player bot) {
        for (Intersection inter : facade.getBoard().getIntersectionsOfTile(tile)) {
            if (!inter.isEmpty() && !inter.getBuilding().getOwner().equals(bot)) {
                return true;
            }
        }
        return false;
    }

    private boolean isIntersectionValidForSettlement(Intersection inter) {
        if (!inter.isEmpty()) return false;
        for (Intersection neighbor : facade.getBoard().getAdjacentIntersections(inter)) {
            if (!neighbor.isEmpty()) return false;
        }
        return true;
    }
}
