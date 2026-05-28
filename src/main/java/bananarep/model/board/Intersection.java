package bananarep.model.board;

import bananarep.model.player.Building;

/**
 * Titik pertemuan antara 1–3 petak heksagonal.
 * Hanya menyimpan ID dan bangunan yang ada di sini (nullable).
 * Semua relasi topologi (ke tile, ke path, ke intersection tetangga)
 * disimpan di Board. bukan di sini.
 */
public class Intersection {

    private final int id;
    private Building building; // null jika belum ada bangunan

    public Intersection(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public Building getBuilding() {
        return building;
    }

    /**
     * Menempatkan bangunan di intersection ini.
     * Validasi (distance rule, konektivitas, dsb.) dilakukan di BuildManager —
     * bukan di sini.
     */
    public void setBuilding(Building building) {
        this.building = building;
    }

    public boolean isEmpty() {
        return building == null;
    }

    // /** Mengembalikan warna pemain pemilik bangunan, atau null jika kosong. */
    // public bananarep.model.player.PlayerColor getOwnerColor() {
    // return building == null ? null : building.getOwnerColor();
    // }

    @Override
    public String toString() {
        return "Intersection{id=" + id + ", building=" + (building == null ? "none" : building) + "}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Intersection))
            return false;
        return id == ((Intersection) o).id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    public bananarep.interfaces.Player getOwner() {
        return building == null ? null : building.getOwner();
    }
}