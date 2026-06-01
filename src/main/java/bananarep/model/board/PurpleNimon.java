package bananarep.model.board;

import bananarep.context.BoardContext;

/**
 * Representasi PurpleNimon (robber) di papan permainan.
 *
 * PurpleNimon menyimpan posisi tile saat ini dan memvalidasi perpindahan.
 * Update flag hasRobber pada HexTile didelegasikan ke BoardContext agar
 * tidak ada duplikasi state antara PurpleNimon dan BoardContext.
 *
 * Dipakai oleh RobberManager (Orang 4) untuk mengelola mekanisme robber:
 * - Saat dadu = 7
 * - Saat KnightCard dimainkan
 */
public class PurpleNimon {

    private HexTile currentTile;
    private final BoardContext boardContext;

    /**
     * @param startTile    tile awal (selalu DESERT di awal permainan)
     * @param boardContext dipakai untuk update flag hasRobber saat pindah
     */
    public PurpleNimon(HexTile startTile, BoardContext boardContext) {
        if (startTile == null)
            throw new IllegalArgumentException("startTile tidak boleh null");
        if (boardContext == null)
            throw new IllegalArgumentException("boardContext tidak boleh null");
        this.currentTile = startTile;
        this.boardContext = boardContext;
    }

    // ---------------------------------------------------------------
    // API utama
    // ---------------------------------------------------------------

    /**
     * Pindahkan PurpleNimon ke tile tujuan.
     * Validasi: tile tujuan tidak boleh sama dengan posisi saat ini.
     *
     * @param destination tile tujuan
     * @throws IllegalArgumentException jika destination sama dengan posisi sekarang
     *                                  atau destination null
     */
    public void moveTo(HexTile destination) {
        if (destination == null)
            throw new IllegalArgumentException("Tile tujuan tidak boleh null");
        if (destination.getId() == currentTile.getId())
            throw new IllegalArgumentException(
                    "Purple Nimon cannot stay on the same tile (tile " + currentTile.getId() + ").");

        // Delegasikan update hasRobber ke BoardContext
        boardContext.setRobberHexId(destination.getId());
        this.currentTile = destination;
    }

    // ---------------------------------------------------------------
    // Getter
    // ---------------------------------------------------------------

    /** Tile yang saat ini ditempati PurpleNimon. */
    public HexTile getCurrentTile() {
        return currentTile;
    }

    /** ID tile yang saat ini ditempati — shortcut untuk RobberManager. */
    public int getCurrentTileId() {
        return currentTile.getId();
    }

    /**
     * Apakah tile tertentu saat ini ditempati PurpleNimon?
     * Dipakai ProductionManager untuk skip produksi tile yang ditempati.
     */
    public boolean isOn(HexTile tile) {
        return tile != null && tile.getId() == currentTile.getId();
    }

    @Override
    public String toString() {
        return "PurpleNimon{tile=" + currentTile.getId()
                + ", terrain=" + currentTile.getTerrain() + "}";
    }
}