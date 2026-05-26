package bananarep.model.build;

import java.util.List;

import bananarep.exception.BuildException;
import bananarep.exception.BuildException.Reason;
import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.board.Intersection;
import bananarep.model.board.Path;
import bananarep.model.player.Building;

/**
 * Berisi HANYA logika validasi aturan pembangunan — tanpa side effect.
 *
 * Dipisahkan dari BuildManager agar setiap metode mudah di-unit-test
 * dan agar BuildManager hanya bertanggung jawab mengeksekusi (SRP).
 */
public class BuildValidator {

    // ---------------------------------------------------------------
    // Validasi: Pipa Transportasi
    // ---------------------------------------------------------------

    public void validateRoad(Board board, Player player, Path path) {
        if (!path.isEmpty()) {
            throw new BuildException(Reason.PATH_OCCUPIED,
                "Path " + path.getId() + " sudah ditempati jalan lain.");
        }
        if (!isPathConnectedToPlayer(board, player, path)) {
            throw new BuildException(Reason.NOT_CONNECTED,
                "Jalan harus terhubung ke bangunan atau jalan milik Anda.");
        }
    }

    // ---------------------------------------------------------------
    // Validasi: Pos Pantau
    // ---------------------------------------------------------------

    public void validateSettlement(Board board, Player player,
                                   Intersection intersection, boolean setupPhase) {
        // Cek 1: intersection kosong
        if (!intersection.isEmpty()) {
            throw new BuildException(Reason.INTERSECTION_OCCUPIED,
                "Persimpangan " + intersection.getId() + " sudah ditempati bangunan.");
        }

        // Cek 2: Distance Rule
        List<Intersection> neighbors = board.getAdjacentIntersections(intersection);
        for (Intersection neighbor : neighbors) {
            if (!neighbor.isEmpty()) {
                throw new BuildException(Reason.DISTANCE_RULE_VIOLATED,
                    "Jarak terlalu dekat dengan bangunan lain (Distance Rule).");
            }
        }

        // Cek 3: koneksi ke jalan milik player (skip saat setup)
        if (!setupPhase && !isIntersectionConnectedToPlayerRoad(board, player, intersection)) {
            throw new BuildException(Reason.NOT_CONNECTED,
                "Pos Pantau harus terhubung ke minimal 1 Pipa Transportasi milik Anda.");
        }
    }

    // ---------------------------------------------------------------
    // Validasi: Laboratorium (upgrade dari Watchtower)
    // ---------------------------------------------------------------

    public void validateCity(Player player, Intersection intersection) {
        if (intersection.isEmpty()) {
            throw new BuildException(Reason.NOT_A_SETTLEMENT,
                "Tidak ada bangunan di persimpangan " + intersection.getId() + ".");
        }

        Building building = intersection.getBuilding();

        // Pakai polymorphism — cek isUpgradeable() tanpa instanceof
        if (!building.isUpgradeable()) {
            throw new BuildException(Reason.UPGRADE_REQUIRED,
                "Hanya Pos Pantau yang bisa di-upgrade menjadi Laboratorium.");
        }

        if (!building.getOwner().getName().equals(player.getName())) {
            throw new BuildException(Reason.WRONG_OWNER,
                "Bangunan di persimpangan " + intersection.getId() + " bukan milik Anda.");
        }
    }

    // ---------------------------------------------------------------
    // Helper: konektivitas
    // ---------------------------------------------------------------

    private boolean isPathConnectedToPlayer(Board board, Player player, Path path) {
        List<Intersection> endpoints = board.getIntersectionsOfPath(path);
        for (Intersection ep : endpoints) {
            if (!ep.isEmpty() && ep.getBuilding().getOwner().getName().equals(player.getName())) {
                return true;
            }
            for (Path adjPath : board.getPathsFromIntersection(ep)) {
                if (adjPath.getId() == path.getId()) continue;
                if (!adjPath.isEmpty()
                        && adjPath.getOwner().getName().equals(player.getName())) {
                    if (ep.isEmpty() || ep.getBuilding().getOwner().getName().equals(player.getName())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean isIntersectionConnectedToPlayerRoad(Board board, Player player,
                                                         Intersection intersection) {
        for (Path path : board.getPathsFromIntersection(intersection)) {
            if (!path.isEmpty() && path.getOwner().getName().equals(player.getName())) {
                return true;
            }
        }
        return false;
    }
}