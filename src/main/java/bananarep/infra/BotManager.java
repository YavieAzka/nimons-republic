package bananarep.infra;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.Player;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;
import bananarep.model.board.ResourceType;
import bananarep.model.card.KnightCard;
import bananarep.model.card.MonopolyCard;
import bananarep.model.card.RoadBuildingCard;
import bananarep.model.card.VictoryPointCard;
import bananarep.model.player.BotPlayer;
import javafx.animation.PauseTransition;
import javafx.util.Duration;

/**
 * BotManager — Orkestrator otomatisasi untuk BotPlayer.
 * Menangani giliran bot tanpa perlu interaksi UI.
 *
 * Selain setup dan roll dadu, BotManager kini juga menangani:
 * - Play kartu (Knight, Monopoly, Road Building) sebelum strategy dipanggil
 * - Handle event KNIGHT_ACTIVATED dan ROAD_BUILDING_PLAYED yang dipicu kartu
 *   (menggantikan peran dialog UI yang tidak ada untuk bot)
 */
public class BotManager {

    private static BotManager instance;
    private GameFacade facade;
    private final GameEventBus bus = GameEventBus.getInstance();
    private final List<GameEventBus.SubscriptionToken> tokens = new ArrayList<>();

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
            // Resub event
            instance.subscribeToEvents();
        }
    }

    private void subscribeToEvents() {
        if (!tokens.isEmpty()) {
            bus.unsubscribeAll(tokens);
            tokens.clear();
        }

        tokens.add(bus.subscribe(GameEvent.EventType.TURN_STARTED, this::handleTurnStarted));
        tokens.add(bus.subscribe(GameEvent.EventType.DICE_SEVEN_ROLLED, this::handleDiceSeven));
        // Handler kartu — menggantikan dialog UI yang tidak ada untuk bot
        tokens.add(bus.subscribe(GameEvent.EventType.KNIGHT_ACTIVATED, this::handleBotKnightActivated));
        tokens.add(bus.subscribe(GameEvent.EventType.ROAD_BUILDING_PLAYED, this::handleBotRoadBuilding));
        
        // Reset deduplikasi key ketika aksi selesai dilakukan (seperti melempar dadu atau membangun)
        // Ini mencegah bot macet/berhenti jika harus mengulang langkah setup (misalnya saat dadu seri/tie)
        tokens.add(bus.subscribe(GameEvent.EventType.DICE_ROLLED, this::handleActionCompleted));
        tokens.add(bus.subscribe(GameEvent.EventType.SETTLEMENT_BUILT, this::handleActionCompleted));
        tokens.add(bus.subscribe(GameEvent.EventType.ROAD_BUILT, this::handleActionCompleted));
    }

    private void handleActionCompleted(GameEvent e) {
        Player player = facade.getPlayerByName(e.getSource());
        if (player != null) {
            lastProcessedKey.remove(player);
        }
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
                    // Urutkan berdasarkan nilai produksi (Greedy)
                    validIntersections.sort((a, b) -> {
                        double valA = calculateIntersectionValue(a);
                        double valB = calculateIntersectionValue(b);
                        return Double.compare(valB, valA); // Descending
                    });

                    Intersection choice = validIntersections.get(0);
                    System.out.println("[BotManager] Bot " + bot.getName() + " building Pos Pantau at " + choice.getId() + " (Value: " + calculateIntersectionValue(choice) + ")");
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
        
        executeBotPlayCards(bot);

        System.out.println("[BotManager] Bot " + bot.getName() + " calling strategy.takeTurn()");
        bot.executeTurn(facade);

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


    private void executeBotPlayCards(BotPlayer bot) {
        List<ExperimentCard> hand = bot.getExperimentCardsInHand();
        if (hand.isEmpty()) return;

        // Cari kartu yang bisa dimainkan (bukan VP, bukan baru dibeli giliran ini)
        List<ExperimentCard> playable = hand.stream()
                .filter(c -> !(c instanceof VictoryPointCard))
                .filter(c -> facade.canPlayCard(bot, c))
                .collect(Collectors.toList());

        if (playable.isEmpty()) return;

        // Prioritaskan Knight > Monopoly > Road Building
        ExperimentCard chosen = pickCardToPlay(bot, playable);
        if (chosen == null) return;

        System.out.println("[BotManager] Bot " + bot.getName() + " playing card: " + chosen.getCardName());

        // MonopolyCard butuh chosenResource di-set sebelum applyEffect dipanggil
        if (chosen instanceof MonopolyCard monopoly) {
            ResourceType best = pickBestMonopolyResource(bot);
            monopoly.setChosenResource(best);
            System.out.println("[BotManager] Bot " + bot.getName() + " chose resource " + best + " for Monopoly");
        }

        facade.playCard(bot, chosen);
    }


    private ExperimentCard pickCardToPlay(BotPlayer bot, List<ExperimentCard> playable) {
        for (ExperimentCard c : playable) {
            if (c instanceof KnightCard) return c;
        }
        for (ExperimentCard c : playable) {
            if (c instanceof MonopolyCard) {
                // Hanya main Monopoly jika worth it (ada lawan yang punya resource)
                if (hasOpponentsWithResources(bot)) return c;
            }
        }
        for (ExperimentCard c : playable) {
            if (c instanceof RoadBuildingCard) {
                // Main Road Building hanya jika bot masih bisa taruh jalan
                if (bot.getRoadCount() < 15 && hasValidRoadPlacement(bot)) return c;
            }
        }
        return null;
    }

    /**
     * Pilih jenis resource untuk Monopoly — ambil yang paling banyak dimiliki lawan.
     */
    private ResourceType pickBestMonopolyResource(BotPlayer bot) {
        Map<ResourceType, Integer> totals = new EnumMap<>(ResourceType.class);
        for (ResourceType type : ResourceType.values()) {
            totals.put(type, 0);
        }
        for (Player other : facade.getAllPlayers()) {
            if (other.equals(bot)) continue;
            for (ResourceType type : ResourceType.values()) {
                totals.merge(type, other.getResourceCount(type), Integer::sum);
            }
        }
        return totals.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(ResourceType.ORE);
    }

    /**
     * Cek apakah ada lawan yang memiliki resource (worth playing Monopoly).
     */
    private boolean hasOpponentsWithResources(BotPlayer bot) {
        for (Player other : facade.getAllPlayers()) {
            if (other.equals(bot)) continue;
            if (other.getTotalResourceCount() > 0) return true;
        }
        return false;
    }

    /**
     * Cek apakah bot masih punya tempat valid untuk taruh jalan.
     */
    private boolean hasValidRoadPlacement(BotPlayer bot) {
        if (facade.getBoard() == null) return false;
        return facade.getBoard().getAllPaths().stream()
                .anyMatch(p -> p.isEmpty() && isPathConnectedToBot(p, bot));
    }

    
    private void handleBotKnightActivated(GameEvent e) {
        Player current = facade.getCurrentPlayer();
        if (!(current instanceof BotPlayer bot)) return;

        // Pastikan event ini memang dari bot yang sedang aktif
        String source = e.getSource() != null ? e.getSource().trim() : "";
        if (!source.equalsIgnoreCase(bot.getName().trim())) return;

        System.out.println("[BotManager] Bot " + bot.getName() + " handling Knight: moving robber.");
        // Reuse logika yang sama dengan dadu 7
        executeBotMoveRobber(bot);
    }


    private void handleBotRoadBuilding(GameEvent e) {
        Player current = facade.getCurrentPlayer();
        if (!(current instanceof BotPlayer bot)) return;

        String source = e.getSource() != null ? e.getSource().trim() : "";
        if (!source.equalsIgnoreCase(bot.getName().trim())) return;

        System.out.println("[BotManager] Bot " + bot.getName() + " handling Road Building: placing 2 free roads.");
        placeFreeRoads(bot, 2);
    }

    private void placeFreeRoads(BotPlayer bot, int count) {
        if (facade.getBoard() == null) return;

        int placed = 0;
        // Kumpulkan kandidat path yang valid: kosong dan terhubung ke jaringan bot
        List<Path> candidates = facade.getBoard().getAllPaths().stream()
                .filter(p -> p.isEmpty() && isPathConnectedToBot(p, bot))
                .collect(Collectors.toList());
        Collections.shuffle(candidates);

        for (Path path : candidates) {
            if (placed >= count) break;
            try {
                System.out.println("[BotManager] Bot " + bot.getName() + " building free road at path " + path.getId());
                facade.buildRoad(bot, String.valueOf(path.getId()));
                placed++;
            } catch (Exception ex) {
                System.err.println("[BotManager] Free road placement failed at " + path.getId() + ": " + ex.getMessage());
            }
        }

        if (placed < count) {
            System.out.println("[BotManager] Bot " + bot.getName() + " could only place " + placed + "/" + count + " free roads.");
        }
    }


    private boolean isPathConnectedToBot(Path path, Player bot) {
        for (Intersection end : facade.getBoard().getIntersectionsOfPath(path)) {
            // Jika intersection punya bangunan milik bot
            if (!end.isEmpty() && end.getBuilding().getOwner().equals(bot)) return true;
            // Atau ada road milik bot di salah satu path tetangga
            for (Path adjacent : facade.getBoard().getPathsFromIntersection(end)) {
                if (!adjacent.isEmpty() && adjacent.getRoad().getOwner().equals(bot)) return true;
            }
        }
        return false;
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

    /**
     * Menghitung nilai greedy sebuah intersection berdasarkan tiles di sekitarnya.
     * Skor dihitung dari probabilitas kemunculan angka (dots) pada token.
     */
    private double calculateIntersectionValue(Intersection inter) {
        if (facade.getBoard() == null) return 0;
        List<HexTile> tiles = facade.getBoard().getTilesOfIntersection(inter);
        double totalValue = 0;
        for (HexTile tile : tiles) {
            if (tile.getTerrain() == bananarep.model.board.TerrainType.DESERT) continue;
            int token = tile.getNumToken();
            // Probabilitas 2 dadu: 6 - |7 - n| dots
            int dots = 6 - Math.abs(7 - token);
            totalValue += dots;
        }
        return totalValue;
    }
}
