package bananarep.gui.animation;

import java.util.HashMap;
import java.util.Map;

/**
 * Singleton cache untuk SpriteSheet.
 * Pastikan setiap file hanya diload sekali ke memori.
 */
public class SpriteSheetCache {

    private static SpriteSheetCache instance;
    private final Map<String, SpriteSheet> cache = new HashMap<>();

    private SpriteSheetCache() {}

    public static SpriteSheetCache getInstance() {
        if (instance == null) instance = new SpriteSheetCache();
        return instance;
    }

    /** Get or load with default square frame size (image height) */
    public SpriteSheet get(String resourcePath) {
        return cache.computeIfAbsent(resourcePath, SpriteSheet::new);
    }

    /** Get or load with specific frame dimensions */
    public SpriteSheet get(String resourcePath, int frameW, int frameH) {
        return cache.computeIfAbsent(resourcePath, path -> new SpriteSheet(path, frameW, frameH));
    }

    public void clear() { cache.clear(); }
}