package bananarep.infra;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import bananarep.context.BoardContext;
import bananarep.context.CardContext;
import bananarep.context.EconomyContext;
import bananarep.context.PlayerContext;
import bananarep.context.TurnContext;
import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.Player;
import bananarep.interfaces.PlayerStrategy;
import bananarep.interfaces.TurnPhase;
import bananarep.manager.BuildManager;
import bananarep.manager.CardManager;
import bananarep.manager.ProductionManager;
import bananarep.manager.RobberManager;
import bananarep.manager.ScoreManager;
import bananarep.manager.TradeManager;
import bananarep.manager.TurnManager;
import bananarep.model.board.Board;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;
import bananarep.model.board.ResourceType;
import bananarep.model.board.StandardMapGenerator;
import bananarep.model.board.TerrainType;
import bananarep.model.card.Deck;
import bananarep.model.card.KnightCard;
import bananarep.model.card.MonopolyCard;
import bananarep.model.card.RoadBuildingCard;
import bananarep.model.card.VictoryPointCard;
import bananarep.model.player.BotPlayer;
import bananarep.model.player.Building;
import bananarep.model.player.DefaultBotStrategy;
import bananarep.model.player.HumanPlayer;
import bananarep.model.player.Laboratory;
import bananarep.model.player.PlayerColor;
import bananarep.model.player.Road;
import bananarep.model.player.Watchtower;
import bananarep.phase.RollPhase;
import bananarep.phase.TradePhase;

/**
 * Service untuk menyimpan dan memuat state permainan (Save/Load).
 * Diimplementasikan menggunakan Gson dan flat DTO untuk menghindari sirkularitas.
 */
public class SaveLoadService {

    public static class TileDto {
        public int id;
        public String terrainType;
        public int numToken;
        public boolean hasRobber;
    }

    public static class BuildingDto {
        public int intersectionId;
        public String ownerName;
        public String type;
    }

    public static class RoadDto {
        public int pathId;
        public String ownerName;
    }

    public static class PlayerDto {
        public String name;
        public String color;
        public int roadCount;
        public int settlementCount;
        public int cityCount;
        public int longestRoadLength;
        public int knightCardsPlayed;
        public boolean hasLongestRoad;
        public boolean hasLargestArmy;
        public int secretVictoryPoints;
        public boolean isBot;
        public String botStrategyClassName;
        public String botStrategyJarPath;
        public Map<String, Integer> resources;
        public List<String> experimentCardsInHand;
        public List<String> boughtThisTurn;
    }

    public static class SaveGameDto {
        public String version = "1.0";
        public long timestamp;

        // Turn Context
        public int currentPlayerIndex;
        public boolean isSetupPhase;
        public String currentPhaseName;
        public int freeRoadsRemaining;
        public boolean debugFreeBuild;
        public List<String> turnOrderNames;

        // Board Context & Board
        public int robberHexId;
        public List<TileDto> tiles;
        public List<BuildingDto> buildings;
        public List<RoadDto> roads;

        // Player Context
        public List<PlayerDto> players;

        // Economy Context
        public Map<String, Integer> bankResources;

        // Card Context
        public List<String> drawPile;
        public List<String> discardPile;
        public int knightCardsPlayed;
        public String longestRoadOwner;
        public String largestArmyOwner;

        // Custom Context for Roll Phase & Timer
        public boolean rollPhaseRolled;
        public int timerSecondsLeft;
    }

    private void setPrivateField(Object obj, String fieldName, Object value) {
        try {
            java.lang.reflect.Field field = obj.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(obj, value);
        } catch (Exception e) {
            try {
                java.lang.reflect.Field field = obj.getClass().getSuperclass().getDeclaredField(fieldName);
                field.setAccessible(true);
                field.set(obj, value);
            } catch (Exception ex) {
                System.err.println("[SaveLoadService] Failed to set field: " + fieldName);
            }
        }
    }

    private static ExperimentCard createCardByName(String name) {
        try {
            if (name.equalsIgnoreCase("Knight") || name.contains("KnightCard")) {
                return new KnightCard();
            } else if (name.equalsIgnoreCase("Road Building") || name.equalsIgnoreCase("RoadBuilding") || name.contains("RoadBuildingCard")) {
                return new RoadBuildingCard();
            } else if (name.equalsIgnoreCase("Nimon Monopoly") || name.equalsIgnoreCase("Monopoly") || name.contains("MonopolyCard")) {
                return new MonopolyCard();
            } else if (name.equalsIgnoreCase("Secret VP") || name.equalsIgnoreCase("VictoryPoint") || name.contains("VictoryPointCard")) {
                return new VictoryPointCard();
            }
            throw new IllegalArgumentException("Unknown card name: " + name);
        } catch (Exception e) {
            System.err.println("[SaveLoadService] Failed to create card: " + name);
        }
        return null;
    }

    public void save(String filePath,
                     TurnContext turnContext,
                     BoardContext boardContext,
                     PlayerContext playerContext,
                     EconomyContext economyContext,
                     CardContext cardContext,
                     Board board,
                     Deck deck) {
        try {
            SaveGameDto dto = new SaveGameDto();
            dto.timestamp = System.currentTimeMillis();

            // 1. Turn state
            if (turnContext != null) {
                dto.currentPlayerIndex = turnContext.getCurrentPlayerIndex();
                dto.isSetupPhase = turnContext.isSetupPhase();
                dto.freeRoadsRemaining = turnContext.getFreeRoadsRemaining();
                dto.debugFreeBuild = turnContext.isDebugFreeBuild();
                dto.turnOrderNames = turnContext.getTurnOrder().stream()
                        .map(Player::getName)
                        .collect(Collectors.toList());
                if (turnContext.getCurrentPhase() != null) {
                    dto.currentPhaseName = turnContext.getCurrentPhase().getClass().getSimpleName();
                }

                // Save roll phase
                if (turnContext.getCurrentPhase() instanceof bananarep.phase.RollPhase rollPhase) {
                    dto.rollPhaseRolled = rollPhase.hasRolled();
                } else {
                    dto.rollPhaseRolled = GameFacade.getInstance().hasRolledThisTurn();
                }

                // Save time remaining
                TimerService timerService = GameFacade.getInstance().getTimerService();
                if (timerService != null) {
                    dto.timerSecondsLeft = timerService.getSecondsLeft();
                } else {
                    dto.timerSecondsLeft = 90;
                }
            }

            // 2. Board state
            if (boardContext != null) {
                dto.robberHexId = boardContext.getRobberHexId();
                dto.tiles = boardContext.getAllTiles().stream()
                        .map(t -> {
                            TileDto td = new TileDto();
                            td.id = t.getId();
                            td.terrainType = t.getTerrain().name();
                            td.numToken = t.getNumToken();
                            td.hasRobber = t.getHasRobber();
                            return td;
                        })
                        .collect(Collectors.toList());
            }

            if (board != null) {
                dto.buildings = board.getAllIntersections().stream()
                        .filter(i -> i.getBuilding() != null)
                        .map(i -> {
                            Building b = i.getBuilding();
                            BuildingDto bd = new BuildingDto();
                            bd.intersectionId = i.getId();
                            bd.ownerName = b.getOwner().getName();
                            bd.type = b instanceof Laboratory ? "LABORATORY" : "WATCHTOWER";
                            return bd;
                        })
                        .collect(Collectors.toList());

                dto.roads = board.getAllPaths().stream()
                        .filter(p -> p.getRoad() != null)
                        .map(p -> {
                            Road r = p.getRoad();
                            RoadDto rd = new RoadDto();
                            rd.pathId = p.getId();
                            rd.ownerName = r.getOwner().getName();
                            return rd;
                        })
                        .collect(Collectors.toList());
            }

            // 3. Player state
            if (playerContext != null) {
                dto.players = playerContext.getAllPlayers().stream()
                        .map(p -> {
                            PlayerDto pd = new PlayerDto();
                            pd.name = p.getName();
                            pd.color = p.getColor().name();
                            pd.roadCount = p.getRoadCount();
                            pd.settlementCount = p.getSettlementCount();
                            pd.cityCount = p.getCityCount();
                            pd.longestRoadLength = p.getLongestRoadLength();
                            pd.knightCardsPlayed = p.getKnightCardsPlayed();
                            pd.hasLongestRoad = p.hasLongestRoad();
                            pd.hasLargestArmy = p.hasLargestArmy();
                            pd.secretVictoryPoints = p.getSecretVictoryPoints();
                            pd.isBot = (p instanceof BotPlayer);

                            if (p instanceof BotPlayer bot) {
                                PlayerStrategy strategy = (PlayerStrategy) getPrivateField(bot, "strategy");
                                if (strategy != null) {
                                    pd.botStrategyClassName = strategy.getClass().getName();
                                    try {
                                        java.net.URL loc = strategy.getClass().getProtectionDomain().getCodeSource().getLocation();
                                        if (loc != null && loc.getPath().endsWith(".jar")) {
                                            pd.botStrategyJarPath = new java.io.File(loc.toURI()).getAbsolutePath();
                                        }
                                    } catch (Exception ex) {
                                        pd.botStrategyJarPath = "";
                                    }
                                }
                            }

                            pd.resources = new HashMap<>();
                            for (ResourceType r : ResourceType.values()) {
                                pd.resources.put(r.name(), p.getResourceCount(r));
                            }

                            pd.experimentCardsInHand = p.getExperimentCardsInHand().stream()
                                    .map(ExperimentCard::getCardName)
                                    .collect(Collectors.toList());

                            pd.boughtThisTurn = p.getExperimentCardsInHand().stream()
                                    .filter(p::isBoughtThisTurn)
                                    .map(ExperimentCard::getCardName)
                                    .collect(Collectors.toList());

                            return pd;
                        })
                        .collect(Collectors.toList());
            }

            // 4. Economy state
            if (economyContext != null) {
                dto.bankResources = new HashMap<>();
                for (ResourceType r : ResourceType.values()) {
                    dto.bankResources.put(r.name(), economyContext.getBankAmount(r));
                }
            }

            // 5. Card state
            if (cardContext != null) {
                dto.longestRoadOwner = cardContext.getLongestRoadOwner();
                dto.largestArmyOwner = cardContext.getLargestArmyOwner();
                dto.knightCardsPlayed = cardContext.getKnightCardsPlayed();
            }

            if (deck != null) {
                try {
                    java.lang.reflect.Field drawField = Deck.class.getDeclaredField("drawPile");
                    drawField.setAccessible(true);
                    Deque<ExperimentCard> drawPile = (Deque<ExperimentCard>) drawField.get(deck);
                    dto.drawPile = drawPile.stream()
                            .map(ExperimentCard::getCardName)
                            .collect(Collectors.toList());

                    java.lang.reflect.Field discardField = Deck.class.getDeclaredField("discardPile");
                    discardField.setAccessible(true);
                    Deque<ExperimentCard> discardPile = (Deque<ExperimentCard>) discardField.get(deck);
                    dto.discardPile = discardPile.stream()
                            .map(ExperimentCard::getCardName)
                            .collect(Collectors.toList());
                } catch (Exception e) {
                    System.err.println("[SaveLoadService] Reflection fail on Deck: " + e.getMessage());
                }
            }

            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            try (Writer writer = new OutputStreamWriter(new FileOutputStream(filePath), StandardCharsets.UTF_8)) {
                gson.toJson(dto, writer);
            }
            System.out.println("[SaveLoadService] Game state successfully saved to: " + filePath);
        } catch (Exception e) {
            System.err.println("[SaveLoadService] Error saving game: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    public void load(String filePath) {
        try {
            File file = new File(filePath);
            if (!file.exists()) {
                System.err.println("[SaveLoadService] Save file does not exist: " + filePath);
                return;
            }

            Gson gson = new Gson();
            SaveGameDto dto;
            try (Reader reader = new InputStreamReader(new FileInputStream(filePath), StandardCharsets.UTF_8)) {
                dto = gson.fromJson(reader, SaveGameDto.class);
            }

            GameFacade facade = GameFacade.getInstance();
            Board board = facade.getBoard();
            if (board == null) {
                System.out.println("[SaveLoadService] Board in GameFacade is null. Generating a new standard board...");
                board = new StandardMapGenerator().generateBoard();
                facade.setBoard(board);
            }

            // 1. Reconstruct Players
            List<Player> players = new ArrayList<>();
            Map<String, Player> playersByName = new HashMap<>();
            for (PlayerDto pd : dto.players) {
                Player player;
                PlayerColor color = PlayerColor.valueOf(pd.color);
                if (pd.isBot) {
                    PlayerStrategy strategy = null;
                    if (pd.botStrategyClassName != null && !pd.botStrategyClassName.isEmpty() &&
                        pd.botStrategyJarPath != null && !pd.botStrategyJarPath.isEmpty()) {
                        try {
                            System.out.println("[SaveLoadService] Attempting to load custom bot strategy " + pd.botStrategyClassName + " from " + pd.botStrategyJarPath);
                            strategy = new bananarep.plugin.BotPluginLoader().load(pd.botStrategyJarPath, pd.botStrategyClassName);
                        } catch (Exception ex) {
                            System.err.println("[SaveLoadService] Failed to load custom bot strategy, falling back to default: " + ex.getMessage());
                        }
                    }
                    if (strategy == null) {
                        strategy = new DefaultBotStrategy();
                    }
                    player = new BotPlayer(pd.name, color, strategy);
                } else {
                    player = new HumanPlayer(pd.name, color);
                }

                // Restore basic stats
                setPrivateField(player, "roadCount", pd.roadCount);
                setPrivateField(player, "settlementCount", pd.settlementCount);
                setPrivateField(player, "cityCount", pd.cityCount);
                setPrivateField(player, "longestRoadLength", pd.longestRoadLength);
                setPrivateField(player, "knightCardsPlayed", pd.knightCardsPlayed);
                setPrivateField(player, "hasLongestRoad", pd.hasLongestRoad);
                setPrivateField(player, "hasLargestArmy", pd.hasLargestArmy);
                setPrivateField(player, "secretVictoryPoints", pd.secretVictoryPoints);

                // Restore resources
                for (Map.Entry<String, Integer> resEntry : pd.resources.entrySet()) {
                    ResourceType r = ResourceType.valueOf(resEntry.getKey());
                    int amount = resEntry.getValue();
                    if (amount > 0) {
                        player.addResource(r, amount);
                    }
                }

                // Restore cards
                List<ExperimentCard> cardsInHand = (List<ExperimentCard>) getPrivateField(player, "experimentCardsInHand");
                if (cardsInHand != null) {
                    cardsInHand.clear();
                    for (String cardName : pd.experimentCardsInHand) {
                        cardsInHand.add(createCardByName(cardName));
                    }
                }

                Set<ExperimentCard> boughtThisTurn = (Set<ExperimentCard>) getPrivateField(player, "boughtThisTurn");
                if (boughtThisTurn != null) {
                    boughtThisTurn.clear();
                    for (String cardName : pd.boughtThisTurn) {
                        // Find matching card reference in hand
                        cardsInHand.stream()
                                .filter(c -> c.getCardName().equals(cardName))
                                .findFirst()
                                .ifPresent(boughtThisTurn::add);
                    }
                }

                players.add(player);
                playersByName.put(player.getName(), player);
            }

            // 2. Clear and Restore Board elements
            for (Intersection inter : board.getAllIntersections()) {
                inter.setBuilding(null);
            }
            for (Path path : board.getAllPaths()) {
                path.setRoad(null);
            }

            // Restore buildings
            for (BuildingDto bd : dto.buildings) {
                Intersection inter = board.getIntersectionById(bd.intersectionId);
                Player owner = playersByName.get(bd.ownerName);
                if (inter != null && owner != null) {
                    Building building;
                    if ("LABORATORY".equals(bd.type)) {
                        Watchtower wt = new Watchtower(owner, inter.getId());
                        wt.markUpgraded();
                        building = new Laboratory(owner, wt);
                    } else {
                        building = new Watchtower(owner, inter.getId());
                    }
                    inter.setBuilding(building);
                }
            }

            // Restore roads
            for (RoadDto rd : dto.roads) {
                Path path = board.getPathById(rd.pathId);
                Player owner = playersByName.get(rd.ownerName);
                if (path != null && owner != null) {
                    Road road = new Road(owner, path.getId());
                    path.setRoad(road);
                }
            }

            // Restore tiles terrain, tokens and robber
            if (dto.tiles != null) {
                for (TileDto td : dto.tiles) {
                    HexTile tile = board.getTileById(td.id);
                    if (tile != null) {
                        setPrivateField(tile, "terrain", TerrainType.valueOf(td.terrainType));
                        setPrivateField(tile, "numToken", td.numToken);
                        tile.setHasRobber(td.hasRobber);
                    }
                }
            } else {
                for (HexTile tile : board.getAllTiles()) {
                    tile.setHasRobber(tile.getId() == dto.robberHexId);
                }
            }

            // 3. Reconstruct Contexts
            BoardContext boardContext = new BoardContext(board.getAllTiles(), board.getAllHarbors(), dto.robberHexId);

            PlayerContext playerContext = new PlayerContext(players);

            EconomyContext economyContext = new EconomyContext();
            try {
                java.lang.reflect.Field bankField = EconomyContext.class.getDeclaredField("bank");
                bankField.setAccessible(true);
                Map<ResourceType, Integer> bankMap = (Map<ResourceType, Integer>) bankField.get(economyContext);
                bankMap.clear();
                for (Map.Entry<String, Integer> entry : dto.bankResources.entrySet()) {
                    bankMap.put(ResourceType.valueOf(entry.getKey()), entry.getValue());
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }

            CardContext cardContext = new CardContext(dto.drawPile != null ? dto.drawPile : new ArrayList<>());
            if (dto.discardPile != null) {
                try {
                    java.lang.reflect.Field discardField = CardContext.class.getDeclaredField("discardPile");
                    discardField.setAccessible(true);
                    Deque<String> discardPileRef = (Deque<String>) discardField.get(cardContext);
                    discardPileRef.clear();
                    discardPileRef.addAll(dto.discardPile);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
            cardContext.setLongestRoadOwner(dto.longestRoadOwner);
            cardContext.setLargestArmyOwner(dto.largestArmyOwner);
            setPrivateField(cardContext, "knightCardsPlayed", dto.knightCardsPlayed);

            Deck deck = new Deck();
            try {
                java.lang.reflect.Field drawField = Deck.class.getDeclaredField("drawPile");
                drawField.setAccessible(true);
                Deque<ExperimentCard> drawPileRef = (Deque<ExperimentCard>) drawField.get(deck);
                drawPileRef.clear();
                if (dto.drawPile != null) {
                    for (String cardName : dto.drawPile) {
                        drawPileRef.add(createCardByName(cardName));
                    }
                }

                java.lang.reflect.Field discardField = Deck.class.getDeclaredField("discardPile");
                discardField.setAccessible(true);
                Deque<ExperimentCard> discardPileRef = (Deque<ExperimentCard>) discardField.get(deck);
                discardPileRef.clear();
                if (dto.discardPile != null) {
                    for (String cardName : dto.discardPile) {
                        discardPileRef.add(createCardByName(cardName));
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            List<Player> turnOrder = new ArrayList<>();
            for (String pName : dto.turnOrderNames) {
                Player p = playersByName.get(pName);
                if (p != null) {
                    turnOrder.add(p);
                }
            }
            
            TurnContext turnContext = new TurnContext(turnOrder);
            turnContext.setCurrentPlayerIndex(dto.currentPlayerIndex);
            turnContext.setSetupPhase(dto.isSetupPhase);
            turnContext.setFreeRoadsRemaining(dto.freeRoadsRemaining);
            turnContext.setDebugFreeBuild(dto.debugFreeBuild);

            // 4. Reconstruct and Wire TurnManager & other Managers
            DiceService diceService = facade.getDiceService();
            if (diceService == null) {
                diceService = new DiceService();
            }
            TimerService timerService = facade.getTimerService();
            if (timerService == null) {
                timerService = new TimerService();
            }

            TurnManager turnManager = new TurnManager(turnContext, diceService, timerService);

            // Restore rollPhase inside turnManager for all normal phases
            if (!dto.isSetupPhase) {
                RollPhase rp = new RollPhase(turnContext, diceService);
                setPrivateField(rp, "rolled", dto.rollPhaseRolled);
                setPrivateField(turnManager, "rollPhase", rp);
            }

            // Set current phase in TurnManager & TurnContext
            TurnPhase activePhase = null;
            if ("RollPhase".equals(dto.currentPhaseName)) {
                try {
                    java.lang.reflect.Field rollPhaseField = TurnManager.class.getDeclaredField("rollPhase");
                    rollPhaseField.setAccessible(true);
                    activePhase = (TurnPhase) rollPhaseField.get(turnManager);
                } catch (Exception ex) {
                    RollPhase rp = new RollPhase(turnContext, diceService);
                    setPrivateField(rp, "rolled", dto.rollPhaseRolled);
                    setPrivateField(turnManager, "rollPhase", rp);
                    activePhase = rp;
                }
            } else if ("TradePhase".equals(dto.currentPhaseName)) {
                TradePhase tp = new TradePhase(turnContext, timerService, turnManager::endTurn);
                setPrivateField(turnManager, "tradePhase", tp);
                activePhase = tp;
                
                // Mulai timer dengan sisa waktu yang tersimpan
                timerService.start(turnContext.getCurrentPlayer().getName(), dto.timerSecondsLeft, turnManager::endTurn);
            } else if ("SetupPhase".equals(dto.currentPhaseName)) {
                activePhase = turnManager.getSetupPhase();
            } else if ("EndPhase".equals(dto.currentPhaseName)) {
                try {
                    java.lang.reflect.Field endPhaseField = TurnManager.class.getDeclaredField("endPhase");
                    endPhaseField.setAccessible(true);
                    activePhase = (TurnPhase) endPhaseField.get(turnManager);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }

            if (activePhase != null) {
                turnContext.setCurrentPhase(activePhase);
            }

            // Create new managers to bind to the new contexts
            ProductionManager prodManager = new ProductionManager(board, economyContext, playerContext, boardContext);
            ScoreManager scoreManager = new ScoreManager(facade, board);
            BuildManager buildManager = new BuildManager(facade, board, scoreManager);
            RobberManager robberManager = new RobberManager(board, boardContext, playerContext, economyContext);
            TradeManager tradeManager = new TradeManager(facade, board);
            CardManager cardManager = new CardManager(cardContext, playerContext, turnContext, deck, facade);

            // Re-initialize GameFacade with all new instances
            facade.init(turnManager, prodManager, buildManager, cardManager, robberManager, tradeManager,
                    scoreManager, diceService, board);
            facade.setTimerService(timerService);
            facade.setDeck(deck);
            facade.setContexts(turnContext, boardContext, playerContext, economyContext, cardContext);

            // Re-initialize bot automation manager
            BotManager.init(facade);

            // Set longest/largest holders in facade
            if (dto.longestRoadOwner != null) {
                facade.setLongestRoadHolder(playersByName.get(dto.longestRoadOwner));
            }
            if (dto.largestArmyOwner != null) {
                facade.setLargestArmyHolder(playersByName.get(dto.largestArmyOwner));
            }

            System.out.println("[SaveLoadService] Game state successfully loaded and reconstructed from: " + filePath);
        } catch (Exception e) {
            System.err.println("[SaveLoadService] Error loading game: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Object getPrivateField(Object obj, String fieldName) {
        try {
            java.lang.reflect.Field field = obj.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(obj);
        } catch (Exception e) {
            try {
                java.lang.reflect.Field field = obj.getClass().getSuperclass().getDeclaredField(fieldName);
                field.setAccessible(true);
                return field.get(obj);
            } catch (Exception ex) {
                System.err.println("[SaveLoadService] Failed to get field: " + fieldName);
                return null;
            }
        }
    }
}
