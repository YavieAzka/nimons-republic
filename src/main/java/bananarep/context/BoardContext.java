package bananarep.context;

import bananarep.model.board.HexTile;
import bananarep.model.board.Harbor;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class BoardContext {
    private final List<HexTile> tiles;
    private final List<Harbor> harbors;
    private final Map<Integer, HexTile> tileById;
    private int robberHexId;

    public BoardContext(List<HexTile> tiles, List<Harbor> harbors, int robberHexId) {
        this.tiles = tiles;
        this.harbors = harbors;
        this.robberHexId = robberHexId;
        this.tileById = tiles.stream()
                .collect(Collectors.toMap(HexTile::getId, t -> t));
    }

    public List<HexTile> getAllTiles() { return tiles; }
    public List<Harbor> getAllHarbors() { return harbors; }
    public HexTile getTileById(int id) { return tileById.get(id); }
    public int getRobberHexId() { return robberHexId; }

    public void setRobberHexId(int newHexId) {
        HexTile old = tileById.get(robberHexId);
        HexTile next = tileById.get(newHexId);
        if (old != null) old.setHasRobber(false);
        if (next != null) next.setHasRobber(true);
        this.robberHexId = newHexId;
    }

    public List<HexTile> getTilesByToken(int token) {
        return tiles.stream()
                .filter(t -> t.getNumToken() == token)
                .collect(Collectors.toList());
    }
}