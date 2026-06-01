package bananarep.cli;

import bananarep.context.BoardContext;
import bananarep.context.CardContext;
import bananarep.context.EconomyContext;
import bananarep.context.PlayerContext;
import bananarep.context.TurnContext;
import bananarep.infra.DiceService;
import bananarep.infra.GameEventBus;
import bananarep.infra.TimerService;
import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.Player;
import bananarep.manager.BuildManager;
import bananarep.manager.CardManager;
import bananarep.manager.ProductionManager;
import bananarep.manager.RobberManager;
import bananarep.manager.ScoreManager;
import bananarep.manager.TurnManager;
import bananarep.model.board.Bank;
import bananarep.model.board.Board;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;
import bananarep.model.board.ResourceType;
import bananarep.model.board.StandardMapGenerator;
import bananarep.model.card.Deck;
import bananarep.model.card.MonopolyCard;
import bananarep.model.player.DefaultBotStrategy;
import bananarep.model.player.HumanPlayer;
import bananarep.model.player.BotPlayer;
import bananarep.model.player.PlayerColor;
import bananarep.phase.RollPhase;
import bananarep.phase.TradePhase;
import bananarep.model.card.MonopolyCard;
import bananarep.model.board.ResourceType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Entry point CLI Banana Republic.
 *
 * Menjalankan simulasi game penuh turn-by-turn via terminal.
 * Semua Manager (Build, Card, Robber, Production, Score, Turn)
 * di-wire langsung di sini tanpa GameFacade.
 *
 * Jalankan dengan:
 * java -cp target/classes bananarep.cli.CliGame
 */
public class CliGame {

    // ── State game ───────────────────────────────────────────────────
    private Board board;
    private List<Player> players;
    private CliGameState gameState;

    private PlayerContext playerContext;
    private TurnContext turnContext;
    private BoardContext boardContext;
    private EconomyContext economyContext;
    private CardContext cardContext;
    private Deck deck;

    private TurnManager turnManager;
    private BuildManager buildManager;
    private ScoreManager scoreManager;
    private CardManager cardManager;
    private RobberManager robberManager;
    private ProductionManager productionManager;
    private DiceService diceService;

    private int turnNumber = 1;
    private boolean gameOver = false;
    private Player winner = null;

    // Dadu terakhir — disimpan agar CLI bisa tampilkan
    private int lastDie1 = 0;
    private int lastDie2 = 0;

    private final Scanner scanner = new Scanner(System.in);

    // ─────────────────────────────────────────────────────────────────
    // main
    // ─────────────────────────────────────────────────────────────────

    public static void main(String[] args) {
        new CliGame().run();
    }

    // ─────────────────────────────────────────────────────────────────
    // Setup & wiring
    // ─────────────────────────────────────────────────────────────────

    public void run() {
        CliRenderer.printHeader("BANANA REPUBLIC — CLI");
        int playerCount = askPlayerCount();
        players = setupPlayers(playerCount);

        initContextsAndManagers();
        wireCallbacks();
        subscribeEventLog();

        CliRenderer.printHeader("Game dimulai! " + playerCount + " pemain.");
        CliRenderer.printInfo("Setup: Setiap pemain menempatkan 2 Pos Pantau + 2 Pipa.");
        CliRenderer.printBoardSummary(board);

        turnManager.startGame();
        runSetupPhase();

        CliRenderer.printHeader("Setup selesai! Giliran normal dimulai.");
        runMainGame();

        printEndGame();
        scanner.close();
    }

    private int askPlayerCount() {
        while (true) {
            System.out.print("\nJumlah pemain (3 atau 4): ");
            try {
                int n = Integer.parseInt(scanner.nextLine().trim());
                if (n == 3 || n == 4)
                    return n;
            } catch (NumberFormatException ignored) {
            }
            CliRenderer.printError("Masukkan 3 atau 4.");
        }
    }

    private List<Player> setupPlayers(int count) {
        List<PlayerColor> colors = Arrays.asList(
                PlayerColor.RED, PlayerColor.BLUE, PlayerColor.GREEN, PlayerColor.YELLOW);
        List<Player> list = new ArrayList<>();

        System.out.println("\nSetup pemain (" + count + " pemain, boleh campuran manusia/bot):");
        for (int i = 0; i < count; i++) {
            System.out.printf("Pemain %d — nama (kosong = Bot): ", i + 1);
            String name = scanner.nextLine().trim();
            if (name.isEmpty()) {
                name = "Bot-" + (char) ('A' + i);
                list.add(new BotPlayer(name, colors.get(i), new DefaultBotStrategy()));
                CliRenderer.printInfo("Bot ditambahkan: " + name);
            } else {
                list.add(new HumanPlayer(name, colors.get(i)));
                CliRenderer.printInfo("Pemain manusia: " + name);
            }
        }
        return list;
    }

    private void initContextsAndManagers() {
        // Board
        StandardMapGenerator generator = new StandardMapGenerator();
        board = generator.generateBoard();

        // Contexts
        playerContext = new PlayerContext(players);
        turnContext = new TurnContext(new ArrayList<>(players));
        boardContext = new BoardContext(board.getAllTiles(), board.getAllHarbors(),
                board.getAllTiles().stream()
                        .filter(t -> t.getHasRobber())
                        .mapToInt(HexTile::getId)
                        .findFirst().orElse(0));
        economyContext = new EconomyContext();
        cardContext = new CardContext(Collections.emptyList()); // sementara
        deck = new Deck();
        deck.initStandard();

        gameState = new CliGameState(playerContext, economyContext, cardContext, deck);

        // Services
        diceService = new DiceService();
        // CLI tidak pakai JavaFX timer — null-safe TimerService stub
        TimerService timerService = new TimerService();

        // Managers
        scoreManager = new ScoreManager(gameState, board);
        buildManager = new BuildManager(gameState, board, scoreManager);
        productionManager = new ProductionManager(board, economyContext, playerContext, boardContext);
        robberManager = new RobberManager(board, boardContext, playerContext, economyContext);
        cardManager = new CardManager(cardContext, playerContext, turnContext, deck, gameState);
        turnManager = new TurnManager(turnContext, diceService, timerService);
    }

    private void wireCallbacks() {
        turnManager.setOnProduction(() -> productionManager.produce(diceService.getLastTotal()));

        turnManager.setOnRobberActivated(() -> handleRobber(turnContext.getCurrentPlayer()));

        turnManager.setOnCheckVictory(() -> {
            for (Player p : players) {
                if (scoreManager.hasWon(p)) {
                    winner = p;
                    gameOver = true;
                }
            }
        });
    }

    private void subscribeEventLog() {
        GameEventBus bus = GameEventBus.getInstance();
        // Subscribe semua event → cetak ringkas di terminal
        for (bananarep.infra.GameEvent.EventType type : bananarep.infra.GameEvent.EventType.values()) {
            bus.subscribe(type,
                    event -> System.out.println("  [EVENT] " + event.getType() + " | " + event.getSource()));
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // Setup phase (2 putaran, setiap pemain 1 Pos Pantau + 1 Pipa)
    // ─────────────────────────────────────────────────────────────────

    private void runSetupPhase() {
        // Setup 2 ronde: round 1 clockwise, round 2 counter-clockwise
        List<Player> round1 = new ArrayList<>(players);
        List<Player> round2 = new ArrayList<>(players);
        Collections.reverse(round2);

        for (Player p : round1)
            doSetupTurn(p, false);
        for (Player p : round2)
            doSetupTurn(p, true); // round 2: terima resource awal
    }

    private void doSetupTurn(Player player, boolean grantResources) {
        CliRenderer.printHeader("SETUP — " + player.getName());
        CliRenderer.printBoardSummary(board);

        if (player instanceof BotPlayer) {
            // Bot auto-pilih intersection & path pertama yang kosong
            Intersection chosen = board.getAllIntersections().stream()
                    .filter(i -> i.isEmpty())
                    .findFirst().orElse(null);
            if (chosen != null) {
                try {
                    buildManager.buildSettlement(player, chosen, true);
                    CliRenderer.printInfo(player.getName() + " (bot) menempatkan Pos Pantau di " + chosen.getId());
                    Path path = board.getPathsFromIntersection(chosen).stream()
                            .filter(Path::isEmpty).findFirst().orElse(null);
                    if (path != null) {
                        buildManager.buildRoadSetup(player, path, chosen);
                        CliRenderer.printInfo(player.getName() + " (bot) menempatkan Pipa di path " + path.getId());
                    }
                    if (grantResources)
                        grantSetupResources(player, chosen);
                } catch (Exception e) {
                    CliRenderer.printError("Bot setup error: " + e.getMessage());
                }
            }
            return;
        }

        // Manusia
        Intersection placedSettlement = null;

        // Tempatkan Pos Pantau
        while (placedSettlement == null) {
            CliRenderer.printIntersections(board);
            System.out.print("  Masukkan ID persimpangan untuk Pos Pantau: ");
            try {
                int id = Integer.parseInt(scanner.nextLine().trim());
                Intersection inter = board.getIntersectionById(id);
                if (inter == null) {
                    CliRenderer.printError("ID tidak ada.");
                    continue;
                }
                buildManager.buildSettlement(player, inter, true);
                placedSettlement = inter;
                CliRenderer.printInfo("Pos Pantau ditempatkan di persimpangan " + id);
            } catch (NumberFormatException e) {
                CliRenderer.printError("Masukkan angka.");
            } catch (Exception e) {
                CliRenderer.printError(e.getMessage());
            }
        }

        // Tempatkan Pipa
        boolean roadPlaced = false;
        while (!roadPlaced) {
            List<Path> adjacent = board.getPathsFromIntersection(placedSettlement);
            System.out.print("  Path tersedia: ");
            adjacent.forEach(p2 -> System.out.print(p2.getId() + " "));
            System.out.print("\n  Masukkan ID path untuk Pipa: ");
            try {
                int id = Integer.parseInt(scanner.nextLine().trim());
                Path path = board.getPathById(id);
                if (path == null) {
                    CliRenderer.printError("ID path tidak ada.");
                    continue;
                }
                buildManager.buildRoadSetup(player, path, placedSettlement);
                roadPlaced = true;
                CliRenderer.printInfo("Pipa ditempatkan di path " + id);
            } catch (NumberFormatException e) {
                CliRenderer.printError("Masukkan angka.");
            } catch (Exception e) {
                CliRenderer.printError(e.getMessage());
            }
        }

        if (grantResources)
            grantSetupResources(player, placedSettlement);
    }

    /**
     * Berikan 1 resource dari setiap tile yang mengelilingi Pos Pantau setup ke-2.
     */
    private void grantSetupResources(Player player, Intersection inter) {
        List<HexTile> tiles = board.getTilesOfIntersection(inter);
        for (HexTile tile : tiles) {
            ResourceType res = tile.produceResource();
            if (res != null && economyContext.bankHas(res, 1)) {
                player.addResource(res, 1);
                economyContext.takeFromBank(res, 1);
                CliRenderer.printInfo(player.getName() + " mendapat 1x " + res + " dari setup.");
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // Main game loop
    // ─────────────────────────────────────────────────────────────────

    private void runMainGame() {
        turnManager.startNormalPlay();

        while (!gameOver) {
            Player current = turnManager.getCurrentPlayer();
            CliRenderer.printCurrentPlayer(current, turnNumber);
            CliRenderer.printPlayerStatus(players, scoreManager);

            if (current instanceof BotPlayer) {
                runBotTurn((BotPlayer) current);
            } else {
                runHumanTurn(current);
            }

            if (gameOver)
                break;
            cardManager.onTurnEnd();
            turnNumber++;
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // Bot turn
    // ─────────────────────────────────────────────────────────────────

    private void runBotTurn(BotPlayer bot) {
        CliRenderer.printInfo(bot.getName() + " (bot) melempar dadu...");
        turnManager.rollDice();
        CliRenderer.printDiceResult(diceService.getLastDie1(), diceService.getLastDie2());

        if (!gameOver) {
            // Bot pasif: langsung end turn
            CliRenderer.printInfo(bot.getName() + " (bot) mengakhiri giliran.");
            turnManager.endTurn();
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // Human turn
    // ─────────────────────────────────────────────────────────────────

    private void runHumanTurn(Player player) {
        boolean hasRolled = false;
        boolean turnEnded = false;

        while (!turnEnded && !gameOver) {
            CliRenderer.printActionMenu(hasRolled, false);
            System.out.print("\n  > ");
            String line = scanner.nextLine().trim();
            String[] parts = line.split("\\s+");
            String cmd = parts[0].toLowerCase();

            switch (cmd) {
                case "d" -> {
                    if (hasRolled) {
                        CliRenderer.printError("Sudah lempar dadu.");
                        break;
                    }
                    if (parts.length == 3) {
                        try {
                            diceService.setManualRoll(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                        } catch (Exception e) {
                            CliRenderer.printError("Format: d <1-6> <1-6>");
                            break;
                        }
                    }
                    turnManager.rollDice();
                    CliRenderer.printDiceResult(diceService.getLastDie1(), diceService.getLastDie2());
                    hasRolled = true;
                }
                case "b" -> {
                    if (!hasRolled) {
                        CliRenderer.printError("Lempar dadu dulu.");
                        break;
                    }
                    if (parts.length < 2) {
                        CliRenderer.printError("Format: b <id_path>");
                        break;
                    }
                    handleBuildRoad(player, parts[1]);
                }
                case "w" -> {
                    if (!hasRolled) {
                        CliRenderer.printError("Lempar dadu dulu.");
                        break;
                    }
                    if (parts.length < 2) {
                        CliRenderer.printError("Format: w <id_persimpangan>");
                        break;
                    }
                    handleBuildSettlement(player, parts[1]);
                }
                case "u" -> {
                    if (!hasRolled) {
                        CliRenderer.printError("Lempar dadu dulu.");
                        break;
                    }
                    if (parts.length < 2) {
                        CliRenderer.printError("Format: u <id_persimpangan>");
                        break;
                    }
                    handleUpgradeCity(player, parts[1]);
                }
                case "c" -> {
                    if (!hasRolled) {
                        CliRenderer.printError("Lempar dadu dulu.");
                        break;
                    }
                    handleBuyCard(player);
                }
                case "k" -> {
                    if (!hasRolled) {
                        CliRenderer.printError("Lempar dadu dulu.");
                        break;
                    }
                    if (parts.length < 2) {
                        CliRenderer.printError("Format: k <nomor_kartu>");
                        break;
                    }
                    handlePlayCard(player, parts[1]);
                }
                case "e" -> {
                    if (!hasRolled) {
                        CliRenderer.printError("Lempar dadu dulu.");
                        break;
                    }
                    turnManager.endTurn();
                    turnEnded = true;
                }
                case "i" -> {
                    CliRenderer.printBoardSummary(board);
                    CliRenderer.printIntersections(board);
                }
                case "p" -> CliRenderer.printPlayerStatus(players, scoreManager);
                case "q" -> {
                    gameOver = true;
                    turnEnded = true;
                }
                default -> CliRenderer.printError("Perintah tidak dikenal: " + cmd);
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // Action handlers
    // ─────────────────────────────────────────────────────────────────

    private void handleBuildRoad(Player player, String idStr) {
        try {
            int id = Integer.parseInt(idStr);
            Path path = board.getPathById(id);
            if (path == null) {
                CliRenderer.printError("Path " + id + " tidak ada.");
                return;
            }
            buildManager.buildRoad(player, path, false);
            CliRenderer.printInfo("Pipa Transportasi dibangun di path " + id);
        } catch (NumberFormatException e) {
            CliRenderer.printError("ID harus angka.");
        } catch (Exception e) {
            CliRenderer.printError(e.getMessage());
        }
    }

    private void handleBuildSettlement(Player player, String idStr) {
        try {
            int id = Integer.parseInt(idStr);
            Intersection inter = board.getIntersectionById(id);
            if (inter == null) {
                CliRenderer.printError("Persimpangan " + id + " tidak ada.");
                return;
            }
            buildManager.buildSettlement(player, inter, false);
            CliRenderer.printInfo("Pos Pantau dibangun di persimpangan " + id);
        } catch (NumberFormatException e) {
            CliRenderer.printError("ID harus angka.");
        } catch (Exception e) {
            CliRenderer.printError(e.getMessage());
        }
    }

    private void handleUpgradeCity(Player player, String idStr) {
        try {
            int id = Integer.parseInt(idStr);
            Intersection inter = board.getIntersectionById(id);
            if (inter == null) {
                CliRenderer.printError("Persimpangan " + id + " tidak ada.");
                return;
            }
            buildManager.buildCity(player, inter);
            CliRenderer.printInfo("Laboratorium dibangun di persimpangan " + id);
        } catch (NumberFormatException e) {
            CliRenderer.printError("ID harus angka.");
        } catch (Exception e) {
            CliRenderer.printError(e.getMessage());
        }
    }

    private void handleBuyCard(Player player) {
        try {
            buildManager.buyDevelopmentCard(player);
        } catch (Exception e) {
            CliRenderer.printError(e.getMessage());
        }
    }

    private void handlePlayCard(Player player, String numStr) {
        List<ExperimentCard> hand = player.getExperimentCardsInHand();
        if (hand.isEmpty()) {
            CliRenderer.printError("Tidak punya kartu.");
            return;
        }

        System.out.println("  Kartu di tangan:");
        for (int i = 0; i < hand.size(); i++) {
            System.out.printf("  [%d] %s — %s%n", i + 1,
                    hand.get(i).getCardName(), hand.get(i).getDescription());
        }
        try {
            int idx = Integer.parseInt(numStr) - 1;
            if (idx < 0 || idx >= hand.size()) {
                CliRenderer.printError("Nomor tidak valid.");
                return;
            }
            ExperimentCard card = hand.get(idx);
            if (!cardManager.canPlayCard(player, card)) {
                CliRenderer.printError("Kartu tidak bisa dimainkan sekarang.");
                return;
            }

            // Beberapa kartu butuh input tambahan — handle di sini
            handleCardEffect(player, card);

        } catch (NumberFormatException e) {
            CliRenderer.printError("Masukkan nomor kartu.");
        } catch (Exception e) {
            CliRenderer.printError(e.getMessage());
        }
    }

    private void handleCardEffect(Player player, ExperimentCard card) {
        String name = card.getCardName();
        if (name.equalsIgnoreCase("Penjaga") || name.toLowerCase().contains("knight")) {
            System.out.print("  ID tile tujuan PurpleNimon: ");
            try {
                int tileId = Integer.parseInt(scanner.nextLine().trim());
                HexTile target = board.getTileById(tileId);
                if (target == null) {
                    CliRenderer.printError("Tile tidak ada.");
                    return;
                }
                robberManager.handleKnightCard(player, target);
                cardManager.playCard(player, card);
                askSteal(player, target);
            } catch (Exception e) {
                CliRenderer.printError(e.getMessage());
            }
        } else if (name.toLowerCase().contains("monopoly")) {
            System.out.print("  Pilih resource (WOOD/BRICK/SHEEP/WHEAT/ORE): ");
            try {
                ResourceType chosen = ResourceType.valueOf(scanner.nextLine().trim().toUpperCase());
                ((MonopolyCard) card).setChosenResource(chosen);
                cardManager.playCard(player, card);
                CliRenderer.printInfo("Monopoly dimainkan: ambil semua " + chosen + " dari pemain lain.");
            } catch (IllegalArgumentException e) {
                CliRenderer.printError("Resource tidak valid.");
            }
        } else {
            cardManager.playCard(player, card);
            CliRenderer.printInfo("Kartu " + name + " dimainkan.");
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // Robber handling
    // ─────────────────────────────────────────────────────────────────

    private void handleRobber(Player activePlayer) {
        CliRenderer.printRobberActivated();

        // Discard jika ada yang >7 kartu resource
        Map<Player, Integer> discardMap = robberManager.getDiscardRequirements();
        for (Map.Entry<Player, Integer> entry : discardMap.entrySet()) {
            Player p = entry.getKey();
            int required = entry.getValue();
            if (p instanceof BotPlayer) {
                botDiscard((BotPlayer) p, required);
            } else {
                humanDiscard(p, required);
            }
        }

        // Bot langsung pindah robber ke tile acak
        if (activePlayer instanceof BotPlayer) {
            HexTile current = robberManager.getCurrentRobberTile();
            HexTile target = board.getAllTiles().stream()
                    .filter(t -> t != current)
                    .findFirst().orElse(null);
            if (target != null) {
                robberManager.moveRobber(target);
                CliRenderer.printInfo(activePlayer.getName() + " (bot) memindahkan Nimon ke tile " + target.getId());
            }
            return;
        }

        // Manusia pilih tile
        CliRenderer.printBoardSummary(board);
        HexTile target = null;
        while (target == null) {
            System.out.print("  ID tile tujuan PurpleNimon: ");
            try {
                int id = Integer.parseInt(scanner.nextLine().trim());
                HexTile t = board.getTileById(id);
                if (t == null) {
                    CliRenderer.printError("Tile tidak ada.");
                    continue;
                }
                HexTile curr = robberManager.getCurrentRobberTile();
                if (curr != null && curr.getId() == id) {
                    CliRenderer.printError("Harus memilih tile yang berbeda.");
                    continue;
                }
                target = t;
            } catch (NumberFormatException e) {
                CliRenderer.printError("Masukkan angka.");
            } catch (Exception e) {
                CliRenderer.printError(e.getMessage());
            }
        }
        robberManager.moveRobber(target);
        askSteal(activePlayer, target);
    }

    private void askSteal(Player thief, HexTile targetTile) {
        List<Player> candidates = robberManager.getStealCandidates(targetTile, thief);
        if (candidates.isEmpty()) {
            CliRenderer.printInfo("Tidak ada pemain yang bisa dicuri.");
            return;
        }
        if (candidates.size() == 1) {
            robberManager.stealRandom(thief, candidates.get(0));
            CliRenderer.printInfo(thief.getName() + " mencuri resource dari " + candidates.get(0).getName());
            return;
        }
        System.out.println("  Pilih pemain untuk dicuri:");
        for (int i = 0; i < candidates.size(); i++) {
            System.out.printf("  [%d] %s%n", i + 1, candidates.get(i).getName());
        }
        try {
            int idx = Integer.parseInt(scanner.nextLine().trim()) - 1;
            if (idx < 0 || idx >= candidates.size())
                return;
            robberManager.stealRandom(thief, candidates.get(idx));
            CliRenderer.printInfo(thief.getName() + " mencuri resource dari " + candidates.get(idx).getName());
        } catch (Exception e) {
            CliRenderer.printError(e.getMessage());
        }
    }

    private void humanDiscard(Player player, int required) {
        CliRenderer.printInfo(player.getName() + " harus membuang " + required + " kartu resource.");
        Map<ResourceType, Integer> toDiscard = new java.util.EnumMap<>(ResourceType.class);
        int remaining = required;

        while (remaining > 0) {
            System.out.println("  Sumber daya kamu:");
            for (ResourceType r : ResourceType.values()) {
                int cnt = player.getResourceCount(r);
                if (cnt > 0)
                    System.out.printf("    %s = %d%n", r, cnt);
            }
            System.out.printf("  Masih perlu buang: %d | Format: <RESOURCE> <jumlah>%n", remaining);
            System.out.print("  > ");
            try {
                String[] parts = scanner.nextLine().trim().toUpperCase().split("\\s+");
                ResourceType res = ResourceType.valueOf(parts[0]);
                int amount = Integer.parseInt(parts[1]);
                if (amount <= 0 || amount > player.getResourceCount(res)) {
                    CliRenderer.printError("Jumlah tidak valid.");
                    continue;
                }
                toDiscard.merge(res, amount, Integer::sum);
                remaining -= amount;
            } catch (Exception e) {
                CliRenderer.printError("Format salah. Contoh: WOOD 2");
            }
        }
        robberManager.executeDiscard(player, toDiscard);
        CliRenderer.printInfo(player.getName() + " membuang " + required + " resource.");
    }

    private void botDiscard(BotPlayer bot, int required) {
        Map<ResourceType, Integer> toDiscard = new java.util.EnumMap<>(ResourceType.class);
        int remaining = required;
        for (ResourceType r : ResourceType.values()) {
            if (remaining <= 0)
                break;
            int available = bot.getResourceCount(r);
            if (available > 0) {
                int take = Math.min(available, remaining);
                toDiscard.put(r, take);
                remaining -= take;
            }
        }
        robberManager.executeDiscard(bot, toDiscard);
        CliRenderer.printInfo(bot.getName() + " (bot) membuang " + required + " resource.");
    }

    // ─────────────────────────────────────────────────────────────────
    // End game
    // ─────────────────────────────────────────────────────────────────

    private void printEndGame() {
        CliRenderer.printHeader("GAME SELESAI");
        CliRenderer.printPlayerStatus(players, scoreManager);
        if (winner != null) {
            CliRenderer.printVictory(winner, scoreManager.getTotalVP(winner));
        } else {
            CliRenderer.printInfo("Game dihentikan.");
        }
    }
}
