package bananarep.plugin;

import bananarep.interfaces.PlayerStrategy;

/**
 * Load PlayerStrategy dari file .jar untuk dipakai BotPlayer.
 *
 * Dipanggil dari:
 * - LobbyController saat setup sebelum game dimulai
 * - TIDAK bisa dipanggil saat game sedang berjalan (berbeda dengan CardPluginLoader)
 *
 * Dependency:
 * - PluginLoader (base class — Prioritas 5)
 * - PlayerStrategy interface (Prioritas 1 — sudah selesai)
 * - BotPlayer dari Orang 3
 */
public class BotPluginLoader extends PluginLoader {

    /**
     * Load PlayerStrategy dari .jar dan validasi.
     * @param jarPath   path ke file .jar
     * @param className nama kelas yang mengimplementasikan PlayerStrategy
     * @return PlayerStrategy yang berhasil diload — diserahkan ke BotPlayer
     * @throws PluginLoadException jika kelas tidak mengimplementasikan PlayerStrategy
     */
    @SuppressWarnings("unchecked")
    @Override
    public PlayerStrategy load(String jarPath, String className) throws PluginLoadException {
        Object instance = loadClass(jarPath, className);

        if (!(instance instanceof PlayerStrategy)) {
            throw new PluginLoadException(
                "Kelas " + className + " tidak mengimplementasikan PlayerStrategy"
            );
        }

        return (PlayerStrategy) instance;
    }
}
