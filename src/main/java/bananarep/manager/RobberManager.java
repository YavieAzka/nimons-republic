package bananarep.manager;

import bananarep.context.BoardContext;
import bananarep.context.EconomyContext;
import bananarep.context.PlayerContext;
import bananarep.infra.GameEvent;
import bananarep.infra.GameEventBus;
import bananarep.interfaces.Player;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.ResourceType;
import bananarep.model.board.Board;
// import bananarep.model.board.Intersection;
// import bananarep.model.board.ResourceType;
// import bananarep.infra.GameEvent;
// import bananarep.infra.GameEventBus;
import java.util.ArrayList;

// import java.util.ArrayList;
import java.util.List;
import java.util.Map;
// import java.util.Random;

/**
 * Mengelola semua hal terkait PurpleNimon (robber).
 *
 * Tanggung jawab:
 * 1. Penalti discard saat dadu = 7 (pemain dengan >7 kartu harus buang
 * setengah)
 * 2. Perpindahan PurpleNimon ke tile baru
 * 3. Steal resource acak dari pemain yang berdekatan dengan tile tujuan
 * 4. Trigger yang sama saat KnightCard dimainkan (via CardManager)
 *
 * Dependency:
 * - BoardContext : cek posisi PurpleNimon saat ini, tile tujuan, pemain di
 * sekitar tile
 * - PlayerContext : cek siapa yang punya >7 kartu, siapa yang bisa dicuri
 * - EconomyContext: kembalikan kartu yang dibuang ke bank
 *
 * Selesaikan setelah:
 * - Orang 2 selesai PurpleNimon dan Board (untuk cek tile dan adjacency)
 * - Orang 3 selesai HumanPlayer (untuk cek dan manipulasi resource pemain)
 */
public class RobberManager {
    private final Board board;
    private final BoardContext boardContext;
    private final PlayerContext playerContext;
    private final EconomyContext economyContext;

    public RobberManager(Board board,
            BoardContext boardContext,
            PlayerContext playerContext,
            EconomyContext economyContext) {
        this.board = board;
        this.boardContext = boardContext;
        this.playerContext = playerContext;
        this.economyContext = economyContext;
    }

    public Map<Player, Integer> getDiscardRequirements() {
        // TODO: iterasi playerContext.getAllPlayers()
        // TODO: hitung total resource tiap pemain
        // TODO: kalau > 7, masukkan ke map dengan value floor(total/2)
        throw new UnsupportedOperationException("TODO: implementasi getDiscardRequirements");
    }

    public void executeDiscard(Player player, Map<ResourceType, Integer> toDiscard) {
        assert player != null : "Player tidak boleh null";
        assert toDiscard != null && !toDiscard.isEmpty() : "Discard map tidak boleh kosong";
        // TODO: validasi jumlah total == floor(getResourceTotal(player) / 2)
        // TODO: player.removeResource() untuk setiap entry
        // TODO: economyContext.returnToBank() untuk setiap entry
        throw new UnsupportedOperationException("TODO: implementasi executeDiscard");
    }

    public HexTile getCurrentRobberTile() {
        return boardContext.getTileById(boardContext.getRobberHexId());
    }

    // Pindahkan PurpleNimon ke tile tujuan.
    public void moveRobber(HexTile targetTile) {
        assert targetTile != null : "Target tile tidak boleh null";
        HexTile current = boardContext.getTileById(boardContext.getRobberHexId());
        assert current == null || current.getId() != targetTile.getId()
                : "PurpleNimon tidak bisa tetap di tile yang sama";
        boardContext.setRobberHexId(targetTile.getId());
        GameEventBus.getInstance().publish(
                new GameEvent(GameEvent.EventType.ROBBER_MOVED,
                        "SYSTEM", String.valueOf(targetTile.getId())));
    }

    /**
     * Ambil 1 resource acak dari victim dan berikan ke thief.
     * Dipanggil StealDialogController setelah pemain memilih korban.
     * 
     * @param thief  pemain yang mencuri
     * @param victim pemain yang dicuri
     */
    public void stealRandom(Player thief, Player victim) {
        assert thief != null && victim != null : "Thief dan victim tidak boleh null";
        assert !thief.equals(victim) : "Tidak bisa mencuri dari diri sendiri";
        // TODO: kumpulkan semua resource yang dimiliki victim
        // TODO: pilih 1 secara acak
        // TODO: victim.removeResource(chosen, 1)
        // TODO: thief.addResource(chosen, 1)
        throw new UnsupportedOperationException("TODO: implementasi stealRandom");
    }

    /**
     * Kembalikan list pemain yang bisa dicuri (punya bangunan di tile tujuan
     * robber).
     * Dipanggil StealDialogController untuk menampilkan pilihan.
     * 
     * @param targetTile tile tempat robber baru ditempatkan
     * @param thief      pemain yang mencuri — dikecualikan dari list
     */
    public List<Player> getStealCandidates(HexTile targetTile, Player thief) {
        assert targetTile != null : "Target tile tidak boleh null";
        List<Player> candidates = new ArrayList<>();
        for (Intersection intersection : board.getIntersectionsOfTile(targetTile)) {
            if (intersection.isEmpty())
                continue;
            Player owner = intersection.getBuilding().getOwner();
            if (owner == null || owner.equals(thief))
                continue;
            // cek punya resource > 0
            boolean hasResource = false;
            for (ResourceType r : ResourceType.values()) {
                if (owner.getResourceCount(r) > 0) {
                    hasResource = true;
                    break;
                }
            }
            if (hasResource && !candidates.contains(owner)) {
                candidates.add(owner);
            }
        }
        return candidates;
    }

    /**
     * Entry point saat KnightCard dimainkan — sama seperti dadu 7
     * tapi TANPA penalti discard ke pemain lain.
     */
    public void handleKnightCard(Player player, HexTile targetTile) {
        assert player != null && targetTile != null : "Player dan targetTile tidak boleh null";
        moveRobber(targetTile);
        GameEventBus.getInstance().publish(
                new GameEvent(GameEvent.EventType.KNIGHT_PLAYED, player.getName(),
                        new GameEvent.KnightPlayedPayload(
                                player.getName(),
                                String.valueOf(targetTile.getId()),
                                null)));
    }
}
