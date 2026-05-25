package bananarep.manager;

import bananarep.context.BoardContext;
import bananarep.context.EconomyContext;
import bananarep.context.PlayerContext;
import bananarep.interfaces.Player;
import bananarep.model.board.HexTile;
import bananarep.model.board.ResourceType;

import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Mengelola semua hal terkait PurpleNimon (robber).
 *
 * Tanggung jawab:
 * 1. Penalti discard saat dadu = 7 (pemain dengan >7 kartu harus buang setengah)
 * 2. Perpindahan PurpleNimon ke tile baru
 * 3. Steal resource acak dari pemain yang berdekatan dengan tile tujuan
 * 4. Trigger yang sama saat KnightCard dimainkan (via CardManager)
 *
 * Dependency:
 * - BoardContext  : cek posisi PurpleNimon saat ini, tile tujuan, pemain di sekitar tile
 * - PlayerContext : cek siapa yang punya >7 kartu, siapa yang bisa dicuri
 * - EconomyContext: kembalikan kartu yang dibuang ke bank
 *
 * Selesaikan setelah:
 * - Orang 2 selesai PurpleNimon dan Board (untuk cek tile dan adjacency)
 * - Orang 3 selesai HumanPlayer (untuk cek dan manipulasi resource pemain)
 */
public class RobberManager {

    private final BoardContext boardContext;
    private final PlayerContext playerContext;
    private final EconomyContext economyContext;

    public RobberManager(BoardContext boardContext,
                         PlayerContext playerContext,
                         EconomyContext economyContext) {
        this.boardContext = boardContext;
        this.playerContext = playerContext;
        this.economyContext = economyContext;
    }

    /**
     * Dipanggil GameFacade saat dadu = 7.
     * Setiap pemain dengan >7 kartu wajib membuang floor(total/2) kartu.
     * @return map pemain → jumlah kartu yang harus dibuang (0 jika tidak kena)
     */
    public Map<Player, Integer> getDiscardRequirements() {
        // TODO: iterasi playerContext.getAllPlayers()
        // TODO: hitung total resource tiap pemain
        // TODO: kalau > 7, masukkan ke map dengan value floor(total/2)
        throw new UnsupportedOperationException("TODO: implementasi getDiscardRequirements");
    }

    /**
     * Eksekusi discard dari satu pemain.
     * Dipanggil DiscardDialogController setelah pemain memilih kartu yang dibuang.
     * @param player  pemain yang membuang
     * @param toDiscard map ResourceType → jumlah yang dibuang
     */
    public void executeDiscard(Player player, Map<ResourceType, Integer> toDiscard) {
        assert player != null : "Player tidak boleh null";
        assert toDiscard != null && !toDiscard.isEmpty() : "Discard map tidak boleh kosong";
        // TODO: validasi jumlah total == floor(getResourceTotal(player) / 2)
        // TODO: player.removeResource() untuk setiap entry
        // TODO: economyContext.returnToBank() untuk setiap entry
        throw new UnsupportedOperationException("TODO: implementasi executeDiscard");
    }

    /**
     * Pindahkan PurpleNimon ke tile tujuan.
     * Dipanggil MoveRobberCommand setelah tile dipilih pemain.
     * @param targetTile tile tujuan — harus berbeda dari posisi saat ini
     */
    public void moveRobber(HexTile targetTile) {
        assert targetTile != null : "Target tile tidak boleh null";
        // TODO: ambil posisi robber saat ini dari boardContext
        // TODO: assert targetTile != currentTile
        // TODO: set hasRobber lama = false
        // TODO: set hasRobber baru = true
        // TODO: update boardContext.robberPosition
        throw new UnsupportedOperationException("TODO: implementasi moveRobber");
    }

    /**
     * Ambil 1 resource acak dari victim dan berikan ke thief.
     * Dipanggil StealDialogController setelah pemain memilih korban.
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
     * Kembalikan list pemain yang bisa dicuri (punya bangunan di tile tujuan robber).
     * Dipanggil StealDialogController untuk menampilkan pilihan.
     * @param targetTile tile tempat robber baru ditempatkan
     * @param thief      pemain yang mencuri — dikecualikan dari list
     */
    public List<Player> getStealCandidates(HexTile targetTile, Player thief) {
        assert targetTile != null : "Target tile tidak boleh null";
        // TODO: ambil semua intersection yang adjacent ke targetTile dari boardContext
        // TODO: filter intersection yang punya bangunan
        // TODO: ambil owner bangunan yang bukan thief dan punya resource > 0
        throw new UnsupportedOperationException("TODO: implementasi getStealCandidates");
    }

    /**
     * Entry point saat KnightCard dimainkan — sama seperti dadu 7
     * tapi TANPA penalti discard ke pemain lain.
     */
    public void handleKnightCard(Player player, HexTile targetTile) {
        // TODO: moveRobber(targetTile)
        // TODO: tampilkan StealDialog via GameEventBus (publish ROBBER_MOVED)
        throw new UnsupportedOperationException("TODO: implementasi handleKnightCard");
    }
}
