package bananarep.gui.components;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import javafx.scene.control.Button;

public class BananaButton extends Button {

    public BananaButton(String text) {
        super(text);
        setFont(FontLoader.pixel(11));
        setCursor(javafx.scene.Cursor.HAND);
        applyStyle(false);
        setOnMouseEntered(e -> {
            if (!isDisabled())
                applyStyle(true);
        });
        setOnMouseExited(e -> applyStyle(false));
    }

    public void applyStyle(boolean hovered) {
        String bg = hovered ? BananaTheme.GOLD_HEX : "#FDFAF0";
        setStyle(
                "-fx-background-color: " + bg + ";" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 2;" +
                        "-fx-text-fill: " + BananaTheme.BROWN_HEX + ";" +
                        "-fx-font-family: 'Pixelify Sans';" +
                        "-fx-font-size: 11px;" +
                        "-fx-padding: 10 20 10 20;" +
                        "-fx-cursor: hand;");
    }
}