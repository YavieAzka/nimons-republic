package bananarep.model.card;

import bananarep.interfaces.ExperimentCard;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Mengelola draw pile dan discard pile kartu temuan.
 * Orang 4 yang pegang ini — gantiin CardContext.drawPile yang masih String.
 */
public class Deck {

    private final Deque<ExperimentCard> drawPile;
    private final Deque<ExperimentCard> discardPile;

    public Deck() {
        this.drawPile = new ArrayDeque<>();
        this.discardPile = new ArrayDeque<>();
    }

    /** Inisiasi deck standar (14 Knight, 2 RoadBuilding, 2 Monopoly, 5 VP). */
    public void initStandard() {
        List<ExperimentCard> cards = new ArrayList<>();
        for (int i = 0; i < 14; i++) cards.add(new KnightCard());
        for (int i = 0; i < 2; i++) cards.add(new RoadBuildingCard());
        for (int i = 0; i < 2; i++) cards.add(new MonopolyCard());
        for (int i = 0; i < 5; i++) cards.add(new VictoryPointCard());
        Collections.shuffle(cards);
        drawPile.addAll(cards);
    }

    /** Tarik satu kartu dari draw pile. Null jika deck kosong. */
    public ExperimentCard draw() {
        return drawPile.isEmpty() ? null : drawPile.poll();
    }

    /** Buang kartu ke discard pile. */
    public void discard(ExperimentCard card) {
        assert card != null : "Kartu yang dibuang tidak boleh null";
        discardPile.push(card);
    }

    /**
     * Tambahkan kartu dari plugin .jar ke draw pile.
     * Dipanggil oleh CardPluginLoader setelah validasi instanceof.
     */
    public void addPluginCard(ExperimentCard card) {
        assert card != null : "Plugin card tidak boleh null";
        // Sisipkan di posisi acak agar tidak selalu jadi kartu teratas
        List<ExperimentCard> temp = new ArrayList<>(drawPile);
        int insertAt = temp.isEmpty() ? 0 : (int) (Math.random() * temp.size());
        temp.add(insertAt, card);
        drawPile.clear();
        drawPile.addAll(temp);
    }

    public boolean isEmpty() { return drawPile.isEmpty(); }
    public int size() { return drawPile.size(); }
    public int discardSize() { return discardPile.size(); }
}
