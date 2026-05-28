package bananarep.gui.assets;

import javafx.scene.text.Font;

/**
 * Loads custom fonts once at application startup.
 * Call FontLoader.init() from BananaRepublicApp.init() before any scene is shown.
 *
 * Font files must be at:
 *   src/main/resources/assets/fonts/Pixelify_Sans/static/PixelifySans-Regular.ttf
 *   src/main/resources/assets/fonts/Inter/static/Inter_18pt-Regular.ttf
 *   src/main/resources/assets/fonts/Inter/static/Inter_18pt-Bold.ttf
 */
public final class FontLoader {

    public static final String PIXEL   = "Pixelify Sans";
    public static final String INTER   = "Inter";

    private static boolean initialized = false;

    private FontLoader() {}

    /** Call once from Application.init() */
    public static void init() {
        if (initialized) return;
        load("/assets/fonts/Pixelify_Sans/static/PixelifySans-Regular.ttf", 14);
        load("/assets/fonts/Pixelify_Sans/static/PixelifySans-Bold.ttf", 14);
        load("/assets/fonts/Inter/static/Inter_18pt-Regular.ttf", 14);
        load("/assets/fonts/Inter/static/Inter_18pt-Bold.ttf", 14);
        initialized = true;
        System.out.println("[FontLoader] Custom fonts loaded.");
    }

    private static void load(String path, double size) {
        var stream = FontLoader.class.getResourceAsStream(path);
        if (stream == null) {
            System.err.println("[FontLoader] WARNING: Font not found at " + path);
            return;
        }
        Font.loadFont(stream, size);
    }

    /** Convenience: build a pixel font at given size */
    public static Font pixel(double size) {
        return Font.font(PIXEL, javafx.scene.text.FontWeight.NORMAL, size);
    }

    public static Font pixelBold(double size) {
        return Font.font(PIXEL, javafx.scene.text.FontWeight.BOLD, size);
    }
    public static Font inter(double size) {
        return Font.font(INTER, javafx.scene.text.FontWeight.NORMAL, size);
    }

    public static Font interBold(double size) {
        return Font.font(INTER, javafx.scene.text.FontWeight.BOLD, size);
    }
}