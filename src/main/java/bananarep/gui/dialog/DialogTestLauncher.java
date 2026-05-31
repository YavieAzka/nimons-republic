package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.components.BananaButton;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.Bank;
import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.Player;
import bananarep.manager.CardManager;
import bananarep.manager.RobberManager;
import bananarep.model.board.HexTile;
import bananarep.model.board.ResourceType;
import bananarep.model.board.TerrainType;
import bananarep.model.card.*;
import bananarep.model.player.HumanPlayer;
import bananarep.model.player.PlayerColor;
import bananarep.context.*;
import bananarep.infra.GameFacade;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.List;
import java.util.Map;

public class DialogTestLauncher extends Application {
    private Stage stage;

    private static HumanPlayer makePlayer(String name, PlayerColor color) {
        HumanPlayer p = new HumanPlayer(name, color);
        p.addResource(ResourceType.WOOD, 3);
        p.addResource(ResourceType.BRICK, 2);
        p.addResource(ResourceType.WHEAT, 4);
        p.addResource(ResourceType.ORE, 1);
        p.addResource(ResourceType.BANANA, 2);
        return p;
    }

    private static HumanPlayer makePlayerWithCards(String name, PlayerColor color) {
        HumanPlayer p = makePlayer(name, color);
        p.addExperimentCardBoughtThisTurn(new KnightCard());
        p.addExperimentCardBoughtThisTurn(new VictoryPointCard());
        p.addExperimentCardBoughtThisTurn(new RoadBuildingCard());
        p.addExperimentCardBoughtThisTurn(new MonopolyCard());
        p.clearBoughtThisTurnFlags();
        p.addExperimentCardBoughtThisTurn(new KnightCard());
        p.addSecretVP(2);
        return p;
    }

    private static HexTile makeTile(int id) {
        return new HexTile(id, 5, TerrainType.FIELD, false);
    }

    private static CardManager makeDummyCardManager(HumanPlayer player) {
        CardContext cardCtx = new CardContext(List.of());
        PlayerContext pCtx = new PlayerContext(List.of(player));
        TurnContext turnCtx = new TurnContext(List.of(player));

        // Buat deck sederhana
        Deck deck = new Deck();

        // GameState minimal — stub semua method
        bananarep.interfaces.GameState gs = new bananarep.interfaces.GameState() {
            @Override
            public List<Player> getAllPlayers() {
                return List.of(player);
            }

            @Override
            public Bank getBank() {
                return null;
            }

            @Override
            public void logAction(String msg) {
                System.out.println("[GameState] " + msg);
            }

            @Override
            public boolean isDeckEmpty() {
                return false;
            }

            @Override
            public void drawDevelopmentCard(Player p) {
            }

            @Override
            public Player getLongestRoadHolder() {
                return null;
            }

            @Override
            public void setLongestRoadHolder(Player p) {
            }

            @Override
            public Player getLargestArmyHolder() {
                return null;
            }

            @Override
            public void setLargestArmyHolder(Player p) {
            }

            @Override
            public void buildRoad(Player p, String id) {
            }

            @Override
            public void buildSettlement(Player p, String id) {
            }

            @Override
            public void buildCity(Player p, String id) {
            }

            @Override
            public void buyDevelopmentCard(Player p) {
            }

            @Override
            public void moveRobber(Player p, String id) {
            }

            @Override
            public void stealResource(Player t, Player v) {
            }

            @Override
            public void endTurn(Player p) {
            }

            @Override
            public boolean maritimeTrade(Player p, ResourceType gt, int ga, ResourceType rt, int ra) {
                return true;
            }

            @Override
            public boolean isSetupPhase() {
                return false;
            }

            @Override
            public TurnContext getTurnContext() {
                return null;
            }
        };

        return new CardManager(cardCtx, pCtx, turnCtx, deck, gs) {
            @Override
            public boolean canPlayCard(Player p, ExperimentCard card) {
                // Di test: VP card = pasif, sisanya playable
                return !(card instanceof VictoryPointCard) && !p.isBoughtThisTurn(card);
            }
        };
    }

    // ── Dummy RobberManager ───────────────────────────────────────────────────
    private static RobberManager makeDummyRobberManager(HumanPlayer thief,
            HumanPlayer victim1,
            HumanPlayer victim2) {
        // Null-safe dummy — override getStealCandidates
        bananarep.model.board.Board dummyBoard = null;
        BoardContext boardCtx = new BoardContext(List.of(), List.of(), -1);
        PlayerContext pCtx = new PlayerContext(List.of(thief, victim1, victim2));
        EconomyContext econCtx = new EconomyContext();

        return new RobberManager(dummyBoard, boardCtx, pCtx, econCtx) {
            @Override
            public List<Player> getStealCandidates(HexTile tile, Player t) {
                return List.of(victim1, victim2);
            }
        };
    }

    // ─────────────────────────────────────────────────────────────────────────
    // JavaFX start
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public void init() {
        FontLoader.init();
    }

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        stage.setTitle("Dialog Test Launcher — Banana Republic Orang 4");
        stage.setWidth(900);
        stage.setHeight(600);

        // Root: StackPane supaya bisa overlay dialog di atas bg
        StackPane root = new StackPane();

        // Background sederhana (ocean blue biar mirip game)
        root.setStyle("-fx-background-color: #2E6FA0;");

        // Dummy game background label
        Label bgLabel = new Label("🗺  GAME BOARD  (placeholder)");
        bgLabel.setStyle("-fx-font-size: 24; -fx-text-fill: rgba(255,255,255,0.25); -fx-font-family: 'Pixelify Sans';");
        root.getChildren().add(bgLabel);

        // Panel tombol test di tengah
        VBox panel = buildTestPanel(root);
        StackPane.setAlignment(panel, Pos.CENTER);
        root.getChildren().add(panel);

        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
    }

    // ── Test Panel ────────────────────────────────────────────────────────────

    private VBox buildTestPanel(StackPane host) {
        VBox panel = new VBox(16);
        panel.setAlignment(Pos.CENTER);
        panel.setPadding(new Insets(32, 40, 32, 40));
        panel.setMaxWidth(480);
        panel.setStyle(
                "-fx-background-color: rgba(255,255,255,0.92);" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: " + BananaTheme.GOLD_HEX + ";" +
                        "-fx-border-width: 3;" +
                        "-fx-border-radius: 16;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 20, 0, 0, 6);");

        Label title = new Label("🧪  Dialog Preview");
        title.setFont(FontLoader.pixel(20));
        title.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        Label sub = new Label("Klik tombol untuk preview masing-masing dialog.");
        sub.setFont(FontLoader.inter(12));
        sub.setTextFill(Color.web("#9A8060"));

        // ── Tombol 1: Card Dialog ──────────────────────────────────────────
        BananaButton btnCard = new BananaButton("1. Experiment Cards Dialog");
        btnCard.setMaxWidth(Double.MAX_VALUE);
        btnCard.setOnAction(e -> {
            HumanPlayer p = makePlayerWithCards("PoopHead", PlayerColor.RED);
            CardManager cm = makeDummyCardManager(p);
            new CardDialogController(
                    host, cm, p,
                    () -> log("BUY CARD clicked"),
                    card -> log("PLAY CARD: " + card.getCardName()),
                    () -> log("CANCEL card dialog")).show();
        });

        // ── Tombol 2: Steal Dialog ─────────────────────────────────────────
        BananaButton btnSteal = new BananaButton("2. Resource Theft Dialog");
        btnSteal.setMaxWidth(Double.MAX_VALUE);
        btnSteal.setOnAction(e -> {
            HumanPlayer thief = makePlayer("PoopHead", PlayerColor.RED);
            HumanPlayer v1 = makePlayer("We da best", PlayerColor.BLUE);
            HumanPlayer v2 = makePlayer("PoppyHead", PlayerColor.YELLOW);
            RobberManager rm = makeDummyRobberManager(thief, v1, v2);
            HexTile tile = makeTile(5);
            new StealDialogController(
                    host, rm, thief, tile,
                    victim -> log("STEAL from: " + victim.getName()),
                    () -> log("CANCEL steal dialog")).show();
        });

        // ── Tombol 3: Discard Dialog ───────────────────────────────────────
        BananaButton btnDiscard = new BananaButton("3. Hand Limit Exceeded Dialog");
        btnDiscard.setMaxWidth(Double.MAX_VALUE);
        btnDiscard.setOnAction(e -> {
            HumanPlayer p = makePlayer("I farted", PlayerColor.GREEN);
            // Tambah resource supaya total > 7
            p.addResource(ResourceType.WOOD, 3);
            p.addResource(ResourceType.ORE, 3);
            // total = 3+2+4+1+2 + 3+3 = 18, harus discard 9
            // Re-buat dengan nilai exact
            HumanPlayer p2 = new HumanPlayer("I farted", PlayerColor.GREEN);
            p2.addResource(ResourceType.WOOD, 3);
            p2.addResource(ResourceType.BRICK, 3);
            p2.addResource(ResourceType.WHEAT, 3);
            p2.addResource(ResourceType.ORE, 3);
            p2.addResource(ResourceType.BANANA, 3);
            // total = 15, harus discard 7

            BoardContext bc = new BoardContext(List.of(), List.of(), -1);
            PlayerContext pc = new PlayerContext(List.of(p2));
            EconomyContext ec = new EconomyContext();
            RobberManager rm = new RobberManager(null, bc, pc, ec) {
                @Override
                public void executeDiscard(Player player, Map<ResourceType, Integer> toDiscard) {
                    log("DISCARD: " + toDiscard);
                }
            };

            new DiscardDialogController(
                    host, rm, p2, 7,
                    discardMap -> log("CONFIRM DISCARD: " + discardMap)).show();
        });

        // ── Tombol 4: Plugin Dialog ────────────────────────────────────────
        BananaButton btnPlugin = new BananaButton("4. Settings & Plugins Dialog");
        btnPlugin.setMaxWidth(Double.MAX_VALUE);
        btnPlugin.setOnAction(e -> {
            new PluginDialogController(
                    host, null, new Deck(), stage,
                    () -> log("CLOSE plugin dialog")).show();
        });

        // ── Tombol 4: Victory Dialog ───────────────────────────────────────
        BananaButton btnVictory = new BananaButton("5. Victory Dialog");
        btnVictory.setMaxWidth(Double.MAX_VALUE);
        btnVictory.setOnAction(e -> {
            HumanPlayer p = makePlayer("PoopHead", PlayerColor.RED);
            // Tambahkan 2 VP rahasia
            p.addSecretVP(2);
            p.addExperimentCardBoughtThisTurn(new VictoryPointCard());
            p.addExperimentCardBoughtThisTurn(new VictoryPointCard());

            new VictoryDialogController(
                    host, p,
                    8, // public VP
                    () -> log("CLAIM VICTORY!")).show();
        });

        // ── Tombol 6: Trade Dialog ──────────────────────────────────────────
        BananaButton btnTrade = new BananaButton("6. Trade Dialog");
        btnTrade.setMaxWidth(Double.MAX_VALUE);
        btnTrade.setOnAction(e -> {
            HumanPlayer thief = makePlayer("PoopHead", PlayerColor.RED);
            HumanPlayer v1 = makePlayer("We da best", PlayerColor.BLUE);
            HumanPlayer v2 = makePlayer("PoppyHead", PlayerColor.YELLOW);

            // Give them some resources so they can satisfy requests
            v1.addResource(ResourceType.WHEAT, 5);
            v2.addResource(ResourceType.BANANA, 5);

            GameFacade dummyFacade = GameFacade.getInstance();
            dummyFacade.reset();

            // Set up contexts so facade has players
            PlayerContext pCtx = new PlayerContext(List.of(thief, v1, v2));

            bananarep.interfaces.GameState dummyState = new bananarep.interfaces.GameState() {
                @Override
                public List<Player> getAllPlayers() {
                    return List.of(thief, v1, v2);
                }

                @Override
                public Bank getBank() {
                    return new Bank() {
                        @Override
                        public boolean hasResource(ResourceType r, int amt) {
                            return true;
                        }

                        @Override
                        public void takeResource(ResourceType r, int amt) {
                        }

                        @Override
                        public void returnResource(ResourceType r, int amt) {
                        }

                        @Override
                        public int getStock(ResourceType r) {
                            return 19;
                        }
                    };
                }

                @Override
                public void logAction(String msg) {
                    log(msg);
                }

                @Override
                public boolean isDeckEmpty() {
                    return false;
                }

                @Override
                public void drawDevelopmentCard(Player p) {
                }

                @Override
                public Player getLongestRoadHolder() {
                    return null;
                }

                @Override
                public void setLongestRoadHolder(Player p) {
                }

                @Override
                public Player getLargestArmyHolder() {
                    return null;
                }

                @Override
                public void setLargestArmyHolder(Player p) {
                }

                @Override
                public void buildRoad(Player p, String id) {
                }

                @Override
                public void buildSettlement(Player p, String id) {
                }

                @Override
                public void buildCity(Player p, String id) {
                }

                @Override
                public void buyDevelopmentCard(Player p) {
                }

                @Override
                public void moveRobber(Player p, String id) {
                }

                @Override
                public void stealResource(Player t, Player v) {
                }

                @Override
                public void endTurn(Player p) {
                }

                @Override
                public boolean maritimeTrade(Player p, ResourceType gt, int ga, ResourceType rt, int ra) {
                    return true;
                }

                @Override
                public boolean isSetupPhase() {
                    return false;
                }

                @Override
                public TurnContext getTurnContext() {
                    return null;
                }
            };

            bananarep.model.board.Board standardBoard = new bananarep.model.board.StandardMapGenerator()
                    .generateBoard();

            // Place building to unlock a couple of harbors for thief (e.g. Wood, general)
            int placedCount = 0;
            for (bananarep.model.board.Harbor h : standardBoard.getAllHarbors()) {
                int interId = h.getIntersectionIdA();
                bananarep.model.board.Intersection inter = standardBoard.getIntersectionById(interId);
                if (inter != null && inter.getBuilding() == null) {
                    inter.setBuilding(new bananarep.model.player.Watchtower(thief, interId));
                    placedCount++;
                    if (placedCount >= 3)
                        break;
                }
            }

            bananarep.manager.TradeManager tm = new bananarep.manager.TradeManager(
                    dummyState,
                    standardBoard);

            dummyFacade.init(null, null, null, null, null, tm, null, null, standardBoard);
            dummyFacade.setContexts(null, null, pCtx, null, null);

            new TradeDialogController(
                    host, dummyFacade, thief,
                    () -> log("TRADE completed successfully")).show();
        });

        Label hint = new Label("Output aksi ada di console (System.out).");
        hint.setFont(FontLoader.inter(11));
        hint.setTextFill(Color.web("#B0A080"));

        panel.getChildren().addAll(title, sub, btnCard, btnSteal, btnDiscard, btnPlugin, btnVictory, btnTrade, hint);
        return panel;
    }

    private void log(String msg) {
        System.out.println("[DialogTest] " + msg);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
