package bananarep.manager;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import bananarep.context.BoardContext;
import bananarep.context.EconomyContext;
import bananarep.context.PlayerContext;
import bananarep.infra.GameEvent;
import bananarep.infra.GameEvent.EventType;
import bananarep.infra.GameEventBus;
import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.ResourceType;

/**
 * Mendistribusikan sumber daya ke semua pemain setelah dadu dilempar.
 *
 * Alur:
 * 1. Cari semua tile yang token-nya = hasil dadu dan bisa berproduksi
 * (isProducing())
 * 2. Untuk setiap tile, cek semua intersection di sekitarnya
 * 3. Jika ada bangunan di intersection, berikan sumber daya ke pemiliknya
 * (1 untuk Watchtower, 2 untuk Laboratory)
 * 4. Terapkan aturan bank finite:
 * - Jika bank kurang dan lebih dari 1 pemain terpengaruh → tidak ada yang dapat
 * - Jika bank kurang dan hanya 1 pemain terpengaruh → dia dapat sisanya
 */
public class ProductionManager {

    private final Board board;
    private final EconomyContext economyContext;
    private final PlayerContext playerContext;
    private final BoardContext boardContext;
    private final GameEventBus bus = GameEventBus.getInstance();

    public ProductionManager(Board board,
            EconomyContext economyContext,
            PlayerContext playerContext,
            BoardContext boardContext) {
        this.board = board;
        this.economyContext = economyContext;
        this.playerContext = playerContext;
        this.boardContext = boardContext;
    }

    public PlayerContext getPlayerContext(){
        return this.playerContext;
    }

    // ---------------------------------------------------------------
    // API utama — dipanggil TurnManager setelah dadu bukan 7
    // ---------------------------------------------------------------

    /**
     * Distribusikan sumber daya berdasarkan hasil dadu.
     * 
     * @param diceTotal hasil lemparan dadu (2–12, bukan 7)
     */
    public void produce(int diceTotal) {
        assert diceTotal >= 2 && diceTotal <= 12 && diceTotal != 7
                : "produce() tidak boleh dipanggil dengan diceTotal = 7";

        // Tile yang aktif = token cocok DAN tidak ada robber DAN bukan desert
        List<HexTile> activeTiles = board.getTilesWithToken(diceTotal);

        // Kumpulkan dulu semua permintaan sumber daya sebelum distribusi
        // Key: ResourceType, Value: map pemain → jumlah yang akan diterima
        Map<ResourceType, Map<Player, Integer>> demands = new EnumMap<>(ResourceType.class);

        for (HexTile tile : activeTiles) {
            if (tile.getId() == boardContext.getRobberHexId()) {
                continue; 
            }
            ResourceType resource = tile.produceResource();
            if (resource == null)
                continue;

            List<Intersection> intersections = board.getIntersectionsOfTile(tile);
            for (Intersection intersection : intersections) {
                if (intersection.isEmpty())
                    continue;

                bananarep.model.player.Building building = intersection.getBuilding();
                Player owner = building.getOwner();
                int amount = building.getVictoryPoints() >= 2 ? 2 : 1;
                // Laboratorium punya 2 VP → dapat 2 resource
                // Watchtower punya 1 VP → dapat 1 resource

                demands.computeIfAbsent(resource, k -> new LinkedHashMap<>())
                        .merge(owner, amount, Integer::sum);
            }
        }

        // Kumpulkan data untuk ringkasan (Summary)
        Map<String, Map<String, Integer>> summary = new LinkedHashMap<>();

        // Distribusikan dengan aturan bank finite
        for (Map.Entry<ResourceType, Map<Player, Integer>> entry : demands.entrySet()) {
            ResourceType resource = entry.getKey();
            Map<Player, Integer> recipients = entry.getValue();

            int totalNeeded = recipients.values().stream().mapToInt(Integer::intValue).sum();
            int available = economyContext.getBankAmount(resource);

            // Cek shortage SEBELUM skip, agar BANK_SHORTAGE ter-publish meski bank = 0
            if (available < totalNeeded) {
                if (recipients.size() > 1) {
                    // Lebih dari 1 pemain terpengaruh → tidak ada yang dapat
                    bus.publish(new GameEvent(EventType.BANK_SHORTAGE, "SYSTEM", resource));
                    continue;
                } else {
                    // Hanya 1 pemain → dia dapat sisanya (bisa 0 jika bank kosong)
                    if (available > 0) {
                        Player sole = recipients.keySet().iterator().next();
                        giveResource(sole, resource, available);
                        summary.computeIfAbsent(sole.getName(), k -> new LinkedHashMap<>())
                               .merge(resource.name(), available, Integer::sum);
                    }
                    continue;
                }
            }
            if (available <= 0)
                continue;

            // Bank cukup → distribusikan normal
            for (Map.Entry<Player, Integer> r : recipients.entrySet()) {
                giveResource(r.getKey(), resource, r.getValue());
                summary.computeIfAbsent(r.getKey().getName(), k -> new LinkedHashMap<>())
                       .merge(resource.name(), r.getValue(), Integer::sum);
            }
        }

        if (!summary.isEmpty()) {
            bus.publish(new GameEvent(EventType.PRODUCTION_SUMMARY, "SYSTEM",
                    new GameEvent.ProductionSummaryPayload(summary)));
        }
    }

    /**
     * Distribusikan sumber daya awal setelah setup (Putaran Kedua).
     * Setiap pemain dapat 1 sumber daya dari setiap tile di sekitar Watchtower
     * keduanya.
     *
     * @param player         pemain yang menerima sumber daya awal
     * @param intersectionId ID intersection tempat Watchtower kedua diletakkan
     */
    public void giveInitialResources(Player player, int intersectionId) {
        Intersection intersection = board.getIntersectionById(intersectionId);
        if (intersection == null)
            return;

        Map<String, Map<String, Integer>> summary = new LinkedHashMap<>();
        List<HexTile> adjacentTiles = board.getTilesOfIntersection(intersection);
        for (HexTile tile : adjacentTiles) {
            ResourceType resource = tile.produceResource();
            if (resource == null)
                continue; // desert tidak menghasilkan apa-apa

            int available = economyContext.getBankAmount(resource);
            if (available > 0) {
                giveResource(player, resource, 1);
                summary.computeIfAbsent(player.getName(), k -> new LinkedHashMap<>())
                        .merge(resource.name(), 1, Integer::sum);
            }
        }

        if (!summary.isEmpty()) {
            bus.publish(new GameEvent(EventType.PRODUCTION_SUMMARY, "SYSTEM",
                    new GameEvent.ProductionSummaryPayload(summary)));
        }
    }

    // ---------------------------------------------------------------
    // Helper
    // ---------------------------------------------------------------

    private void giveResource(Player player, ResourceType resource, int amount) {
        economyContext.takeFromBank(resource, amount);
        player.addResource(resource, amount);
        bus.publish(new GameEvent(EventType.RESOURCE_PRODUCED, player.getName(),
                new GameEvent.ResourceProducedPayload(
                        player.getName(), resource.name(), amount)));
    }
}