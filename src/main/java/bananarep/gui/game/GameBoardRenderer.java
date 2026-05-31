package bananarep.gui.game;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.board.Harbor;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;
import bananarep.model.board.ResourceType;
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
    private final Map<String, Image>      watchtowerImages = new java.util.HashMap<>();
    private final Map<String, Image>      laboratoryImages = new java.util.HashMap<>();
    private final Map<ResourceType, Image> harborShipImages = new EnumMap<>(ResourceType.class);
    private Image genericHarborImage;
    private final List<Image> deckImages = new java.util.ArrayList<>();
    private int hoveredIntersectionId = -1;
    private int hoveredPathId         = -1;
    private int robberTileId = -1;
    private int hoveredTileId = -1;

    // ── Warna pemain ───────────────────────────────────────
    private static final Map<String, Color> PLAYER_COLORS = new java.util.LinkedHashMap<>();
    static {
        PLAYER_COLORS.put("RED",    BananaTheme.PLAYER_RED);
        PLAYER_COLORS.put("BLUE",   BananaTheme.PLAYER_BLUE);
        PLAYER_COLORS.put("GREEN",  BananaTheme.PLAYER_GREEN);
        PLAYER_COLORS.put("YELLOW", BananaTheme.PLAYER_YELLOW);
    }

    private final Map<Integer, double[]> intersectionCoords = new java.util.HashMap<>();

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
        board.getAllHarbors().forEach(h -> renderHarbor(gc, h));
        board.getAllIntersections().forEach(i -> renderIntersection(gc, i));
    }

    // ================================================================
    // Koordinat — dipakai GameScreen untuk klik handling
    // ================================================================

    private void calculateIntersectionPixels() {
        intersectionCoords.clear();
        if (board == null) return;

        // 1. Kumpulkan semua titik sudut geometri unik dari seluruh HexTile
        List<double[]> allPoints = new java.util.ArrayList<>();
        for (HexTile tile : board.getAllTiles()) {
            double[] center = tileToPixel(tile);
            for (int i = 0; i < 6; i++) {
                double angle = Math.toRadians(30 + 60 * i);
                double px = center[0] + hexSize * Math.cos(angle);
                double py = center[1] + hexSize * Math.sin(angle);
                
                boolean exists = false;
                for (double[] pt : allPoints) {
                    if (Math.hypot(pt[0] - px, pt[1] - py) < 5.0) {
                        exists = true; break;
                    }
                }
                if (!exists) allPoints.add(new double[]{px, py});
            }
        }

        // 2. Petakan setiap Intersection ke titik geometri tersebut berdasarkan jarak (Cascading dari dalam ke luar)
        List<Intersection> unassigned = new java.util.ArrayList<>(board.getAllIntersections());
        
        // Tahap A: Assign titik di area dalam (menempel pada >= 3 tile) yang posisinya mutlak
        for (Intersection i : new java.util.ArrayList<>(unassigned)) {
            List<HexTile> myTiles = board.getTilesOfIntersection(i);
            if (myTiles.size() >= 3) {
                double[] bestPt = null;
                for (double[] pt : allPoints) {
                    if (isPointValidForTiles(pt, myTiles)) {
                        bestPt = pt; break;
                    }
                }
                if (bestPt != null) {
                    intersectionCoords.put(i.getId(), bestPt);
                    unassigned.remove(i);
                    allPoints.remove(bestPt);
                }
            }
        }
        
        // Tahap B: Assign titik tepi dengan memastikan jaraknya 1 rusuk (hexSize) dari tetangga yang sudah pasti
        boolean changed = true;
        while (changed && !unassigned.isEmpty()) {
            changed = false;
            for (Intersection i : new java.util.ArrayList<>(unassigned)) {
                List<HexTile> myTiles = board.getTilesOfIntersection(i);
                
                // Cari tetangga graph yang posisinya sudah dikunci
                double[] knownNeighborPixel = null;
                for (Path p : board.getPathsFromIntersection(i)) {
                    for (Intersection adj : board.getIntersectionsOfPath(p)) {
                        if (adj.getId() != i.getId() && intersectionCoords.containsKey(adj.getId())) {
                            knownNeighborPixel = intersectionCoords.get(adj.getId());
                            break;
                        }
                    }
                    if (knownNeighborPixel != null) break;
                }
                
                if (knownNeighborPixel != null) {
                    double[] bestPt = null;
                    for (double[] pt : allPoints) {
                        if (isPointValidForTiles(pt, myTiles)) {
                            double distToNeighbor = Math.hypot(pt[0] - knownNeighborPixel[0], pt[1] - knownNeighborPixel[1]);
                            if (Math.abs(distToNeighbor - hexSize) < 5.0) {
                                bestPt = pt; break;
                            }
                        }
                    }
                    if (bestPt != null) {
                        intersectionCoords.put(i.getId(), bestPt);
                        unassigned.remove(i);
                        allPoints.remove(bestPt);
                        changed = true;
                    }
                }
            }
        }
        
        // Tahap C: Fallback keamanan untuk intersection terisolasi
        for (Intersection i : unassigned) {
            for (double[] pt : allPoints) {
                if (isPointValidForTiles(pt, board.getTilesOfIntersection(i))) {
                    intersectionCoords.put(i.getId(), pt);
                    allPoints.remove(pt);
                    break;
                }
            }
        }
    }
    
    private boolean isPointValidForTiles(double[] pt, List<HexTile> tiles) {
        for (HexTile t : tiles) {
            double[] tc = tileToPixel(t);
            double dist = Math.hypot(tc[0] - pt[0], tc[1] - pt[1]);
            // Sudut yang benar pasti berjarak tepat 1 hexSize dari titik tengah tiap tile
            if (Math.abs(dist - hexSize) > 5.0) return false;
        }
        return true;
    }

    public double[] tileToPixel(HexTile tile) {
        int[] cube = board.getCubeCoordinates(tile);
        if (cube == null) return new double[]{boardOriginX, boardOriginY};
        double x = boardOriginX + hexSize * Math.sqrt(3) * (cube[0] + cube[1] / 2.0);
        double y = boardOriginY + hexSize * 1.5 * cube[1];
        return new double[]{x, y};
    }

    public double[] intersectionToPixel(Intersection intersection) {
        return intersectionCoords.getOrDefault(intersection.getId(), new double[]{boardOriginX, boardOriginY});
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
        
        // Panggil algoritma pemetaan setelah ukuran berubah
        calculateIntersectionPixels();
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

        if (tile.getId() == hoveredTileId && tile.getId() != robberTileId) {
            gc.setFill(Color.rgb(180, 0, 180, 0.30));
            gc.fillPolygon(xs, ys, 6);
            gc.setStroke(Color.rgb(220, 50, 220, 0.85));
            gc.setLineWidth(3.0);
            gc.strokePolygon(xs, ys, 6);
        }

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
        if (tile.getId() == robberTileId) {
            gc.setFill(Color.rgb(60, 0, 60, 0.35));
            gc.fillPolygon(xs, ys, 6);
            Image purpleMinion = minionImages.get("PURPLE");
            if (purpleMinion != null) {
                double size = hexSize * 0.6;
                gc.drawImage(purpleMinion, cx - size / 2, cy - size / 2 + hexSize * 0.1, size, size);
            } else {
                // fallback
                gc.setFont(Font.font(FontLoader.PIXEL, FontWeight.BOLD, hexSize * 0.4));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.setTextBaseline(VPos.CENTER);
                gc.fillText("!!", cx, cy + hexSize * 0.2);
            }
        }
    }

    private void renderPath(GraphicsContext gc, Path path) {
        List<Intersection> ends = board.getIntersectionsOfPath(path);
        if (ends.size() < 2) return;
        double[] a = intersectionToPixel(ends.get(0)), b = intersectionToPixel(ends.get(1));
        
        // Cek apakah path kosong ini sedang di-hover
        boolean isHovered = (path.getId() == hoveredPathId);

        if (path.isEmpty()) {
            if (isHovered) {
                // HIGHLIGHT: Gambar garis putih terang dan tebal untuk menunjukkan jalur valid
                gc.setStroke(Color.rgb(255, 255, 255, 0.6));
                gc.setLineWidth(Math.max(4.5, hexSize * 0.09));
            } else {
                // Jalur kosong normal: Garis tipis samar
                gc.setStroke(Color.rgb(255, 255, 255, 0.15));
                gc.setLineWidth(1.5);
            }
            gc.strokeLine(a[0], a[1], b[0], b[1]);
        } else {
            // Jalur yang sudah terisi pipa milik pemain
            Color col = playerColor(path.getRoad().getOwner());
            gc.setStroke(Color.rgb(0, 0, 0, 0.3));
            gc.setLineWidth(Math.max(5.0, hexSize * 0.11) + 2);
            gc.strokeLine(a[0], a[1], b[0], b[1]);
            gc.setStroke(col);
            gc.setLineWidth(Math.max(5.0, hexSize * 0.11));
            gc.strokeLine(a[0], a[1], b[0], b[1]);
        }
    }

    private void renderIntersection(GraphicsContext gc, Intersection intersection) {
        double[] px = intersectionToPixel(intersection);
        double cx = px[0], cy = px[1];
        
        // Cek apakah intersection ini sedang disorot mouse
        boolean isHovered = (intersection.getId() == hoveredIntersectionId);

        if (intersection.isEmpty()) {
            // Check if Distance Rule is violated (has occupied adjacent intersection)
            boolean hasAdjacentBuilding = false;
            for (Intersection neighbor : board.getAdjacentIntersections(intersection)) {
                if (!neighbor.isEmpty()) {
                    hasAdjacentBuilding = true;
                    break;
                }
            }
            if (hasAdjacentBuilding) {
                return; // Hide visual circle entirely
            }

            if (isHovered) {
                // Efek Hover: Lingkaran lebih besar, terang, dan memiliki border putih
                gc.setFill(Color.rgb(255, 255, 255, 0.7)); 
                double r = hexSize * 0.15;
                gc.fillOval(cx - r, cy - r, r * 2, r * 2);
                gc.setStroke(Color.WHITE);
                gc.setLineWidth(2.0);
                gc.strokeOval(cx - r, cy - r, r * 2, r * 2);
            } else {
                // Normal: Lingkaran kecil transparan
                gc.setFill(Color.rgb(255, 255, 255, 0.25));
                double r = hexSize * 0.08;
                gc.fillOval(cx - r, cy - r, r * 2, r * 2);
            }
        } else {
            var building = intersection.getBuilding();
            Color col = playerColor(building.getOwner());
            boolean isLab = building.getVictoryPoints() >= 2;
            double r = hexSize * (isLab ? 0.20 : 0.15);
            
            if (isLab) {
                String pColor = building.getOwner().getColor().name();
                Image img = laboratoryImages.get(pColor);
                
                if (img != null) {
                    double size = hexSize * 0.7; // Laboratorium sedikit lebih besar dari Watchtower
                    gc.setFill(Color.rgb(0,0,0,0.3));
                    gc.fillOval(cx - size*0.4, cy + size*0.2, size*0.8, size*0.3);
                    gc.drawImage(img, cx - size/2, cy - size/2, size, size);
                } else {
                    // Fallback
                    gc.setFill(Color.rgb(0, 0, 0, 0.3));
                    gc.fillRoundRect(cx-r+2, cy-r+2, r*2, r*2, 4, 4);
                    gc.setFill(col); gc.fillRoundRect(cx-r, cy-r, r*2, r*2, 4, 4);
                    gc.setStroke(Color.WHITE); gc.setLineWidth(2.0);
                    gc.strokeRoundRect(cx-r, cy-r, r*2, r*2, 4, 4);
                    gc.setFill(Color.WHITE);
                    gc.setFont(Font.font(FontLoader.PIXEL, FontWeight.BOLD, r * 0.9));
                    gc.setTextAlign(TextAlignment.CENTER); gc.setTextBaseline(VPos.CENTER);
                    gc.fillText("L", cx, cy);
                }
            } else {
                // GUNAKAN ASET GAMBAR UNTUK WATCHTOWER
                String pColor = building.getOwner().getColor().name();
                Image img = watchtowerImages.get(pColor);
                
                if (img != null) {
                    double size = hexSize * 0.55; // Sesuaikan skala besar gambar
                    // Gambar bayangan kecil di bawah bangunan (opsional, agar pop-up)
                    gc.setFill(Color.rgb(0,0,0,0.3));
                    gc.fillOval(cx - size*0.4, cy + size*0.2, size*0.8, size*0.3);
                    // Gambar bangunan
                    gc.drawImage(img, cx - size/2, cy - size/2, size, size);
                } else {
                    // Fallback jika gambar gagal dimuat
                    gc.setFill(Color.rgb(0, 0, 0, 0.3));
                    gc.fillOval(cx-r+2, cy-r+2, r*2, r*2);
                    gc.setFill(col); gc.fillOval(cx-r, cy-r, r*2, r*2);
                    gc.setStroke(Color.WHITE); gc.setLineWidth(2.0);
                    gc.strokeOval(cx-r, cy-r, r*2, r*2);
                }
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

        Map<String, String> towerPaths = Map.of(
            "RED",    "/assets/buildings/watchtower/RedWatchtower.png",
            "BLUE",   "/assets/buildings/watchtower/BlueWatchtower.png",
            "GREEN",  "/assets/buildings/watchtower/GreenWatchtower.png",
            "YELLOW", "/assets/buildings/watchtower/YellowWatchtower.png"
        );
        towerPaths.forEach((color, path) -> {
            try {
                var s = GameBoardRenderer.class.getResourceAsStream(path);
                if (s != null) watchtowerImages.put(color, new Image(s));
            } catch (Exception ignored) {
                System.out.println("Gagal memuat: " + path);
            }
        });

        Map<String, String> labPaths = Map.of(
            "RED",    "/assets/buildings/laboratory/RedLab.png",
            "BLUE",   "/assets/buildings/laboratory/BlueLab.png",
            "GREEN",  "/assets/buildings/laboratory/GreenLab.png",
            "YELLOW", "/assets/buildings/laboratory/YellowLab.png"
        );
        labPaths.forEach((color, path) -> {
            try {
                var s = GameBoardRenderer.class.getResourceAsStream(path);
                if (s != null) laboratoryImages.put(color, new Image(s));
            } catch (Exception ignored) {
                System.out.println("Gagal memuat: " + path);
            }
        });

        try {
            var s = GameBoardRenderer.class.getResourceAsStream("/assets/buildings/harbor/ship/GenericHarbor.png");
            if (s != null) genericHarborImage = new Image(s);
        } catch (Exception ignored) {}

        Map<ResourceType, String> shipPaths = new EnumMap<>(ResourceType.class);
        shipPaths.put(ResourceType.WOOD,   "/assets/buildings/harbor/ship/WoodHarbor.png");
        shipPaths.put(ResourceType.BRICK,  "/assets/buildings/harbor/ship/BrickHarbor.png");
        shipPaths.put(ResourceType.WHEAT,  "/assets/buildings/harbor/ship/WheatHarbor.png");
        shipPaths.put(ResourceType.ORE,    "/assets/buildings/harbor/ship/StoneHarbor.png");
        shipPaths.put(ResourceType.BANANA, "/assets/buildings/harbor/ship/BananaHarbor.png");

        shipPaths.forEach((resType, path) -> {
            try {
                var s = GameBoardRenderer.class.getResourceAsStream(path);
                if (s != null) harborShipImages.put(resType, new Image(s));
            } catch (Exception ignored) {}
        });

        // Load harbor deck images
        for (int i = 1; i <= 3; i++) {
            String path = "/assets/buildings/harbor/deck/DeckVar" + i + ".png";
            try {
                var s = GameBoardRenderer.class.getResourceAsStream(path);
                if (s != null) deckImages.add(new Image(s));
            } catch (Exception ignored) {}
        }

        try {
            var s = GameBoardRenderer.class.getResourceAsStream("/assets/minions/PurpleMinion.png");
            if (s != null) minionImages.put("PURPLE", new Image(s));
        } catch (Exception ignored) {}
    }

    public Map<String, Image> getMinionImages() { return minionImages; }

    public int getHoveredIntersectionId() { return hoveredIntersectionId; }
    
    public void setHoveredIntersectionId(int id) { this.hoveredIntersectionId = id; }

    public int getHoveredPathId() { return hoveredPathId; }
    public void setHoveredPathId(int id) { this.hoveredPathId = id; }

    private void renderHarbor(GraphicsContext gc, Harbor harbor) {
        Intersection iA = board.getIntersectionById(harbor.getIntersectionIdA());
        Intersection iB = board.getIntersectionById(harbor.getIntersectionIdB());
        if (iA == null || iB == null) return;

        double[] posA = intersectionToPixel(iA);
        double[] posB = intersectionToPixel(iB);

        double ax = posA[0], ay = posA[1];
        double bx = posB[0], by = posB[1];

        double mx = (ax + bx) / 2;
        double my = (ay + by) / 2;

        List<HexTile> tilesA = board.getTilesOfIntersection(iA);
        List<HexTile> tilesB = board.getTilesOfIntersection(iB);

        HexTile sharedTile = null;
        for (HexTile tA : tilesA) {
            if (tilesB.contains(tA)) {
                sharedTile = tA;
                break;
            }
        }
        if (sharedTile == null) return;

        double[] center = tileToPixel(sharedTile);
        double cx = center[0], cy = center[1];

        double vx = mx - cx;
        double vy = my - cy;
        double len = Math.hypot(vx, vy);
        if (len < 1e-5) return;

        double ux = vx / len;
        double uy = vy / len;

        double offset = hexSize * 0.40;
        double sx = mx + ux * offset;
        double sy = my + uy * offset;

        Image deckImg = deckImages.isEmpty() ? null : deckImages.get(harbor.hashCode() % deckImages.size());

        if (deckImg != null) {
            drawPier(gc, deckImg, ax, ay, sx, sy);
            drawPier(gc, deckImg, bx, by, sx, sy);
        } else {
            gc.setStroke(Color.web("#5D4037"));
            gc.setLineWidth(3.0);
            gc.strokeLine(ax, ay, sx, sy);
            gc.strokeLine(bx, by, sx, sy);
        }

        Image shipImg = harbor.isGeneral() ? genericHarborImage : harborShipImages.get(harbor.getResourceType());
        double shipSize = hexSize * 0.55;

        if (shipImg != null) {
            gc.drawImage(shipImg, sx - shipSize / 2, sy - shipSize / 2, shipSize, shipSize);
        } else {
            gc.setFill(Color.web("#37474F"));
            gc.fillOval(sx - 10, sy - 10, 20, 20);
        }

        gc.setFill(Color.rgb(0, 0, 0, 0.7));
        gc.setFont(Font.font(FontLoader.PIXEL, FontWeight.BOLD, hexSize * 0.18));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.fillText(harbor.getTradeRatio() + ":1", sx + 1, sy + shipSize * 0.35 + 1);
        gc.setFill(Color.WHITE);
        gc.fillText(harbor.getTradeRatio() + ":1", sx, sy + shipSize * 0.35);
    }

    private void drawPier(GraphicsContext gc, Image img, double x1, double y1, double x2, double y2) {
        double mx = (x1 + x2) / 2;
        double my = (y1 + y2) / 2;
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dist = Math.hypot(dx, dy);
        double angle = Math.toDegrees(Math.atan2(dy, dx));

        gc.save();
        gc.translate(mx, my);
        gc.rotate(angle);

        double pierW = dist;
        double pierH = hexSize * 0.14;
        gc.drawImage(img, -pierW / 2, -pierH / 2, pierW, pierH);

        gc.restore();
    }

    public void setRobberTileId(int id) { this.robberTileId = id; }
    public int getRobberTileId() { return robberTileId; }
    public void setHoveredTileId(int id) { this.hoveredTileId = id; }
    public int getHoveredTileId() { return hoveredTileId; }
}