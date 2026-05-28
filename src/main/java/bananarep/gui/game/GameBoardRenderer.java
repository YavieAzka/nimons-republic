package bananarep.gui.game;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;
import bananarep.model.board.TerrainType;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * Mengelola Canvas rendering papan heksagonal.
 * Dipisah dari GameScreen agar GameScreen tidak terlalu panjang.
 */
public class GameBoardRenderer {

    // ── Constants ──────────────────────────────────────────
    private static final double HEX_SIZE_BASE           = 64.0;
    static final double         INTERSECTION_HIT_RADIUS = 16.0;

    // ── State ──────────────────────────────────────────────
    private Board board;
    private double hexSize      = HEX_SIZE_BASE;
    private double boardOriginX = 500;
    private double boardOriginY = 400;

    // ── UI Nodes ───────────────────────────────────────────
    private final Canvas     boardCanvas;
    private final StackPane  boardContainer;

    // ── Assets ─────────────────────────────────────────────
    private final Map<TerrainType, Image> terrainImages = new EnumMap<>(TerrainType.class);
    private final Map<String, Image>      minionImages  = new java.util.HashMap<>();

    // ── Warna pemain ───────────────────────────────────────
    private static final Map<String, Color> PLAYER_COLORS = new java.util.LinkedHashMap<>();
    static {
        PLAYER_COLORS.put("RED",    BananaTheme.PLAYER_RED);
        PLAYER_COLORS.put("BLUE",   BananaTheme.PLAYER_BLUE);
        PLAYER_COLORS.put("GREEN",  BananaTheme.PLAYER_GREEN);
        PLAYER_COLORS.put("YELLOW", BananaTheme.PLAYER_YELLOW);
    }

    // ================================================================
    // Constructor
    // ================================================================

    public GameBoardRenderer() {
        boardContainer = new StackPane();
        boardContainer.setStyle("-fx-background-color: #87CEEB;");
        boardContainer.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        boardCanvas = new Canvas();

        AnchorPane overlay = new AnchorPane();
        overlay.setStyle("-fx-background-color: transparent;");
        overlay.setPickOnBounds(false);

        boardContainer.getChildren().addAll(boardCanvas, overlay);

        // Resize listener
        boardContainer.widthProperty().addListener((obs, o, n)  -> onContainerResized());
        boardContainer.heightProperty().addListener((obs, o, n) -> onContainerResized());

        loadImages();
    }

    // ================================================================
    // Public API
    // ================================================================

    public StackPane getContainer()  { return boardContainer; }
    public Canvas    getCanvas()     { return boardCanvas; }
    public AnchorPane getOverlay()   { return (AnchorPane) boardContainer.getChildren().get(1); }
    public double    getHexSize()    { return hexSize; }
    public double    getBoardOriginX() { return boardOriginX; }
    public double    getBoardOriginY() { return boardOriginY; }

    public void setBoard(Board board) {
        this.board = board;
        recalculateLayout();
        render();
    }

    public Board getBoard() { return board; }

    public void render() {
        if (board == null) return;
        GraphicsContext gc = boardCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, boardCanvas.getWidth(), boardCanvas.getHeight());
        board.getAllTiles().forEach(t -> renderTile(gc, t));
        board.getAllPaths().forEach(p -> renderPath(gc, p));
        board.getAllIntersections().forEach(i -> renderIntersection(gc, i));
    }

    // ================================================================
    // Koordinat — dipakai GameScreen untuk klik handling
    // ================================================================

    public double[] tileToPixel(HexTile tile) {
        int[] cube = board.getCubeCoordinates(tile);
        if (cube == null) return new double[]{boardOriginX, boardOriginY};
        double x = boardOriginX + hexSize * Math.sqrt(3) * (cube[0] + cube[1] / 2.0);
        double y = boardOriginY + hexSize * 1.5 * cube[1];
        return new double[]{x, y};
    }

    public double[] intersectionToPixel(Intersection intersection) {
        List<HexTile> tiles = board.getTilesOfIntersection(intersection);
        if (tiles.isEmpty()) return new double[]{boardOriginX, boardOriginY};
        double sx = 0, sy = 0;
        for (HexTile t : tiles) { double[] p = tileToPixel(t); sx += p[0]; sy += p[1]; }
        return new double[]{sx / tiles.size(), sy / tiles.size()};
    }

    public double[] pathMidpointPixel(Path path) {
        List<Intersection> ends = board.getIntersectionsOfPath(path);
        if (ends.size() < 2) return new double[]{boardOriginX, boardOriginY};
        double[] a = intersectionToPixel(ends.get(0)), b = intersectionToPixel(ends.get(1));
        return new double[]{(a[0]+b[0])/2, (a[1]+b[1])/2};
    }

    // ================================================================
    // Resize
    // ================================================================

    private void onContainerResized() {
        double w = boardContainer.getWidth(), h = boardContainer.getHeight();
        if (w <= 0 || h <= 0) return;
        boardCanvas.setWidth(w);
        boardCanvas.setHeight(h);
        recalculateLayout();
        render();
    }

    private void recalculateLayout() {
        double w = boardCanvas.getWidth(), h = boardCanvas.getHeight();
        if (w <= 0 || h <= 0) return;
        hexSize = Math.max(
            Math.min((w * 0.88) / (Math.sqrt(3) * 5.0), (h * 0.88) / 8.0),
            20.0
        );
        boardOriginX = w / 2.0;
        boardOriginY = h / 2.0;
    }

    // ================================================================
    // Rendering
    // ================================================================

    private void renderTile(GraphicsContext gc, HexTile tile) {
        double[] c = tileToPixel(tile);
        double cx = c[0], cy = c[1];
        double[] xs = new double[6], ys = new double[6];
        for (int i = 0; i < 6; i++) {
            double angle = Math.toRadians(30 + 60 * i);
            xs[i] = cx + hexSize * Math.cos(angle);
            ys[i] = cy + hexSize * Math.sin(angle);
        }

        // Terrain image atau fallback color
        Image img = terrainImages.get(tile.getTerrain());
        if (img != null) {
            gc.save();
            gc.beginPath(); gc.moveTo(xs[0], ys[0]);
            for (int i = 1; i < 6; i++) gc.lineTo(xs[i], ys[i]);
            gc.closePath(); gc.clip();
            gc.drawImage(img, cx - hexSize, cy - hexSize, hexSize * 2, hexSize * 2);
            gc.restore();
        } else {
            gc.setFill(terrainColor(tile.getTerrain()));
            gc.fillPolygon(xs, ys, 6);
        }

        // Border
        gc.setStroke(Color.rgb(255, 255, 255, 0.3));
        gc.setLineWidth(2.0);
        gc.strokePolygon(xs, ys, 6);
        gc.setStroke(Color.rgb(0, 0, 0, 0.25));
        gc.setLineWidth(1.0);
        gc.strokePolygon(xs, ys, 6);

        // Token angka
        if (tile.getNumToken() > 0) {
            double r = hexSize * 0.22;
            boolean hot = tile.getNumToken() == 6 || tile.getNumToken() == 8;
            gc.setFill(Color.rgb(0, 0, 0, 0.2));
            gc.fillOval(cx - r + 2, cy - r + 2, r * 2, r * 2);
            gc.setFill(hot ? Color.web("#C62828") : Color.web("#FAFAFA"));
            gc.fillOval(cx - r, cy - r, r * 2, r * 2);
            gc.setStroke(hot ? Color.web("#7F0000") : Color.web("#CCCCCC"));
            gc.setLineWidth(1.5);
            gc.strokeOval(cx - r, cy - r, r * 2, r * 2);
            gc.setFill(hot ? Color.WHITE : Color.web("#111"));
            gc.setFont(Font.font(FontLoader.PIXEL, FontWeight.BOLD, r * 0.95));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setTextBaseline(VPos.CENTER);
            gc.fillText(String.valueOf(tile.getNumToken()), cx, cy);
        }

        // Robber overlay
        if (tile.getHasRobber()) {
            gc.setFill(Color.rgb(60, 0, 60, 0.55));
            gc.fillPolygon(xs, ys, 6);
            gc.setFont(Font.font(FontLoader.PIXEL, FontWeight.BOLD, hexSize * 0.4));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setTextBaseline(VPos.CENTER);
            gc.fillText("👿", cx, cy + hexSize * 0.2);
        }
    }

    private void renderPath(GraphicsContext gc, Path path) {
        List<Intersection> ends = board.getIntersectionsOfPath(path);
        if (ends.size() < 2) return;
        double[] a = intersectionToPixel(ends.get(0)), b = intersectionToPixel(ends.get(1));
        if (path.isEmpty()) {
            gc.setStroke(Color.rgb(255, 255, 255, 0.15));
            gc.setLineWidth(1.5);
        } else {
            Color col = playerColor(path.getRoad().getOwner());
            gc.setStroke(Color.rgb(0, 0, 0, 0.3));
            gc.setLineWidth(Math.max(5.0, hexSize * 0.11) + 2);
            gc.strokeLine(a[0], a[1], b[0], b[1]);
            gc.setStroke(col);
            gc.setLineWidth(Math.max(5.0, hexSize * 0.11));
        }
        gc.strokeLine(a[0], a[1], b[0], b[1]);
    }

    private void renderIntersection(GraphicsContext gc, Intersection intersection) {
        double[] px = intersectionToPixel(intersection);
        double cx = px[0], cy = px[1];
        if (intersection.isEmpty()) {
            gc.setFill(Color.rgb(255, 255, 255, 0.25));
            double r = hexSize * 0.08;
            gc.fillOval(cx - r, cy - r, r * 2, r * 2);
        } else {
            var building = intersection.getBuilding();
            Color col = playerColor(building.getOwner());
            boolean isLab = building.getVictoryPoints() >= 2;
            double r = hexSize * (isLab ? 0.20 : 0.15);
            gc.setFill(Color.rgb(0, 0, 0, 0.3));
            if (isLab) gc.fillRoundRect(cx-r+2, cy-r+2, r*2, r*2, 4, 4);
            else gc.fillOval(cx-r+2, cy-r+2, r*2, r*2);
            if (isLab) {
                gc.setFill(col); gc.fillRoundRect(cx-r, cy-r, r*2, r*2, 4, 4);
                gc.setStroke(Color.WHITE); gc.setLineWidth(2.0);
                gc.strokeRoundRect(cx-r, cy-r, r*2, r*2, 4, 4);
                gc.setFill(Color.WHITE);
                gc.setFont(Font.font(FontLoader.PIXEL, FontWeight.BOLD, r * 0.9));
                gc.setTextAlign(TextAlignment.CENTER); gc.setTextBaseline(VPos.CENTER);
                gc.fillText("L", cx, cy);
            } else {
                gc.setFill(col); gc.fillOval(cx-r, cy-r, r*2, r*2);
                gc.setStroke(Color.WHITE); gc.setLineWidth(2.0);
                gc.strokeOval(cx-r, cy-r, r*2, r*2);
            }
        }
    }

    // ================================================================
    // Helpers
    // ================================================================

    public Color playerColor(Player p) {
        if (p == null) return Color.GRAY;
        return PLAYER_COLORS.getOrDefault(p.getColor().name(), Color.GRAY);
    }

    private Color terrainColor(TerrainType t) {
        return switch (t) {
            case FOREST       -> Color.web("#2E7D32");
            case HILL         -> Color.web("#8D6E63");
            case FIELD        -> Color.web("#F9A825");
            case MOUNTAIN     -> Color.web("#546E7A");
            case BANANAGARDEN -> Color.web("#FFEE58");
            case DESERT       -> Color.web("#FFF9C4");
        };
    }

    private void loadImages() {
        Map<TerrainType, String> paths = new EnumMap<>(TerrainType.class);
        paths.put(TerrainType.FOREST,       "/assets/hexagon/Forest.png");
        paths.put(TerrainType.HILL,         "/assets/hexagon/Hill.png");
        paths.put(TerrainType.FIELD,        "/assets/hexagon/Field.png");
        paths.put(TerrainType.MOUNTAIN,     "/assets/hexagon/Mountain.png");
        paths.put(TerrainType.BANANAGARDEN, "/assets/hexagon/BananaGarden.png");
        paths.put(TerrainType.DESERT,       "/assets/hexagon/Beach.png");
        paths.forEach((terrain, path) -> {
            try {
                var s = GameBoardRenderer.class.getResourceAsStream(path);
                if (s != null) terrainImages.put(terrain, new Image(s));
            } catch (Exception ignored) {}
        });

        Map<String, String> minionPaths = Map.of(
            "RED",    "/assets/minions/RedMinion.png",
            "BLUE",   "/assets/minions/BlueMinion.png",
            "GREEN",  "/assets/minions/GreenMinion.png",
            "YELLOW", "/assets/minions/YellowMinion.png"
        );
        minionPaths.forEach((color, path) -> {
            try {
                var s = GameBoardRenderer.class.getResourceAsStream(path);
                if (s != null) minionImages.put(color, new Image(s));
            } catch (Exception ignored) {}
        });
    }

    public Map<String, Image> getMinionImages() { return minionImages; }
}