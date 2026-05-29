package bananarep.plugin;

import bananarep.interfaces.MapGeneratorPlugin;

public class MapPluginLoader extends PluginLoader {

    /**
     * Load MapGeneratorPlugin dari .jar dan validasi.
     *
     * FIX 1: Return type diperkuat dari Object → MapGeneratorPlugin
     *         agar konsisten dengan BotPluginLoader yang return PlayerStrategy,
     *         dan caller tidak perlu cast manual (rawan ClassCastException).
     *
     * FIX 2: Hapus method loadMapGenerator() yang duplikat dengan load() —
     *         melanggar DRY, ambigu bagi caller mana yang harus dipakai.
     *
     * FIX 3: Tambah null/blank check untuk jarPath dan className
     *         agar fail-fast dengan pesan jelas, bukan error di dalam loadClass().
     *
     * @param jarPath   path ke file .jar
     * @param className nama kelas yang mengimplementasikan MapGeneratorPlugin
     * @return MapGeneratorPlugin yang berhasil diload
     * @throws PluginLoadException jika parameter invalid atau kelas tidak implement MapGeneratorPlugin
     */
    @SuppressWarnings("unchecked")
    @Override
    public MapGeneratorPlugin load(String jarPath, String className) throws PluginLoadException {
        // FIX 3: Validasi input sebelum diserahkan ke loadClass()
        if (jarPath == null || jarPath.isBlank()) {
            throw new PluginLoadException("jarPath tidak boleh null atau kosong.");
        }
        if (className == null || className.isBlank()) {
            throw new PluginLoadException("className tidak boleh null atau kosong.");
        }

        Object instance = loadClass(jarPath, className);

        if (!(instance instanceof MapGeneratorPlugin)) {
            throw new PluginLoadException(
                "Kelas " + className + " tidak mengimplementasikan MapGeneratorPlugin.");
        }

        // FIX 1: Langsung return tipe konkret, tidak perlu method terpisah
        return (MapGeneratorPlugin) instance;
    }
}
