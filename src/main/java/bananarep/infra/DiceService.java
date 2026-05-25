package bananarep.infra;

import java.util.Random;

/**
 * Layanan lemparan dadu.
 * Mode normal: RNG acak 1-6 per dadu.
 * Mode manual: nilai dadu diset dari luar (untuk keperluan testing dan demo asisten).
 */
public class DiceService {

    private final Random random = new Random();

    // Mode manual — null berarti pakai RNG normal
    private Integer manualDie1 = null;
    private Integer manualDie2 = null;

    // Hasil lemparan terakhir
    private int lastDie1 = 0;
    private int lastDie2 = 0;

    // ---------------------------------------------------------------
    // API utama
    // ---------------------------------------------------------------

    /**
     * Lempar dua dadu. Jika mode manual aktif, gunakan nilai manual.
     * @return total hasil dua dadu (2–12)
     */
    public int roll() {
        lastDie1 = (manualDie1 != null) ? manualDie1 : randomDie();
        lastDie2 = (manualDie2 != null) ? manualDie2 : randomDie();
        // Reset mode manual setelah satu lemparan
        manualDie1 = null;
        manualDie2 = null;
        return lastDie1 + lastDie2;
    }

    /**
     * Set nilai manual untuk lemparan berikutnya.
     * Dipanggil dari UI saat pemain ingin set nilai dadu secara manual (demo/testing).
     * @param die1 nilai dadu 1 (1–6)
     * @param die2 nilai dadu 2 (1–6)
     */
    public void setManualRoll(int die1, int die2) {
        if (die1 < 1 || die1 > 6 || die2 < 1 || die2 > 6)
            throw new IllegalArgumentException("Nilai dadu harus antara 1 dan 6");
        this.manualDie1 = die1;
        this.manualDie2 = die2;
    }

    /** Batalkan mode manual — kembali ke RNG normal. */
    public void clearManualRoll() {
        manualDie1 = null;
        manualDie2 = null;
    }

    public boolean isManualMode() { return manualDie1 != null; }

    // ---------------------------------------------------------------
    // Getter hasil terakhir (untuk ditampilkan di UI)
    // ---------------------------------------------------------------

    public int getLastDie1() { return lastDie1; }
    public int getLastDie2() { return lastDie2; }
    public int getLastTotal() { return lastDie1 + lastDie2; }

    // ---------------------------------------------------------------
    // Helper
    // ---------------------------------------------------------------

    private int randomDie() {
        return random.nextInt(6) + 1;
    }
}