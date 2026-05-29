package bananarep.manager;

import java.util.List;
import java.util.Map;

import bananarep.interfaces.Bank;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.board.Harbor;
import bananarep.model.board.Intersection;
import bananarep.model.board.ResourceType;
import bananarep.model.player.Building;

/**
 * Mengelola seluruh sistem perdagangan dalam permainan Banana Republic.
 * 
 * Business rule:
 * * Trade hanya boleh dilakukan di Fase 2 (setelah dadu dilempar).
 * * Transaksi harus melibatkan pemain aktif
 * * * pemain non-aktif tidak bisa berdagang di antara sesama mereka.
 * * Tidak boleh "memberi" kartu secara cuma-cuma 
 * * * (setiap transaksi harus ada pertukaran dari kedua pihak)
 * * Tidak boleh menukar sumber daya sejenis (misalnya 2 Kayu ditukar 1 Kayu)
 *
 * Domestic Trade:
 * Tahap 1
 * * Pemain Aktif (A) menentukan offerMap dan requestMap.
 * * Sistem menyaring pemain lain yang punya cukup resource.
 * * A memilih satu target (B) dari daftar pemain yang disaring.
 *
 * Tahap 2
 * * Accept: do the trade
 * * Reject: fallback
 * * Counter: tahap 3
 *
 * Tahap 3
 * * Pihak yang mendapat Counter kembali ke Tahap 2
 * * Berlanjut hingga salah satu pihak Accept/Reject
 *
 * Maritime Trade: 
 * Rasio ditentukan oleh pelabuhan yang dimiliki pemain:
 * * 4:1 – default (tanpa pelabuhan)
 * * 3:1 – Generic Port
 * * 2:1 – Specific Port (sesuai jenis resource)
 */
public class TradeManager {

    private final GameState gameState;
    private final Board board;

    public TradeManager(GameState gameState, Board board) {
        assert gameState != null : "GameState tidak boleh null";
        assert board != null : "Board tidak boleh null";
        this.gameState = gameState;
        this.board = board;
    }

    /**
     * Menyaring pemain lain yang dapat dijadikan target trade
     * 
     * @param offeringPlayer pemain aktif yang mengajukan penawaran
     * @param allPlayers     seluruh pemain dalam game
     * @param requestMap     resource yang ingin diperoleh offeringPlayer
     * @return daftar pemain yang bisa menerima penawaran
     */
    public List<Player> getEligibleTradeTargets(Player offeringPlayer,
                                                List<Player> allPlayers,
                                                Map<ResourceType, Integer> requestMap) {
        return allPlayers.stream()
                .filter(p -> !p.equals(offeringPlayer))
                .filter(p -> canAcceptTrade(p, requestMap))
                .toList();
    }

    /**
     * Memeriksa apakah seorang pemain memiliki cukup resource
     *
     * @param respondingPlayer pemain target
     * @param requestMap       resource yang diminta dari target
     * @return true jika target punya cukup resource
     */
    public boolean canAcceptTrade(Player respondingPlayer, Map<ResourceType, Integer> requestMap) {
        for (Map.Entry<ResourceType, Integer> entry : requestMap.entrySet()) {
            int needed = entry.getValue();
            if (needed <= 0) continue;
            if (respondingPlayer.getResourceCount(entry.getKey()) < needed) {
                return false;
            }
        }
        return true;
    }

    /**
     * Validasi aturan bisnis untuk penawaran Player Trade sebelum dikirim atau diterima. 
     * 
     * @param offerMap                  resource yang diberikan offeringPlayer (boleh campuran)
     * @param requestMap                resource yang diberikan requestedPlayer (boleh campuran)
     * @throws IllegalTradeException    jika salah satu aturan dilanggar
     */
    public void validateTradeOffer(Map<ResourceType, Integer> offerMap, Map<ResourceType, Integer> requestMap) {
        int totalOffer   = offerMap.values().stream().mapToInt(v -> Math.max(v, 0)).sum();
        int totalRequest = requestMap.values().stream().mapToInt(v -> Math.max(v, 0)).sum();

        if (totalOffer == 0) {
            throw new IllegalTradeException(
                "Penawaran tidak valid: sisi OFFER tidak boleh kosong (larangan hibah).");
        }
        if (totalRequest == 0) {
            throw new IllegalTradeException(
                "Penawaran tidak valid: sisi REQUEST tidak boleh kosong (larangan hibah).");
        }

        for (ResourceType r : ResourceType.values()) {
            int offered   = offerMap.getOrDefault(r, 0);
            int requested = requestMap.getOrDefault(r, 0);
            if (offered > 0 && requested > 0) {
                throw new IllegalTradeException(
                    "Penawaran tidak valid: resource " + r.name()
                    + " muncul di kedua sisi. Tidak boleh menukar sumber daya sejenis.");
            }
        }
    }

    /**
     * Validasi dan eksekusi Player Trade — dipanggil setelah kedua pihak
     * menyepakati offerMap dan requestMap (Accept tanpa Counter-Offer lagi).
     *
     * Selain validasi kepemilikan resource, metode ini juga menegakkan
     * aturan bisnis via {@link #validateTradeOffer}.
     *
     * @param offeringPlayer  pemain yang memberikan offerMap
     * @param requestedPlayer pemain yang memberikan requestMap
     * @param offerMap        resource dari offeringPlayer → requestedPlayer
     * @param requestMap      resource dari requestedPlayer → offeringPlayer
     * @throws IllegalTradeException jika validasi gagal
     */
    public void acceptPlayerTrade(Player offeringPlayer,
                                  Player requestedPlayer,
                                  Map<ResourceType, Integer> offerMap,
                                  Map<ResourceType, Integer> requestMap) {
        
        assert offeringPlayer != null : "offeringPlayer tidak boleh null";
        assert requestedPlayer != null : "requestedPlayer tidak boleh null";
        assert offerMap != null : "offerMap tidak boleh null";
        assert requestMap != null : "requestMap tidak boleh null";

        validateTradeOffer(offerMap, requestMap);

        // cek offeringPlayer
        for (Map.Entry<ResourceType, Integer> entry : offerMap.entrySet()) {
            int needed = entry.getValue();
            if (needed <= 0) continue;
            int cnt = offeringPlayer.getResourceCount(entry.getKey());
            if (cnt < needed) {
                throw new IllegalTradeException(
                    offeringPlayer.getName() + " tidak punya cukup " + entry.getKey()
                    + ": butuh " + needed + ", punya " + cnt + "."
                );
            }
        }

        // cek requestedPlayer
        for (Map.Entry<ResourceType, Integer> entry : requestMap.entrySet()) {
            int needed = entry.getValue();
            if (needed <= 0) continue;
            int cnt = requestedPlayer.getResourceCount(entry.getKey());
            if (cnt < needed) {
                throw new IllegalTradeException(
                    requestedPlayer.getName() + " tidak punya cukup " + entry.getKey()
                    + ": butuh " + needed + ", punya " + cnt + "."
                );
            }
        }

        // offeringPlayer ke requestedPlayer
        for (Map.Entry<ResourceType, Integer> entry : offerMap.entrySet()) {
            int amount = entry.getValue();
            if (amount <= 0) continue;
            offeringPlayer.removeResource(entry.getKey(), amount);
            requestedPlayer.addResource(entry.getKey(), amount);
        }

        // requestedPlayer ke offeringPlayer
        for (Map.Entry<ResourceType, Integer> entry : requestMap.entrySet()) {
            int amount = entry.getValue();
            if (amount <= 0) continue;
            requestedPlayer.removeResource(entry.getKey(), amount);
            offeringPlayer.addResource(entry.getKey(), amount);
        }
    }

    /**
     * Menghitung rasio perdagangan terbaik yang berhak didapat pemain pada jenis resource tertentu
     *
     * @param player        pemain yang ingin berdagang
     * @param offerResource resource yang ingin dijual
     * @return bestRatio: 2, 3, atau 4
     */
    public int getBestPortRatio(Player player, ResourceType offerResource) {
        int bestRatio = 4;

        for (Intersection intersection : board.getAllIntersections()) {
            Building building = intersection.getBuilding();
            
            if (building == null || !building.getOwner().equals(player)) continue;

            List<Harbor> harbors = board.getHarborsAtIntersection(intersection);
            for (Harbor harbor : harbors) {
                int ratio = harbor.getTradeRatio();
                if (ratio == 2 && harbor.getResourceType() == offerResource) {
                    return 2;
                }
                else if (ratio == 3) {
                    bestRatio = Math.min(bestRatio, 3);
                } // else illegal?
            }
        }

        return bestRatio;
    }

    /**
     * Validasi dan eksekusi Bank Trade (Maritime Trade).
     *
     * @param player          pemain yang berdagang
     * @param offerResource   resource yang dijual ke bank (satu jenis)
     * @param offerAmount     jumlah yang dijual (harus = portRatio x receiveAmount)
     * @param receiveResource resource yang diterima dari bank
     * @param receiveAmount   jumlah yang diterima dari bank
     * @param portRatio       rasio: 4 (default), 3 (umum), 2 (khusus)
     * @throws IllegalTradeException jika validasi gagal
     */
    public void doMaritimeTrade(Player player,
                                 ResourceType offerResource,
                                 int offerAmount,
                                 ResourceType receiveResource,
                                 int receiveAmount,
                                 int portRatio) {
        assert player != null : "Player tidak boleh null";
        assert offerResource != null : "offerResource tidak boleh null";
        assert receiveResource != null : "receiveResource tidak boleh null";
        assert offerAmount > 0 : "offerAmount harus positif";
        assert receiveAmount > 0 : "receiveAmount harus positif";
        assert portRatio == 2 || portRatio == 3 || portRatio == 4
                : "portRatio harus 2, 3, atau 4";

        if (offerResource == receiveResource) {
            throw new IllegalTradeException(
                "Bank Trade tidak valid: tidak boleh menukar resource yang sama ("
                + offerResource.name() + " ↔ " + receiveResource.name() + ").");
        }

        if (offerAmount != portRatio * receiveAmount) {
            throw new IllegalTradeException(
                "Rasio tidak sesuai: untuk rasio " + portRatio + ":1, menjual "
                + offerAmount + " harus menghasilkan " + (offerAmount / portRatio)
                + " (diminta " + receiveAmount + ").");
        }

        // cek player
        int playerResCnt = player.getResourceCount(offerResource);
        if (playerResCnt < offerAmount) {
            throw new IllegalTradeException(
                player.getName() + " tidak punya cukup " + offerResource
                + ": butuh " + offerAmount + ", punya " + playerResCnt + "."
            );
        }

        // cek stok bank
        Bank bank = gameState.getBank();
        if (!bank.hasResource(receiveResource, receiveAmount)) {
            throw new IllegalTradeException(
                "Bank tidak punya cukup " + receiveResource
                + " (diminta " + receiveAmount + ")."
            );
        }

        // offer
        player.removeResource(offerResource, offerAmount);
        bank.returnResource(offerResource, offerAmount);

        // request
        bank.takeResource(receiveResource, receiveAmount);
        player.addResource(receiveResource, receiveAmount);
    }

    /**
     * Cek apakah player punya cukup resource dan bank punya resource yang dituju.
     *
     * @param player          pemain yang ingin berdagang
     * @param offerResource   resource yang ingin dijual
     * @param receiveResource resource yang ingin dibeli
     * @return true jika trade valid
     */
    public boolean canDoMaritimeTrade(Player player,
                                       ResourceType offerResource,
                                       ResourceType receiveResource) {
        if (offerResource == receiveResource) return false;
        int ratio = getBestPortRatio(player, offerResource);
        return player.getResourceCount(offerResource) >= ratio
                && gameState.getBank().hasResource(receiveResource, 1);
    }

    /**
     * Dilempar saat trade melanggar aturan game.
     */
    public static class IllegalTradeException extends RuntimeException {
        public IllegalTradeException(String message) {
            super(message);
        }
    }
}
