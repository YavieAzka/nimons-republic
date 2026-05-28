package bananarep.model.board;

import bananarep.model.player.Road;

/**
 * Sisi antara dua Intersection — tempat Pipa Transportasi dibangun.
 * Hanya menyimpan ID dan road yang ada di sini (nullable).
 * Semua relasi topologi disimpan di Board.
 */
public class Path {

    private final int id;
    private Road road; // null jika belum ada road

    public Path(int id) {
        this.id = id;
    }

    // ---------------------------------------------------------------
    // Getter & setter
    // ---------------------------------------------------------------

    public int getId() {
        return id;
    }

    public Road getRoad() {
        return road;
    }

    /**
     * Menempatkan road di path ini.
     * Validasi konektivitas dilakukan di BuildManager — bukan di sini.
     */
    public void setRoad(Road road) {
        this.road = road;
    }

    public boolean isEmpty() {
        return road == null;
    }

    // /** Mengembalikan warna pemain pemilik road, atau null jika kosong. */
    // public bananarep.model.player.PlayerColor getOwnerColor() {
    // return road == null ? null : road.getOwnerColor();
    // }

    @Override
    public String toString() {
        return "Path{id=" + id + ", road=" + (road == null ? "none" : road) + "}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Path))
            return false;
        return id == ((Path) o).id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    public bananarep.interfaces.Player getOwner() {
        return road == null ? null : road.getOwner();
    }
}