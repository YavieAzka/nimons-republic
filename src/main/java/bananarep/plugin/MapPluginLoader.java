package bananarep.plugin;

import bananarep.interfaces.MapGeneratorPlugin;

public class MapPluginLoader extends PluginLoader {

    @Override
    public Object load(String jarPath, String className) throws PluginLoadException {
        Object instance = loadClass(jarPath, className);
        if (!(instance instanceof MapGeneratorPlugin)) {
            throw new PluginLoadException(
                    "Kelas " + className + " tidak mengimplementasikan MapGeneratorPlugin.");
        }
        return instance;
    }

    /** Convenience method — langsung return tipe yang benar. */
    public MapGeneratorPlugin loadMapGenerator(String jarPath, String className)
            throws PluginLoadException {
        return (MapGeneratorPlugin) load(jarPath, className);
    }
}