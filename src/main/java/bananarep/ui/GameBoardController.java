package bananarep.ui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import bananarep.infra.GameEvent;
import bananarep.infra.GameEvent.EventType;
import bananarep.infra.GameEventBus;
import bananarep.infra.GameEventBus.SubscriptionToken;
import bananarep.infra.GameFacade;
import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;
import bananarep.model.board.ResourceType;
import bananarep.model.board.TerrainType;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

public class GameBoardController {

    // ── FXML ──────────────────────────────────────
    @FXML private Label    activePlayerLabel;
    @FXML private Label    timerLabel;
    @FXML private Label    phaseLabel;
    @FXML private VBox     playerCardsContainer;
    @FXML private Canvas   boardCanvas;
    @FXML private StackPane boardContainer;
    @FXML private AnchorPane boardOverlay;
    @FXML private Label    woodCount;
    @FXML private Label    brickCount;
    @FXML private Label    wheatCount;
    @FXML private Label    oreCount;
    @FXML private Label    bananaCount;
    @FXML private Label    cardCountLabel;
    @FXML private Label    vpLabel;
    @FXML private Button   rollDiceButton;
    @FXML private Button   tradeButton;
    @FXML private Button   buildRoadButton;
    @FXML private Button   buildWatchtowerButton;
    @FXML private Button   upgradeLabButton;
    @FXML private Button   buyCardButton;
    @FXML private Button   endTurnButton;
    @FXML private Label    statusLabel;

    // ── Dependencies ──────────────────────────────
    private final GameFacade   facade = GameFacade.getInstance();
    private final GameEventBus bus    = GameEventBus.getInstance();
    private Board board;
    private final List<SubscriptionToken> tokens = new ArrayList<>();

    // ── Hex rendering — dihitung ulang saat resize ─
    private static final double HEX_SIZE_BASE          = 56.0;
    private static final double INTERSECTION_HIT_RADIUS = 14.0;

    // Nilai aktif — di-update saat resize
    private double hexSize     = HEX_SIZE_BASE;
    private double boardOriginX = 400;
    private double boardOriginY = 300;

    // ── Click mode ────────────────────────────────
    private enum ClickMode { NONE, PLACE_SETTLEMENT, PLACE_ROAD, MOVE_ROBBER }
    private ClickMode clickMode = ClickMode.NONE;

    // ── Warna pemain ──────────────────────────────
    private static final Map<String, Color> PLAYER_COLORS = new LinkedHashMap<>();
    static {
        PLAYER_COLORS.put("RED",    Color.web("#E53935"));
        PLAYER_COLORS.put("BLUE",   Color.web("#1E88E5"));
        PLAYER_COLORS.put("GREEN",  Color.web("#43A047"));
        PLAYER_COLORS.put("YELLOW", Color.web("#FDD835"));
    }

    // ── Image cache ───────────────────────────────
    private final Map<TerrainType, Image> terrainImages = new EnumMap<>(TerrainType.class);

    // ═══════════════════════════════════════════════
    // Inisiasi
    // ═══════════════════════════════════════════════

    @FXML
    public void initialize() {
        loadImages();
        subscribeToEvents();
        setupOverlayClickHandler();
        setupResizeListener();
        updateButtonStates(false);
        statusLabel.setText("Waiting for game to start...");
    }

    public void setBoard(Board board) {
        this.board = board;
        Platform.runLater(() -> {
            recalculateLayout();
            renderBoard();
        });
    }

    // ── Resize listener ──────────────────────────

    private void setupResizeListener() {
        // Saat ukuran boardContainer berubah (window di-resize/maximize),
        // resize canvas dan render ulang board
        boardContainer.widthProperty().addListener((obs, oldW, newW) -> onContainerResized());
        boardContainer.heightProperty().addListener((obs, oldH, newH) -> onContainerResized());
    }

    private void onContainerResized() {
        double w = boardContainer.getWidth();
        double h = boardContainer.getHeight();
        if (w <= 0 || h <= 0) return;

        // Resize canvas agar mengisi container sepenuhnya
        boardCanvas.setWidth(w);
        boardCanvas.setHeight(h);
        boardOverlay.setPrefWidth(w);
        boardOverlay.setPrefHeight(h);

        recalculateLayout();
        if (board != null) renderBoard();
    }

    /**
     * Hitung hexSize dan origin agar papan selalu terpusat dan muat di canvas.
     * Papan Banana Republic: lebar ~5 hex, tinggi ~5 hex (ring-2).
     */
    private void recalculateLayout() {
        double w = boardCanvas.getWidth();
        double h = boardCanvas.getHeight();
        if (w <= 0 || h <= 0) return;

        // Pointy-top hex: lebar tile = sqrt(3)*size, tinggi tile = 2*size
        // Board ring-2 (5 tile lebar, 5 tile tinggi dengan offset):
        //   total lebar ≈ sqrt(3) * size * 5
        //   total tinggi ≈ size * 1.5 * 4 + size * 2 = size * 8
        // Padding 12% sisi kiri-kanan dan atas-bawah
        double sizeByWidth  = (w * 0.88) / (Math.sqrt(3) * 5.0);
        double sizeByHeight = (h * 0.88) / 8.0;
        hexSize = Math.min(sizeByWidth, sizeByHeight);
        hexSize = Math.max(hexSize, 20.0);

        boardOriginX = w / 2.0;
        boardOriginY = h / 2.0;
    }

    // ═══════════════════════════════════════════════
    // Event Bus
    // ═══════════════════════════════════════════════

    private void subscribeToEvents() {
        tokens.add(bus.subscribe(EventType.TURN_STARTED,     e -> Platform.runLater(() -> onTurnStarted(e))));
        tokens.add(bus.subscribe(EventType.TURN_ENDED,       e -> Platform.runLater(() -> onTurnEnded(e))));
        tokens.add(bus.subscribe(EventType.DICE_ROLLED,      e -> Platform.runLater(() -> onDiceRolled(e))));
        tokens.add(bus.subscribe(EventType.DICE_SEVEN_ROLLED,e -> Platform.runLater(() -> onDiceSeven(e))));
        tokens.add(bus.subscribe(EventType.TIMER_TICK,       e -> Platform.runLater(() -> onTimerTick(e))));
        tokens.add(bus.subscribe(EventType.TIMER_EXPIRED,    e -> Platform.runLater(() -> onTimerExpired(e))));
        tokens.add(bus.subscribe(EventType.RESOURCE_PRODUCED,e -> Platform.runLater(() -> updateResourceHUD())));
        tokens.add(bus.subscribe(EventType.SETTLEMENT_BUILT, e -> Platform.runLater(() -> onBuildingPlaced(e))));
        tokens.add(bus.subscribe(EventType.CITY_BUILT,       e -> Platform.runLater(() -> onBuildingPlaced(e))));
        tokens.add(bus.subscribe(EventType.ROAD_BUILT,       e -> Platform.runLater(() -> onRoadBuilt())));
        tokens.add(bus.subscribe(EventType.ROBBER_MOVED,     e -> Platform.runLater(() -> onRobberMoved())));
        tokens.add(bus.subscribe(EventType.TRADE_ACCEPTED,   e -> Platform.runLater(() -> {
            updateResourceHUD();
            updatePlayerCards();
            statusLabel.setText("Trade executed successfully!");
        })));
        tokens.add(bus.subscribe(EventType.VICTORY_DECLARED, e -> Platform.runLater(() -> onVictory(e))));
    }

    public void dispose() {
        bus.unsubscribeAll(tokens);
        tokens.clear();
    }

    // ── Event handlers ───────────────────────────

    private void onTurnStarted(GameEvent e) {
        activePlayerLabel.setText(e.getSource() + "'s Turn");
        phaseLabel.setText("ROLL");
        statusLabel.setText("Roll the dice to start your turn.");
        updateButtonStates(false);
        rollDiceButton.setDisable(false);
        renderBoard();
        updateResourceHUD();
        updatePlayerCards();
    }

    private void onTurnEnded(GameEvent e) {
        updateButtonStates(false);
        statusLabel.setText("Turn ended. Waiting...");
    }

    private void onDiceRolled(GameEvent e) {
        int total = (int) e.getPayload();
        phaseLabel.setText("BUILD / TRADE");
        statusLabel.setText("Rolled " + total + "! Resources distributed.");
        rollDiceButton.setDisable(true);
        enableBuildAndTradeButtons();
        updateResourceHUD();
    }

    private void onDiceSeven(GameEvent e) {
        phaseLabel.setText("ROBBER");
        statusLabel.setText("Rolled 7! Move the Purple Nimon.");
        rollDiceButton.setDisable(true);
        clickMode = ClickMode.MOVE_ROBBER;
    }

    private void onTimerTick(GameEvent e) {
        int remaining = (int) e.getPayload();
        timerLabel.setText(String.valueOf(remaining));
        timerLabel.setStyle(remaining < 15
            ? "-fx-text-fill: #E53935; -fx-font-weight: bold;"
            : "-fx-text-fill: white;");
    }

    private void onTimerExpired(GameEvent e) {
        statusLabel.setText("Time's up! Turn ended automatically.");
        timerLabel.setText("0");
    }

    private void onBuildingPlaced(GameEvent e) {
        renderBoard();
        updateResourceHUD();
        updatePlayerCards();
        statusLabel.setText("Building placed!");
        clickMode = ClickMode.NONE;
    }

    private void onRoadBuilt() {
        renderBoard();
        updateResourceHUD();
        statusLabel.setText("Road built!");
        clickMode = ClickMode.NONE;
    }

    private void onRobberMoved() {
        renderBoard();
        statusLabel.setText("Purple Nimon moved!");
        clickMode = ClickMode.NONE;
        enableBuildAndTradeButtons();
    }

    private void onVictory(GameEvent e) {
        updateButtonStates(false);
        statusLabel.setText("🎉 " + e.getPayload() + " WINS!");
        phaseLabel.setText("GAME OVER");
    }

    // ═══════════════════════════════════════════════
    // Tombol aksi
    // ═══════════════════════════════════════════════

    @FXML private void handleRollDice() {
        facade.rollDice(facade.getCurrentPlayer(), 0, 0);
    }

    @FXML private void handleTrade() {
        statusLabel.setText("Opening trade dialog...");
        Player activePlayer = facade.getCurrentPlayer();
        if (activePlayer == null) return;
        new bananarep.gui.dialog.TradeDialogController(
            boardContainer,
            facade,
            activePlayer,
            () -> {
                updateResourceHUD();
                statusLabel.setText("Trade completed successfully!");
            }
        ).show();
    }

    @FXML private void handleBuildRoad() {
        clickMode = ClickMode.PLACE_ROAD;
        statusLabel.setText("Click a path on the board to build a road.");
    }

    @FXML private void handleBuildWatchtower() {
        clickMode = ClickMode.PLACE_SETTLEMENT;
        statusLabel.setText("Click an intersection to place a Watchtower.");
    }

    @FXML private void handleUpgradeLab() {
        clickMode = ClickMode.PLACE_SETTLEMENT;
        statusLabel.setText("Click your Watchtower to upgrade to Laboratory.");
    }

    @FXML private void handleBuyCard() {
        facade.buyDevelopmentCard(facade.getCurrentPlayer());
        updateResourceHUD();
        statusLabel.setText("Development card bought!");
    }

    @FXML private void handleEndTurn() {
        facade.endTurn(facade.getCurrentPlayer());
    }

    // ═══════════════════════════════════════════════
    // Klik pada papan
    // ═══════════════════════════════════════════════

    private void setupOverlayClickHandler() {
        boardOverlay.setOnMouseClicked(event -> {
            if (board == null || clickMode == ClickMode.NONE) return;
            double mx = event.getX(), my = event.getY();
            switch (clickMode) {
                case PLACE_SETTLEMENT -> handleIntersectionClick(mx, my);
                case PLACE_ROAD       -> handlePathClick(mx, my);
                case MOVE_ROBBER      -> handleTileClick(mx, my);
            }
        });
    }

    private void handleIntersectionClick(double mx, double my) {
        Intersection nearest = null;
        double minDist = INTERSECTION_HIT_RADIUS * (hexSize / HEX_SIZE_BASE);
        for (Intersection i : board.getAllIntersections()) {
            double[] px = intersectionToPixel(i);
            double dist = Math.hypot(px[0] - mx, px[1] - my);
            if (dist < minDist) { minDist = dist; nearest = i; }
        }
        if (nearest != null)
            facade.buildSettlement(facade.getCurrentPlayer(), String.valueOf(nearest.getId()));
    }

    private void handlePathClick(double mx, double my) {
        Path nearest = null;
        double minDist = hexSize * 0.5;
        for (Path p : board.getAllPaths()) {
            double[] c = pathMidpointPixel(p);
            double dist = Math.hypot(c[0] - mx, c[1] - my);
            if (dist < minDist) { minDist = dist; nearest = p; }
        }
        if (nearest != null)
            facade.buildRoad(facade.getCurrentPlayer(), String.valueOf(nearest.getId()));
    }

    private void handleTileClick(double mx, double my) {
        HexTile nearest = null;
        double minDist = hexSize;
        for (HexTile tile : board.getAllTiles()) {
            double[] px = tileToPixel(tile);
            double dist = Math.hypot(px[0] - mx, px[1] - my);
            if (dist < minDist) { minDist = dist; nearest = tile; }
        }
        if (nearest != null)
            facade.moveRobber(facade.getCurrentPlayer(), String.valueOf(nearest.getId()));
    }

    // ═══════════════════════════════════════════════
    // Rendering
    // ═══════════════════════════════════════════════

    private void renderBoard() {
        if (board == null) return;
        GraphicsContext gc = boardCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, boardCanvas.getWidth(), boardCanvas.getHeight());
        board.getAllTiles().forEach(t -> renderTile(gc, t));
        board.getAllPaths().forEach(p -> renderPath(gc, p));
        board.getAllIntersections().forEach(i -> renderIntersection(gc, i));
    }

    private void renderTile(GraphicsContext gc, HexTile tile) {
        double[] c = tileToPixel(tile);
        double cx = c[0], cy = c[1];
        double[] xs = new double[6], ys = new double[6];
        for (int i = 0; i < 6; i++) {
            // Pointy-top: mulai dari 30° (bukan 0°)
            double angle = Math.toRadians(30 + 60 * i);
            xs[i] = cx + hexSize * Math.cos(angle);
            ys[i] = cy + hexSize * Math.sin(angle);
        }

        // Gambar terrain
        Image img = terrainImages.get(tile.getTerrain());
        if (img != null) {
            gc.save();
            gc.beginPath();
            gc.moveTo(xs[0], ys[0]);
            for (int i = 1; i < 6; i++) gc.lineTo(xs[i], ys[i]);
            gc.closePath();
            gc.clip();
            gc.drawImage(img, cx - hexSize, cy - hexSize, hexSize * 2, hexSize * 2);
            gc.restore();
        } else {
            gc.setFill(terrainColor(tile.getTerrain()));
            gc.fillPolygon(xs, ys, 6);
        }

        // Border
        gc.setStroke(Color.rgb(0, 0, 0, 0.45));
        gc.setLineWidth(1.5);
        gc.strokePolygon(xs, ys, 6);

        // Token angka
        if (tile.getNumToken() > 0) {
            double r = hexSize * 0.25;
            boolean hot = tile.getNumToken() == 6 || tile.getNumToken() == 8;
            gc.setFill(hot ? Color.web("#C62828") : Color.web("#FAFAFA"));
            gc.fillOval(cx - r, cy - r, r * 2, r * 2);
            gc.setStroke(Color.web("#333"));
            gc.setLineWidth(1.0);
            gc.strokeOval(cx - r, cy - r, r * 2, r * 2);
            gc.setFill(hot ? Color.WHITE : Color.web("#111"));
            gc.setFont(Font.font("Arial", FontWeight.BOLD, r * 0.9));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setTextBaseline(VPos.CENTER);
            gc.fillText(String.valueOf(tile.getNumToken()), cx, cy);
        }

        // Robber overlay
        if (tile.getHasRobber()) {
            gc.setFill(Color.rgb(60, 0, 60, 0.5));
            gc.fillPolygon(xs, ys, 6);
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Arial", FontWeight.BOLD, hexSize * 0.38));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setTextBaseline(VPos.CENTER);
            gc.fillText("👿", cx, cy + hexSize * 0.22);
        }
    }

    private void renderPath(GraphicsContext gc, Path path) {
        List<Intersection> ends = board.getIntersectionsOfPath(path);
        if (ends.size() < 2) return;
        double[] a = intersectionToPixel(ends.get(0));
        double[] b = intersectionToPixel(ends.get(1));
        if (path.isEmpty()) {
            gc.setStroke(Color.rgb(200, 200, 200, 0.35));
            gc.setLineWidth(1.5);
        } else {
            gc.setStroke(playerColor(path.getRoad().getOwner()));
            gc.setLineWidth(Math.max(3.0, hexSize * 0.09));
        }
        gc.strokeLine(a[0], a[1], b[0], b[1]);
    }

    private void renderIntersection(GraphicsContext gc, Intersection intersection) {
        double[] px = intersectionToPixel(intersection);
        double cx = px[0], cy = px[1];
        if (intersection.isEmpty()) {
            gc.setFill(Color.rgb(180, 180, 180, 0.4));
            double r = hexSize * 0.07;
            gc.fillOval(cx - r, cy - r, r * 2, r * 2);
        } else {
            var building = intersection.getBuilding();
            Color c = playerColor(building.getOwner());
            boolean isLab = building.getVictoryPoints() >= 2;
            double r = hexSize * (isLab ? 0.18 : 0.14);
            if (isLab) {
                gc.setFill(c);
                gc.fillRoundRect(cx - r, cy - r, r * 2, r * 2, 3, 3);
                gc.setStroke(Color.WHITE);
                gc.setLineWidth(1.5);
                gc.strokeRoundRect(cx - r, cy - r, r * 2, r * 2, 3, 3);
                gc.setFill(Color.WHITE);
                gc.setFont(Font.font("Arial", FontWeight.BOLD, r * 0.8));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.setTextBaseline(VPos.CENTER);
                gc.fillText("L", cx, cy);
            } else {
                gc.setFill(c);
                gc.fillOval(cx - r, cy - r, r * 2, r * 2);
                gc.setStroke(Color.WHITE);
                gc.setLineWidth(1.5);
                gc.strokeOval(cx - r, cy - r, r * 2, r * 2);
            }
        }
    }

    // ═══════════════════════════════════════════════
    // Konversi koordinat (pakai hexSize yang dinamis)
    // ═══════════════════════════════════════════════

    private double[] tileToPixel(HexTile tile) {
        int[] cube = board.getCubeCoordinates(tile);
        if (cube == null) return new double[]{boardOriginX, boardOriginY};
        int q = cube[0], r = cube[1];
        double x = boardOriginX + hexSize * Math.sqrt(3) * (q + r / 2.0);
        double y = boardOriginY + hexSize * 1.5 * r;
        return new double[]{x, y};
    }

    private double[] intersectionToPixel(Intersection intersection) {
        List<HexTile> tiles = board.getTilesOfIntersection(intersection);
        if (tiles.isEmpty()) return new double[]{boardOriginX, boardOriginY};
        double sx = 0, sy = 0;
        for (HexTile t : tiles) {
            double[] px = tileToPixel(t); sx += px[0]; sy += px[1];
        }
        return new double[]{sx / tiles.size(), sy / tiles.size()};
    }

    private double[] pathMidpointPixel(Path path) {
        List<Intersection> ends = board.getIntersectionsOfPath(path);
        if (ends.size() < 2) return new double[]{boardOriginX, boardOriginY};
        double[] a = intersectionToPixel(ends.get(0));
        double[] b = intersectionToPixel(ends.get(1));
        return new double[]{(a[0] + b[0]) / 2, (a[1] + b[1]) / 2};
    }

    // ═══════════════════════════════════════════════
    // HUD & sidebar
    // ═══════════════════════════════════════════════

    private void updateResourceHUD() {
        Player p = facade.getCurrentPlayer();
        if (p == null) return;
        woodCount.setText(String.valueOf(p.getResourceCount(ResourceType.WOOD)));
        brickCount.setText(String.valueOf(p.getResourceCount(ResourceType.BRICK)));
        wheatCount.setText(String.valueOf(p.getResourceCount(ResourceType.WHEAT)));
        oreCount.setText(String.valueOf(p.getResourceCount(ResourceType.ORE)));
        bananaCount.setText(String.valueOf(p.getResourceCount(ResourceType.BANANA)));
    }

    private void updatePlayerCards() {
        playerCardsContainer.getChildren().clear();
        Player p = facade.getCurrentPlayer();
        if (p == null) return;
        HBox card = new HBox(8);
        card.getStyleClass().add("player-card");
        javafx.scene.shape.Circle dot = new javafx.scene.shape.Circle(6, playerColor(p));
        Label name = new Label(p.getName());
        name.getStyleClass().add("player-name");
        card.getChildren().addAll(dot, name);
        playerCardsContainer.getChildren().add(card);
        vpLabel.setText("?");
        cardCountLabel.setText("?");
    }

    // ═══════════════════════════════════════════════
    // Kontrol tombol
    // ═══════════════════════════════════════════════

    private void updateButtonStates(boolean rollDone) {
        rollDiceButton.setDisable(rollDone);
        tradeButton.setDisable(!rollDone);
        buildRoadButton.setDisable(!rollDone);
        buildWatchtowerButton.setDisable(!rollDone);
        upgradeLabButton.setDisable(!rollDone);
        buyCardButton.setDisable(!rollDone);
        endTurnButton.setDisable(!rollDone);
    }

    private void enableBuildAndTradeButtons() {
        rollDiceButton.setDisable(true);
        tradeButton.setDisable(false);
        buildRoadButton.setDisable(false);
        buildWatchtowerButton.setDisable(false);
        upgradeLabButton.setDisable(false);
        buyCardButton.setDisable(false);
        endTurnButton.setDisable(false);
        phaseLabel.setText("BUILD / TRADE");
    }

    // ═══════════════════════════════════════════════
    // Helper
    // ═══════════════════════════════════════════════

    private Color playerColor(Player p) {
        if (p == null) return Color.GRAY;
        return PLAYER_COLORS.getOrDefault(p.getColor(), Color.GRAY);
    }

    private Color terrainColor(TerrainType terrain) {
        return switch (terrain) {
            case FOREST       -> Color.web("#2E7D32");
            case HILL         -> Color.web("#8D6E63");
            case FIELD        -> Color.web("#F9A825");
            case MOUNTAIN     -> Color.web("#546E7A");
            case BANANAGARDEN -> Color.web("#FFEE58");
            case DESERT       -> Color.web("#FFF9C4");
        };
    }

    private void loadImages() {
        Map<TerrainType, String> paths = Map.of(
            TerrainType.FOREST,       "/assets/hexagon/Forest.png",
            TerrainType.HILL,         "/assets/hexagon/Hill.png",
            TerrainType.FIELD,        "/assets/hexagon/Field.png",
            TerrainType.MOUNTAIN,     "/assets/hexagon/Mountain.png",
            TerrainType.BANANAGARDEN, "/assets/hexagon/BananaGarden.png",
            TerrainType.DESERT,       "/assets/hexagon/Beach.png"
        );
        paths.forEach((terrain, path) -> {
            try {
                var url = getClass().getResource(path);
                if (url != null) terrainImages.put(terrain, new Image(url.toExternalForm()));
            } catch (Exception e) {
                System.err.println("[Board] Gagal load: " + path);
            }
        });
    }
}