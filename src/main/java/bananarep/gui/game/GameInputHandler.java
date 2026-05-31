package bananarep.gui.game;

import bananarep.infra.GameFacade;
import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;
import javafx.scene.layout.BorderPane;

public class GameInputHandler {
    
    public enum ClickMode { NONE, PLACE_SETTLEMENT, PLACE_ROAD, MOVE_ROBBER }
    
    private ClickMode clickMode = ClickMode.NONE;
    private final GameFacade facade;
    private final GameBoardRenderer renderer;
    private Board board;
    private final BorderPane root;

    public GameInputHandler(GameFacade facade, GameBoardRenderer renderer, BorderPane root) {
        this.facade = facade;
        this.renderer = renderer;
        this.root = root;
    }

    public void setBoard(Board board) { this.board = board; }
    public void setClickMode(ClickMode mode) { this.clickMode = mode; }
    public ClickMode getClickMode() { return clickMode; }

    public void handleIntersectionClick(double mx, double my) {
        if (board == null) return;
        Intersection nearest = null;
        double minDist = GameBoardRenderer.INTERSECTION_HIT_RADIUS * (renderer.getHexSize() / 64.0);
        for (Intersection i : board.getAllIntersections()) {
            double[] px = renderer.intersectionToPixel(i);
            if (Math.hypot(px[0] - mx, px[1] - my) < minDist) { minDist = Math.hypot(px[0] - mx, px[1] - my); nearest = i; }
        }
        if (nearest != null && isIntersectionValidForSettlement(nearest)) {
            Player p = facade.getCurrentPlayer();
            if (p != null) facade.buildSettlement(p, String.valueOf(nearest.getId()));
        }
    }

    public void handlePathClick(double mx, double my) {
        if (board == null) return;
        Path nearest = null;
        double minDist = renderer.getHexSize() * 0.5;
        for (Path p : board.getAllPaths()) {
            double[] c = renderer.pathMidpointPixel(p);
            if (Math.hypot(c[0] - mx, c[1] - my) < minDist) { minDist = Math.hypot(c[0] - mx, c[1] - my); nearest = p; }
        }
        if (nearest != null && isPathValidForHighlight(nearest)) {
            Player p = facade.getCurrentPlayer();
            if (p != null) facade.buildRoad(p, String.valueOf(nearest.getId()));
        }
    }

    public void handleTileClick(double mx, double my) {
        if (board == null) return;
        HexTile nearest = null;
        double minDist = renderer.getHexSize();
        for (HexTile tile : board.getAllTiles()) {
            double[] px = renderer.tileToPixel(tile);
            if (Math.hypot(px[0] - mx, px[1] - my) < minDist) { minDist = Math.hypot(px[0] - mx, px[1] - my); nearest = tile; }
        }
        if (nearest != null) {
            Player p = facade.getCurrentPlayer();
            if (p != null) facade.moveRobber(p, String.valueOf(nearest.getId()));
        }
    }

    public void handleMouseMoved(double mx, double my) {
        if (board == null) return;
        boolean isHoveringTarget = false;
        int currentHoveredIntersectionId = -1;
        int currentHoveredPathId = -1;
        int currentHoveredTileId = -1;

        if (clickMode == ClickMode.PLACE_SETTLEMENT) {
            double minDist = renderer.getHexSize() * 0.3; 
            for (Intersection i : board.getAllIntersections()) {
                if (!isIntersectionValidForSettlement(i)) continue; 
                double[] px = renderer.intersectionToPixel(i);
                if (Math.hypot(px[0] - mx, px[1] - my) < minDist) {
                    isHoveringTarget = true;
                    currentHoveredIntersectionId = i.getId(); 
                    break;
                }
            }
        } else if (clickMode == ClickMode.PLACE_ROAD) {
            double minDist = renderer.getHexSize() * 0.3;
            for (Path p : board.getAllPaths()) {
                if (isPathValidForHighlight(p)) {
                    double[] c = renderer.pathMidpointPixel(p);
                    if (Math.hypot(c[0] - mx, c[1] - my) < minDist) {
                        isHoveringTarget = true;
                        currentHoveredPathId = p.getId();
                        break;
                    }
                }
            }
        } else if (clickMode == ClickMode.MOVE_ROBBER) {
            double minDist = renderer.getHexSize();
            for (HexTile tile : board.getAllTiles()) {
                double[] px = renderer.tileToPixel(tile);
                if (Math.hypot(px[0] - mx, px[1] - my) < minDist) {
                    if (tile.getId() != renderer.getRobberTileId()) {
                        currentHoveredTileId = tile.getId();
                    }
                    break;
                }
            }
        }

        if (renderer.getHoveredTileId() != currentHoveredTileId) {
            renderer.setHoveredTileId(currentHoveredTileId);
            renderer.render();
        }

        if (renderer.getHoveredIntersectionId() != currentHoveredIntersectionId ||
            renderer.getHoveredPathId() != currentHoveredPathId) {
            renderer.setHoveredIntersectionId(currentHoveredIntersectionId);
            renderer.setHoveredPathId(currentHoveredPathId);
            renderer.render();
        }

        root.setCursor(isHoveringTarget ? javafx.scene.Cursor.HAND : javafx.scene.Cursor.DEFAULT);
    }

    private boolean isIntersectionValidForSettlement(Intersection intersection) {
        if (board == null || intersection == null || !intersection.isEmpty()) return false;
        for (Intersection neighbor : board.getAdjacentIntersections(intersection)) {
            if (!neighbor.isEmpty()) return false;
        }
        return true;
    }

    private boolean isPathValidForHighlight(Path path) {
        if (board == null || path == null || !path.isEmpty()) return false;
        if (facade.isSetupPhase()) {
            String pendingNodeId = facade.getPendingSetupIntersectionId();
            if (pendingNodeId != null) {
                return board.getIntersectionsOfPath(path).stream()
                        .anyMatch(i -> String.valueOf(i.getId()).equals(pendingNodeId));
            }
        }
        return true;
    }
}