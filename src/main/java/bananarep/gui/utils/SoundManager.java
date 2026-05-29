package bananarep.gui.utils;

import javafx.scene.media.AudioClip;
import java.util.HashMap;
import java.util.Map;

/**
 * SoundManager handles all audio operations for the application.
 * Follows the Single Responsibility Principle by centralizing audio loading, 
 * caching, and error handling.
 */
public final class SoundManager {
    private static SoundManager instance;
    
    // Cache for SFX clips to prevent repeated loading
    private final Map<String, AudioClip> sfxCache = new HashMap<>();
    
    private AudioClip currentBgm;
    private String currentBgmPath;

    private SoundManager() {}

    public static synchronized SoundManager getInstance() {
        if (instance == null) {
            instance = new SoundManager();
        }
        return instance;
    }

    /**
     * Plays a sound as looping background music.
     * @param path The resource path to the audio file.
     */
    public void playBgm(String path) {
        if (path == null || path.equals(currentBgmPath)) return;

        stopBgm();

        try {
            AudioClip clip = loadClip(path);
            if (clip != null) {
                clip.setCycleCount(AudioClip.INDEFINITE);
                clip.play();
                currentBgm = clip;
                currentBgmPath = path;
                System.out.println("[SoundManager] BGM Started: " + path);
            }
        } catch (Throwable t) {
            logError("BGM Playback", path, t);
        }
    }

    /**
     * Stops the currently playing background music.
     */
    public void stopBgm() {
        if (currentBgm != null) {
            try {
                currentBgm.stop();
            } catch (Throwable ignored) {}
            currentBgm = null;
            currentBgmPath = null;
        }
    }

    /**
     * Plays a one-shot sound effect.
     * @param path The resource path to the audio file.
     */
    public void playSfx(String path) {
        if (path == null) return;
        
        try {
            AudioClip clip = sfxCache.get(path);
            if (clip == null) {
                clip = loadClip(path);
                if (clip != null) {
                    sfxCache.put(path, clip);
                }
            }
            
            if (clip != null) {
                clip.play();
            }
        } catch (Throwable t) {
            logError("SFX Playback", path, t);
        }
    }

    /**
     * Private helper to safely load an AudioClip.
     */
    private AudioClip loadClip(String path) {
        try {
            var resource = getClass().getResource(path);
            if (resource == null) {
                System.err.println("[SoundManager] Resource not found: " + path);
                return null;
            }
            return new AudioClip(resource.toExternalForm());
        } catch (Throwable t) {
            logError("Loading", path, t);
            return null;
        }
    }

    private void logError(String action, String path, Throwable t) {
        System.err.println("[SoundManager] " + action + " failed for [" + path + "]: " + t.getMessage());
    }
}
