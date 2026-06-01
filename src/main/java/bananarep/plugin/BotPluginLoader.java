package bananarep.plugin;

import bananarep.interfaces.PlayerStrategy;

public class BotPluginLoader extends PluginLoader {

    @SuppressWarnings("unchecked")
    @Override
    public PlayerStrategy load(String jarPath, String className) throws PluginLoadException {
        Object instance = loadClass(jarPath, className);

        if (!(instance instanceof PlayerStrategy)) {
            throw new PluginLoadException(
                    "Kelas " + className + " tidak mengimplementasikan PlayerStrategy");
        }

        PlayerStrategy strategy = (PlayerStrategy) instance;
        System.out.println("[BotPluginLoader] Loaded: " + strategy.getStrategyName());
        return strategy;
    }
}
