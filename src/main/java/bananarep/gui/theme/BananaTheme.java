package bananarep.gui.theme;

import javafx.scene.paint.Color;

/**
 * Centralized color palette for Banana Republic.
 * All screens/components reference these constants — never hardcode hex
 * elsewhere.
 */
public final class BananaTheme {

    private BananaTheme() {
    }

    // --- Button colors ---
    public static final Color CREAM = Color.web("#FDF6E3");
    public static final Color GOLD = Color.web("#FFD966");
    public static final Color GOLD_DARK = Color.web("#A07810");
    public static final Color GOLD_SHADOW = Color.web("#8B6914");
    public static final Color BROWN_TEXT = Color.web("#7A5C00");
    public static final Color BROWN_DARK = Color.web("#5A3C00");

    // --- Background gradient stops ---
    public static final Color SKY_TOP = Color.web("#87CEEB");
    public static final Color SKY_BOT = Color.web("#B0E0FF");
    public static final Color ISLAND_MID = Color.web("#7EC8A0");
    public static final Color ISLAND_BOT = Color.web("#5A9E6A");

    // --- Player colors ---
    public static final Color PLAYER_RED = Color.web("#E25C3A");
    public static final Color PLAYER_BLUE = Color.web("#4A8FD4");
    public static final Color PLAYER_GREEN = Color.web("#4AAA4A");
    public static final Color PLAYER_YELLOW = Color.web("#D4A020");

    // --- Ending screen ---
    public static final Color ENDING_BG = Color.web("#0d0820");
    public static final Color ENDING_PANEL = Color.web("#FFFFFF", 0.08);
    public static final Color ENDING_BORDER = Color.web("#FFD966", 0.3);

    // --- CSS hex strings (for use in -fx-background-color etc.) ---
    public static final String CREAM_HEX = "#FDF6E3";
    public static final String GOLD_HEX = "#FFD966";
    public static final String GOLD_DARK_HEX = "#A07810";
    public static final String BROWN_HEX = "#7A5C00";
    public static final String HEADER_BG_HEX = "#FFF0A0";

    // --- Font sizes (in px, for programmatic use) ---
    public static final double FONT_TITLE = 28;
    public static final double FONT_BUTTON = 11;
    public static final double FONT_SUBTITLE = 12;
    public static final double FONT_BODY = 14;
}
