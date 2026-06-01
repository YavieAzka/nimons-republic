package bananarep.plugin;

import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.interfaces.PlayerStrategy;
import bananarep.infra.GameFacade;
import bananarep.model.board.Intersection;
import bananarep.model.board.Board;
import bananarep.model.board.HexTile;
import java.util.List;

/**
 * Strategi bot yang fokus pada pembangunan watchtower dan upgrade ke laboratory.
 * Digunakan untuk memverifikasi integrasi BuildWatchtowerCommand.
 */
public class BuilderBotStrategy implements PlayerStrategy {

    @Override
    public void takeTurn(GameState state, Player player) {
        if (!(state instanceof GameFacade)) return;
        GameFacade facade = (GameFacade) state;
        Board board = facade.getBoard();

        // 1. Prioritaskan upgrade ke Laboratory (City) jika mampu
        if (facade.canBuildCity(player)) {
            for (Intersection inter : board.getAllIntersections()) {
                // Cari watchtower milik sendiri yang belum di-upgrade
                if (inter.getBuilding() != null && 
                    inter.getBuilding().getOwner().equals(player) && 
                    inter.getBuilding().getBuildingType().equalsIgnoreCase("WATCHTOWER")) {
                    
                    System.out.println("[BuilderBot] Mencoba upgrade ke Laboratory di " + inter.getId());
                    facade.buildCity(player, inter.getId());
                    return; // Selesai untuk aksi ini
                }
            }
        }

        // 2. Jika tidak bisa upgrade, coba bangun Watchtower (Settlement)
        if (facade.canBuildSettlement(player)) {
            List<Intersection> validInters = board.getAllIntersections().stream()
                .filter(i -> i.isEmpty())
                .collect(java.util.stream.Collectors.toList());
            
            if (!validInters.isEmpty()) {
                // Sort by production value (Greedy)
                validInters.sort((a, b) -> {
                    double valA = calculateIntersectionValue(facade, a);
                    double valB = calculateIntersectionValue(facade, b);
                    return Double.compare(valB, valA); // Descending
                });

                for (Intersection inter : validInters) {
                    try {
                        System.out.println("[BuilderBot] Mencoba bangun Watchtower di " + inter.getId() + " (Value: " + calculateIntersectionValue(facade, inter) + ")");
                        facade.buildSettlement(player, inter.getId());
                        return; // Selesai jika berhasil
                    } catch (Exception e) {
                        // Jika gagal karena aturan Catan (misal: distance rule), lanjut cari intersection lain
                    }
                }
            }
        }

        // 3. Jika resource banyak tapi tidak bisa bangun gedung, mungkin butuh jalan (Road)
        if (facade.canBuildRoad(player)) {
             List<bananarep.model.board.Path> validPaths = board.getAllPaths().stream()
                 .filter(p -> p.isEmpty())
                 .collect(java.util.stream.Collectors.toList());
             
             // Randomize paths to avoid predictable behavior
             java.util.Collections.shuffle(validPaths);

             for (bananarep.model.board.Path path : validPaths) {
                 try {
                     facade.buildRoad(player, String.valueOf(path.getId()));
                     return;
                 } catch (Exception e) {}
             }
        }
    }

    private double calculateIntersectionValue(GameFacade facade, Intersection inter) {
        if (facade.getBoard() == null) return 0;
        java.util.List<HexTile> tiles = facade.getBoard().getTilesOfIntersection(inter);
        double totalValue = 0;
        for (HexTile tile : tiles) {
            if (tile.getTerrain() == bananarep.model.board.TerrainType.DESERT) continue;
            int token = tile.getNumToken();
            int dots = 6 - Math.abs(7 - token);
            totalValue += dots;
        }
        return totalValue;
    }

    @Override
    public String getStrategyName() {
        return "Builder Bot";
    }
}
