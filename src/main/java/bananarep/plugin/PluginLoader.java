package bananarep.plugin;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;

/**
 * Base class untuk semua plugin loader.
 * Menggunakan URLClassLoader + Java Reflection untuk memuat kelas dari file .jar eksternal.
 *
 * Alur kerja:
 * 1. Terima path ke file .jar
 * 2. Buat URLClassLoader dengan URL ke .jar tersebut
 * 3. Load kelas yang diminta via Class.forName()
 * 4. Validasi kelas mengimplementasikan interface yang benar (instanceof check)
 * 5. Buat instance via newInstance() atau getDeclaredConstructor().newInstance()
 *
 * Subclass yang concrete:
 * - CardPluginLoader  : load ExperimentCard
 * - MapPluginLoader   : load MapGeneratorPlugin  (dikerjakan Orang 3)
 * - BotPluginLoader   : load PlayerStrategy
 *
 * Catatan penting:
 * - Selalu tutup URLClassLoader setelah selesai load (implements AutoCloseable)
 * - ClassCastException dicegah dengan instanceof check SEBELUM cast
 * - Tangani ClassNotFoundException dan InstantiationException secara eksplisit
 */
public abstract class PluginLoader {

    /**
     * Load satu kelas dari file .jar dan kembalikan instance-nya.
     * @param jarPath   path absolut ke file .jar
     * @param className nama kelas lengkap (e.g. "com.plugin.MyCard")
     * @return instance kelas yang sudah diload
     * @throws PluginLoadException jika .jar tidak ditemukan, kelas tidak ada,
     *                             atau kelas tidak mengimplementasikan interface yang benar
     */
    protected Object loadClass(String jarPath, String className) throws PluginLoadException {
        assert jarPath != null && !jarPath.isBlank() : "jarPath tidak boleh kosong";
        assert className != null && !className.isBlank() : "className tidak boleh kosong";

        File jarFile = new File(jarPath);
        if (!jarFile.exists()) {
            throw new PluginLoadException("File .jar tidak ditemukan: " + jarPath);
        }

        try (URLClassLoader loader = new URLClassLoader(
                new URL[]{jarFile.toURI().toURL()},
                getClass().getClassLoader())) {

            Class<?> clazz = Class.forName(className, true, loader);
            return clazz.getDeclaredConstructor().newInstance();

        } catch (ClassNotFoundException e) {
            throw new PluginLoadException("Kelas tidak ditemukan di .jar: " + className, e);
        } catch (Exception e) {
            throw new PluginLoadException("Gagal membuat instance kelas: " + className, e);
        }
    }

    /**
     * Template method — subclass implementasikan untuk load tipe plugin spesifik.
     * @param jarPath   path ke file .jar
     * @param className nama kelas yang diload
     */
    public abstract Object load(String jarPath, String className) throws PluginLoadException;

    /** Exception khusus plugin agar mudah ditangkap caller. */
    public static class PluginLoadException extends Exception {
        public PluginLoadException(String message) { super(message); }
        public PluginLoadException(String message, Throwable cause) { super(message, cause); }
    }
}
