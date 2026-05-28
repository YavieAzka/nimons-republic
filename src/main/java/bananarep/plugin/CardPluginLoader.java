package bananarep.plugin;

import bananarep.interfaces.ExperimentCard;
import bananarep.model.card.Deck;

/**
 * Load ExperimentCard dari file .jar dan tambahkan ke Deck.
 *
 * Dipanggil dari:
 * - PluginDialogController saat pemain load plugin kartu lewat UI
 * - GameFacade.loadCardPlugin()
 *
 * Bisa dipanggil SAAT GAME BERJALAN (tidak hanya di lobby).
 * Kartu yang diload disisipkan di posisi acak dalam draw pile (via Deck.addPluginCard()).
 *
 * Dependency:
 * - PluginLoader (base class — Prioritas 5)
 * - Deck (Prioritas 2 — sudah selesai)
 * - ExperimentCard interface (Prioritas 1 — sudah selesai)
 */
public class CardPluginLoader extends PluginLoader {

    private final Deck deck;

    public CardPluginLoader(Deck deck) {
        this.deck = deck;
    }

    /**
     * Load ExperimentCard dari .jar, validasi, lalu sisipkan ke Deck.
     * @param jarPath   path ke file .jar
     * @param className nama kelas yang mengimplementasikan ExperimentCard
     * @return ExperimentCard yang berhasil diload
     * @throws PluginLoadException jika kelas tidak mengimplementasikan ExperimentCard
     */
    @SuppressWarnings("unchecked")
    @Override
    public ExperimentCard load(String jarPath, String className) throws PluginLoadException {
        Object instance = loadClass(jarPath, className);

        // Validasi instanceof SEBELUM cast — mencegah ClassCastException
        if (!(instance instanceof ExperimentCard)) {
            throw new PluginLoadException(
                "Kelas " + className + " tidak mengimplementasikan ExperimentCard"
            );
        }

        ExperimentCard card = (ExperimentCard) instance;
        deck.addPluginCard(card);
        return card;
    }
}
