package bananarep;

import bananarep.infra.DiceService;
import org.junit.jupiter.api.*;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("DiceService")
class DiceServiceTest {

    @Nested @DisplayName("Roll Normal (RNG)")
    class RollNormal {
        @Test void hasilAntara2dan12() {
            DiceService d = new DiceService();
            for (int i = 0; i < 100; i++) { int t = d.roll(); assertTrue(t >= 2 && t <= 12, "total=" + t); }
        }
        @Test void dieIndividual1sampai6() {
            DiceService d = new DiceService();
            for (int i = 0; i < 100; i++) { d.roll(); assertTrue(d.getLastDie1() >= 1 && d.getLastDie1() <= 6); assertTrue(d.getLastDie2() >= 1 && d.getLastDie2() <= 6); }
        }
        @Test void menghasilkanVariasi() {
            DiceService d = new DiceService(); Set<Integer> seen = new HashSet<>();
            for (int i = 0; i < 200; i++) seen.add(d.roll());
            assertTrue(seen.size() >= 5, "hanya " + seen.size() + " nilai unik");
        }
        @Test void lastTotalKonsisten() {
            DiceService d = new DiceService();
            for (int i = 0; i < 20; i++) { d.roll(); assertEquals(d.getLastDie1() + d.getLastDie2(), d.getLastTotal()); }
        }
    }

    @Nested @DisplayName("Mode Manual")
    class ModeManual {
        @Test void manual3plus4adalah7()  { DiceService d = new DiceService(); d.setManualRoll(3,4); assertEquals(7, d.roll()); }
        @Test void manual6plus6adalah12() { DiceService d = new DiceService(); d.setManualRoll(6,6); assertEquals(12, d.roll()); }
        @Test void manual1plus1adalah2()  { DiceService d = new DiceService(); d.setManualRoll(1,1); assertEquals(2, d.roll()); }
        @Test void isManualModeTrue()     { DiceService d = new DiceService(); d.setManualRoll(3,4); assertTrue(d.isManualMode()); }
        @Test void resetSetelahRoll()     { DiceService d = new DiceService(); d.setManualRoll(5,5); d.roll(); assertFalse(d.isManualMode()); }
        @Test void rollKeduaRNG() {
            DiceService d = new DiceService(); d.setManualRoll(5,5); d.roll();
            boolean varied = false; for (int i = 0; i < 50; i++) if (d.roll() != 10) { varied = true; break; }
            assertTrue(varied);
        }
        @Test void clearManualRoll() { DiceService d = new DiceService(); d.setManualRoll(6,6); d.clearManualRoll(); assertFalse(d.isManualMode()); }
        @Test void getLastDieTepatSetelahManual() { DiceService d = new DiceService(); d.setManualRoll(2,5); d.roll(); assertEquals(2, d.getLastDie1()); assertEquals(5, d.getLastDie2()); }
    }

    @Nested @DisplayName("Validasi Input Manual")
    class ValidasiInput {
        @Test void die1Nol()      { assertThrows(IllegalArgumentException.class, () -> new DiceService().setManualRoll(0,1)); }
        @Test void die1Tujuh()    { assertThrows(IllegalArgumentException.class, () -> new DiceService().setManualRoll(7,1)); }
        @Test void die2Nol()      { assertThrows(IllegalArgumentException.class, () -> new DiceService().setManualRoll(1,0)); }
        @Test void die2Tujuh()    { assertThrows(IllegalArgumentException.class, () -> new DiceService().setManualRoll(1,7)); }
        @Test void negatif()      { assertThrows(IllegalArgumentException.class, () -> new DiceService().setManualRoll(-1,3)); }
        @Test void semuaValid()   { DiceService d = new DiceService(); for (int d1=1;d1<=6;d1++) for (int d2=1;d2<=6;d2++) { d.setManualRoll(d1,d2); d.roll(); } }
    }

    @Nested @DisplayName("Getter Hasil Terakhir")
    class GetterHasil {
        @Test void die1Awal0()    { assertEquals(0, new DiceService().getLastDie1()); }
        @Test void die2Awal0()    { assertEquals(0, new DiceService().getLastDie2()); }
        @Test void totalAwal0()   { assertEquals(0, new DiceService().getLastTotal()); }
        @Test void konsistenSetelahRoll() { DiceService d = new DiceService(); d.roll(); assertEquals(d.getLastDie1() + d.getLastDie2(), d.getLastTotal()); }
    }

    @Nested @DisplayName("Multiple Instance")
    class MultipleInstance {
        @Test void independen() {
            DiceService d1 = new DiceService(), d2 = new DiceService();
            d1.setManualRoll(1,1); d2.setManualRoll(6,6);
            assertEquals(2, d1.roll()); assertEquals(12, d2.roll());
        }
    }
}