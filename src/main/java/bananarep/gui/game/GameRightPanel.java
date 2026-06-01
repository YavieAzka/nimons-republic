package bananarep.gui.game;

import java.util.List;
import java.util.Map;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.Player;
import bananarep.model.board.ResourceType;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

/**
 * Panel kanan GameScreen: Current State, Activity Log, Bank, Player Cards.
 *
 * Bank row:
 *   [Bank.png large] [Wood▣] [Wheat▣] [Banana▣]
 *                    [Brick▣] [Ore▣]  [CardIcon▣]
 *
 * Each player card:
 *   [avatar]  PlayerName
 *             [?▣ blue]  [CardIcon▣ purple]  [VPIcon▣ yellow]  [RoadIcon▣ plain]
 *
 * Every ▣ = rounded square + darker circle badge top-right with count.
 */
public class GameRightPanel {

    // ── Colours ───────────────────────────────────────────────────────────────
    private static final String PANEL_BG   = "#FDF6E3";
    private static final String PANEL_DARK = "#2a3a5c";
    private static final String BORDER_COL = "#C8A83A";
    private static final String TEXT_DARK  = "#3B2B0F";

    // Square fill colours per icon type
    private static final String SQ_BLUE   = "#4A8FD4";   // ? (resources) — blue
    private static final String SQ_PURPLE = "#C084FC";   // CardIcon — light purple border/bg
    private static final String SQ_YELLOW = "#F5C842";   // VictoryPoints — gold/yellow
    private static final String SQ_PLAIN  = "#E8DCC8";   // RoadIcon — plain parchment

    // Badge colours (darker shade of the square)
    private static final String BADGE_BLUE   = "#1A5FA8";
    private static final String BADGE_PURPLE = "#7C3AED";
    private static final String BADGE_YELLOW = "#B8860B";
    private static final String BADGE_PLAIN  = "#8B7355";
    private static final String BADGE_BROWN  = "#7A5C1E";  // bank resource badges

    // ── Root ──────────────────────────────────────────────────────────────────
    private final VBox root;

    // ── Live-update nodes ─────────────────────────────────────────────────────
    private VBox activityLog;
    private VBox playerCardsContainer;

    private GameStateCard stateCard;

    // ── Bank badge labels (order: Wood, Wheat, Banana, Brick, Ore, Card) ──────
    private final Label[] bankBadges = new Label[6];

    // ================================================================
    // Constructor
    // ================================================================

    public GameRightPanel() {
        root = new VBox(10);
        root.setPrefWidth(310);
        root.setMinWidth(290);
        root.setMaxWidth(340);
        root.setPadding(new Insets(14));
        root.setStyle("-fx-background-color: " + PANEL_DARK + ";");

        // 1. Buat objek komponen UI barunya terlebih dahulu
        stateCard = new GameStateCard();

        // 2. Masukkan objek stateCard tersebut langsung ke dalam urutan layout
        root.getChildren().addAll(
            stateCard,  // <--- Gantikan buildGameStateCard() dengan ini
            buildCard("ACTIVITY LOG", buildActivityLog()),
            buildBankCard(),
            buildPlayerCardsSection()
        );
    }

    public VBox getRoot() { return root; }
    public GameStateCard getStateCard() { return stateCard; }
    // ================================================================
    // 1. Game-state card
    // ================================================================


    public void setGameInstruction(String text) {
        if (stateCard != null) stateCard.setInstruction(text);
    }

    public void setDiceAnimation(String text) {
        if (stateCard != null) stateCard.setDiceVisual(text);
    }

    // ================================================================
    // 2. Activity log
    // ================================================================

    private VBox buildActivityLog() {
        activityLog = new VBox(4);
        activityLog.setPadding(new Insets(4));

        ScrollPane scroll = new ScrollPane(activityLog);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(110);
        scroll.setMaxHeight(110);
        scroll.setStyle(
            "-fx-background: transparent;" +
            "-fx-background-color: transparent;" +
            "-fx-border-color: transparent;"
        );
        return new VBox(scroll);
    }

    public void addLog(String text, Color color) {
        Label l = new Label("• " + text);
        l.setFont(FontLoader.inter(10));
        String hex = toHex(color);
        l.setStyle("-fx-text-fill: " + hex + "; -fx-font-weight: bold;");
        l.setWrapText(true);
        Platform.runLater(() -> {
            activityLog.getChildren().add(0, l);
            if (activityLog.getChildren().size() > 50)
                activityLog.getChildren().remove(50, activityLog.getChildren().size());
        });
    }

    /**
     * Adds a rich log entry with icons.
     * Format: {playerName} gained {amount} {resourceIcon}
     */
    public void addRichLog(String playerName, Color playerColor, Map<String, Integer> resources) {
        Platform.runLater(() -> {
            HBox row = new HBox(0);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(2, 0, 2, 0));

            Label nameLabel = new Label(playerName);
            nameLabel.setFont(FontLoader.interBold(10));
            nameLabel.setStyle("-fx-text-fill: " + toHex(playerColor) + ";");

            Label actionLabel = new Label(" gained ");
            actionLabel.setFont(FontLoader.inter(10));
            actionLabel.setStyle("-fx-text-fill: #3B2B0F;");

            row.getChildren().addAll(nameLabel, actionLabel);

            int count = 0;
            for (Map.Entry<String, Integer> entry : resources.entrySet()) {
                if (count > 0) {
                    Label comma = new Label(", ");
                    comma.setFont(FontLoader.inter(10));
                    comma.setStyle("-fx-text-fill: #3B2B0F;");
                    row.getChildren().add(comma);
                }

                Label amt = new Label(String.valueOf(entry.getValue()) + " ");
                amt.setFont(FontLoader.interBold(10));
                amt.setStyle("-fx-text-fill: #3B2B0F;");

                String iconPath = getResourceIconPath(entry.getKey());
                ImageView icon = loadIcon(iconPath, 14);

                row.getChildren().addAll(amt, icon);
                count++;
            }

            activityLog.getChildren().add(0, row);
            if (activityLog.getChildren().size() > 50)
                activityLog.getChildren().remove(50, activityLog.getChildren().size());
        });
    }

    private String getResourceIconPath(String type) {
        return switch (type.toUpperCase()) {
            case "WOOD" -> "/assets/icons/resources/Wood.png";
            case "BRICK" -> "/assets/icons/resources/Brick.png";
            case "WHEAT" -> "/assets/icons/resources/Wheat.png";
            case "ORE", "ROCK" -> "/assets/icons/resources/Rock.png";
            case "BANANA" -> "/assets/icons/resources/Banana.png";
            default -> "/assets/icons/others/CardIcon.png";
        };
    }

    // ================================================================
    // 3. Bank card
    //
    //  [Bank.png] [Wood▣] [Wheat▣] [Banana▣]
    //             [Brick▣][Ore▣]   [Card▣]
    //
    //  Each ▣ is a resource square with a colored badge showing stock count.
    //  Bank.png fills the tall left cell spanning both rows.
    // ================================================================

    private VBox buildBankCard() {
        // Larger bank logo for the full left side
        ImageView bankLogo = loadIcon("/assets/buildings/bank/Bank.png", 75);

        String[] iconPaths = {
            "/assets/icons/resources/Wood.png",
            "/assets/icons/resources/Wheat.png",
            "/assets/icons/resources/Banana.png",
            "/assets/icons/resources/Brick.png",
            "/assets/icons/resources/Rock.png",
            "/assets/icons/others/CardIcon.png",
        };
        String[] sqFills = {
            "#EDE0C4",  // Wood
            "#F5EDD6",  // Wheat
            "#FFF5CC",  // Banana
            "#F0D4B4",  // Brick
            "#E8E8F0",  // Ore
            "#F0E0FF",  // Card
        };
        String[] sqBorders = {
            "#B8956A",  // Wood
            "#D4B84A",  // Wheat
            "#E8C840",  // Banana
            "#C87840",  // Brick
            "#A0A0B0",  // Ore
            "#C084FC",  // Card
        };
        String[] badgeColors = {
            "#8B6340",  // Wood
            "#A08020",  // Wheat
            "#C8A000",  // Banana
            "#A05020",  // Brick
            "#707090",  // Ore
            "#7C3AED",  // Card
        };

        GridPane grid = new GridPane();
        grid.setHgap(5);
        grid.setVgap(5);
        grid.setAlignment(Pos.CENTER);

        for (int i = 0; i < iconPaths.length; i++) {
            Label[] ref = new Label[1];
            StackPane sq = buildSquareWithRef(
                iconPaths[i], null,
                sqFills[i], sqBorders[i], badgeColors[i], 0, ref
            );
            bankBadges[i] = ref[0];
            grid.add(sq, i % 3, i / 3);
        }

        // Colored container for the resources
        StackPane gridContainer = new StackPane(grid);
        gridContainer.setPadding(new Insets(10));
        gridContainer.setStyle("-fx-background-color: #E8D090; -fx-background-radius: 8; " +
                             "-fx-border-color: #B8956A; -fx-border-radius: 8; -fx-border-width: 1;");
        HBox.setHgrow(gridContainer, Priority.ALWAYS);

        HBox content = new HBox(12);
        content.setAlignment(Pos.CENTER_LEFT);
        content.getChildren().addAll(bankLogo, gridContainer);

        // Manual card build to avoid the "BANK" title
        VBox card = new VBox(content);
        card.setPadding(new Insets(12));
        card.setStyle(
            "-fx-background-color: " + PANEL_BG + ";" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: " + BORDER_COL + ";" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1.5;"
        );
        return card;
    }

    /**
     * Updates the bank display using EconomyContext for resources and deckSize for cards.
     */
    public void updateBank(bananarep.context.EconomyContext economy, int deckSize) {
        if (economy == null) return;
        Platform.runLater(() -> {
            int[] stocks = {
                economy.getBankAmount(ResourceType.WOOD),
                economy.getBankAmount(ResourceType.WHEAT),
                economy.getBankAmount(ResourceType.BANANA),
                economy.getBankAmount(ResourceType.BRICK),
                economy.getBankAmount(ResourceType.ORE),
                deckSize
            };
            for (int i = 0; i < bankBadges.length; i++) {
                if (bankBadges[i] != null) bankBadges[i].setText(String.valueOf(stocks[i]));
            }
        });
    }

    // ================================================================
    // 4. Players section
    // ================================================================

    private VBox buildPlayerCardsSection() {
        playerCardsContainer = new VBox(6);
        return playerCardsContainer;
    }

    public void updatePlayerCards(List<Player> players, Player activePlayer,
                                   Map<String, Image> minionImages,
                                   GameBoardRenderer renderer) {
        Platform.runLater(() -> {
            playerCardsContainer.getChildren().clear();
            for (Player p : players) {
                playerCardsContainer.getChildren().add(
                    buildPlayerCard(p, activePlayer, minionImages, renderer)
                );
            }
        });
    }

    // ================================================================
    // Player card
    //
    //  ┌──────────────────────────────────────────┐
    //  │ [avatar]  PlayerName                     │
    //  │           [?blue▣] [card▣] [vp▣] [road▣] │
    //  └──────────────────────────────────────────┘
    // ================================================================

    private javafx.scene.Node buildPlayerCard(Player p, Player activePlayer,
                                  Map<String, Image> minionImages,
                                  GameBoardRenderer renderer) {
        boolean isActive = activePlayer != null &&
                           activePlayer.getName().equals(p.getName());

        // ── Inner HBox (avatar + info) ────────────────────────────
        HBox inner = new HBox(10);
        inner.setPadding(new Insets(8, 10, 8, 10));
        inner.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(inner, Priority.ALWAYS);

        if (isActive) {
            inner.setStyle(
                "-fx-background-color: #FFF2C0;" +
                "-fx-background-radius: 10;" +
                "-fx-border-color: #E67E22;" +
                "-fx-border-radius: 10;" +
                "-fx-border-width: 2;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(230,126,34,0.35), 6, 0, 0, 0);"
            );
        } else {
            inner.setStyle(
                "-fx-background-color: " + PANEL_BG + ";" +
                "-fx-background-radius: 10;" +
                "-fx-border-color: " + BORDER_COL + ";" +
                "-fx-border-radius: 10;" +
                "-fx-border-width: 1.5;"
            );
        }

        // ── Avatar ────────────────────────────────────────────────
        javafx.scene.Node avatar = buildAvatar(p, minionImages, renderer);

        // ── Right side: name + squares ────────────────────────────
        VBox rightSide = new VBox(5);
        HBox.setHgrow(rightSide, Priority.ALWAYS);

        Label nameLabel = new Label(p.getName());
        nameLabel.setFont(FontLoader.pixel(10));
        nameLabel.setTextFill(Color.web(isActive ? "#E67E22" : TEXT_DARK));

        HBox squaresRow = buildPlayerSquaresRow(p, renderer);
        rightSide.getChildren().addAll(nameLabel, squaresRow);
        inner.getChildren().addAll(avatar, rightSide);

        // ── VP Badge (Top Right) ──────────────────────────────────
        int vp = safeVictoryPoints(p);
        Color pCol = renderer.playerColor(p);
        // Interpolate heavily with white (70%) for a very soft pastel look
        Color pastel = pCol.interpolate(Color.WHITE, 0.70);
        String pastelHex = toHex(pastel);

        Label vpPill = new Label("VP: " + vp);
        vpPill.setFont(FontLoader.interBold(8));
        vpPill.setPadding(new Insets(2, 6, 2, 6));
        vpPill.setStyle(
            "-fx-background-color: " + pastelHex + ";" +
            "-fx-background-radius: 10;" +
            "-fx-text-fill: " + TEXT_DARK + ";" +
            "-fx-font-weight: bold;" +
            "-fx-border-color: " + BORDER_COL + ";" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 0.8;"
        );

        StackPane wrapper = new StackPane(inner);
        StackPane.setAlignment(vpPill, Pos.TOP_RIGHT);
        // Positioned inside the container at the top right
        vpPill.setTranslateX(-6);
        vpPill.setTranslateY(6);
        wrapper.getChildren().add(vpPill);

        return wrapper;
    }

    private javafx.scene.Node buildAvatar(Player p, Map<String, Image> minionImages,
                                           GameBoardRenderer renderer) {
        Image img = minionImages != null ? minionImages.get(p.getColor().name()) : null;
        if (img != null) {
            ImageView iv = new ImageView(img);
            iv.setFitWidth(40); iv.setFitHeight(40);
            iv.setPreserveRatio(true);
            return iv;
        }
        return new Circle(20, renderer.playerColor(p));
    }

    // ================================================================
    // Player squares row
    //
    //  [? blue]      — total resources (blue bg, dark-blue badge)
    //  [CardIcon]    — dev cards held (purple border/bg, purple badge)
    //  [VPIcon]      — victory points (yellow bg, gold badge)
    //  [RoadIcon]    — longest road (plain, brown badge; dim if not held)
    // ================================================================

    private HBox buildPlayerSquaresRow(Player p, GameBoardRenderer renderer) {
        HBox row = new HBox(5);
        row.setAlignment(Pos.CENTER_LEFT);

        int totalRes  = safeTotalResources(p);
        int devCards  = safeDevCardCount(p);
        int knights   = safeKnightCardsPlayed(p);

        // [1] ? square — blue bg, shows total resources
        StackPane resSq = buildSquare(null, "?", SQ_BLUE, BADGE_BLUE, totalRes);
        row.getChildren().add(resSq);

        // [2] CardIcon square — purple tint, shows dev card count
        StackPane cardSq = buildSquare(
            "/assets/icons/others/CardIcon.png", null,
            SQ_PURPLE, BADGE_PURPLE, devCards
        );
        setSquareBorder(cardSq, "#C084FC");
        row.getChildren().add(cardSq);

        // [3] KnightIcon square — purple-tinted, shows knight cards played
        StackPane knightSq = buildSquare(
            "/assets/icons/others/KnightIcon.png", null,
            "#EDE8F5", BADGE_PURPLE, knights
        );
        setSquareBorder(knightSq, "#B09FD8");
        row.getChildren().add(knightSq);

        // [4] RoadIcon square — shows each player's longest road stat
        int roadLen = p.getLongestRoadLength();
        boolean holdsRoadAchievement = p.hasLongestRoad();
        
        StackPane roadSq = buildSquare(
            "/assets/icons/others/RoadIcon.png", null,
            SQ_PLAIN, BADGE_PLAIN, roadLen
        );
        // We no longer dim it (!hasRoad) because the user wants it as a visible stat.
        // Instead, we highlight the actual achievement holder.
        if (holdsRoadAchievement) {
            setSquareBorder(roadSq, BADGE_YELLOW); // Use golden-yellow border
        }
        row.getChildren().add(roadSq);

        return row;
    }

    // ================================================================
    // Core square builder
    //
    //  ┌─────────┐  ← rounded Rectangle (squareFill)
    //  │  icon   │ ●← badge circle (badgeColor) with count label
    //  │ or "?"  │
    //  └─────────┘
    //
    //  Size: 34×34  Badge radius: 8px  Icon: 18px
    // ================================================================

    private StackPane buildSquare(String iconPath, String textFallback,
                                   String squareFill, String badgeColor,
                                   int count) {
        final double SIZE = 34;
        final double BADGE_R = 8;

        // Background rounded square
        Rectangle bg = new Rectangle(SIZE, SIZE);
        bg.setArcWidth(8); bg.setArcHeight(8);
        bg.setFill(Color.web(squareFill));
        bg.setStroke(Color.web(BORDER_COL));
        bg.setStrokeWidth(1.2);

        // Icon or "?" text
        javafx.scene.Node iconNode;
        if (iconPath != null) {
            iconNode = loadIcon(iconPath, 20);
        } else {
            Label q = new Label(textFallback != null ? textFallback : "?");
            q.setFont(FontLoader.interBold(16));
            // White text on coloured backgrounds
            q.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
            iconNode = q;
        }
        StackPane.setAlignment(iconNode, Pos.CENTER);

        // Badge
        Circle badgeCircle = new Circle(BADGE_R, Color.web(badgeColor));
        badgeCircle.setStroke(Color.web(PANEL_BG));
        badgeCircle.setStrokeWidth(1.0);

        Label badgeLabel = new Label(String.valueOf(count));
        badgeLabel.setFont(FontLoader.interBold(9));
        badgeLabel.setStyle("-fx-text-fill: white;");

        StackPane badge = new StackPane(badgeCircle, badgeLabel);
        badge.setPrefSize(BADGE_R * 2, BADGE_R * 2);
        badge.setMaxSize(BADGE_R * 2, BADGE_R * 2);
        badge.setAlignment(Pos.CENTER);
        StackPane.setAlignment(badge, Pos.TOP_RIGHT);
        badge.setTranslateX(6);
        badge.setTranslateY(-6);

        StackPane square = new StackPane();
        square.setPrefSize(SIZE, SIZE);
        square.setMaxSize(SIZE, SIZE);
        square.getChildren().addAll(bg, iconNode, badge);
        return square;
    }

    /**
     * Same as buildSquare but also writes the badge Label into {@code labelOut[0]}.
     * Use this whenever you need to update the count later without fragile child-index lookup.
     */
    private StackPane buildSquareWithRef(String iconPath, String textFallback,
                                          String squareFill, String borderColor,
                                          String badgeColor,
                                          int count, Label[] labelOut) {
        final double SIZE = 34;
        final double BADGE_R = 8;

        Rectangle bg = new Rectangle(SIZE, SIZE);
        bg.setArcWidth(8); bg.setArcHeight(8);
        bg.setFill(Color.web(squareFill));
        bg.setStroke(Color.web(borderColor));
        bg.setStrokeWidth(1.8);

        javafx.scene.Node iconNode;
        if (iconPath != null) {
            iconNode = loadIcon(iconPath, 20);
        } else {
            Label q = new Label(textFallback != null ? textFallback : "?");
            q.setFont(FontLoader.interBold(16));
            q.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
            iconNode = q;
        }
        StackPane.setAlignment(iconNode, Pos.CENTER);

        Circle badgeCircle = new Circle(BADGE_R, Color.web(badgeColor));
        badgeCircle.setStroke(Color.web(PANEL_BG));
        badgeCircle.setStrokeWidth(1.0);

        Label badgeLabel = new Label(String.valueOf(count));
        badgeLabel.setFont(FontLoader.interBold(9));
        badgeLabel.setStyle("-fx-text-fill: white;");

        // ── Hand the reference back to the caller ──────────────────
        if (labelOut != null && labelOut.length > 0) labelOut[0] = badgeLabel;

        StackPane badge = new StackPane(badgeCircle, badgeLabel);
        badge.setPrefSize(BADGE_R * 2, BADGE_R * 2);
        badge.setMaxSize(BADGE_R * 2, BADGE_R * 2);
        badge.setAlignment(Pos.CENTER);
        StackPane.setAlignment(badge, Pos.TOP_RIGHT);
        badge.setTranslateX(6);
        badge.setTranslateY(-6);

        StackPane square = new StackPane();
        square.setPrefSize(SIZE, SIZE);
        square.setMaxSize(SIZE, SIZE);
        square.getChildren().addAll(bg, iconNode, badge);
        return square;
    }

    /** Override the square's Rectangle border colour. */
    private void setSquareBorder(StackPane square, String colorHex) {
        try {
            ((Rectangle) square.getChildren().get(0)).setStroke(Color.web(colorHex));
            ((Rectangle) square.getChildren().get(0)).setStrokeWidth(2.0);
        } catch (Exception ignored) {}
    }

    // ================================================================
    // Generic card wrapper
    // ================================================================

    private VBox buildCard(String title, javafx.scene.Node content) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(10, 12, 10, 12));
        card.setStyle(
            "-fx-background-color: " + PANEL_BG + ";" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: " + BORDER_COL + ";" +
            "-fx-border-radius: 10;" +
            "-fx-border-width: 1.5;"
        );
        card.getChildren().addAll(panelTitle(title), content);
        return card;
    }

    private Label panelTitle(String text) {
        Label l = new Label(text);
        l.setFont(FontLoader.pixel(9));
        l.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        return l;
    }

    // ================================================================
    // Icon loader
    // ================================================================

    private ImageView loadIcon(String path, double size) {
        try {
            var s = GameRightPanel.class.getResourceAsStream(path);
            if (s != null) {
                ImageView iv = new ImageView(new Image(s));
                iv.setFitWidth(size); iv.setFitHeight(size);
                iv.setPreserveRatio(true);
                return iv;
            }
        } catch (Exception ignored) {}
        ImageView fallback = new ImageView();
        fallback.setFitWidth(size); fallback.setFitHeight(size);
        return fallback;
    }

    // ================================================================
    // Safe Player data reads (reflection fallbacks so it compiles even
    // if the impl doesn't yet have all methods)
    // ================================================================

    private int safeTotalResources(Player p) {
        return p.getTotalResourceCount();
    }

    private int safeDevCardCount(Player p) {
        try {
            return p.getExperimentCardsInHand().size();
        } catch (Exception e) { return 0; }
    }

    private int safeKnightCardsPlayed(Player p) {
        for (String m : new String[]{"getKnightCardsPlayed", "getKnightsPlayed", "getKnightCount"}) {
            try {
                Object r = p.getClass().getMethod(m).invoke(p);
                if (r instanceof Integer i) return i;
            } catch (Exception ignored) {}
        }
        return 0;
    }

    private int safeVictoryPoints(Player p) {
        // Public victory points: buildings + achievements
        int vp = p.getBuildingVP();
        if (p.hasLongestRoad()) vp += 2;
        if (p.hasLargestArmy()) vp += 2;
        return vp;
    }

    // ================================================================
    // Utility
    // ================================================================

    private static String toHex(Color c) {
        return String.format("#%02X%02X%02X",
            (int)(c.getRed()   * 255),
            (int)(c.getGreen() * 255),
            (int)(c.getBlue()  * 255));
    }
}