package bananarep.gui.components;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import javafx.scene.control.Button;

public class BananaButton extends Button {

    private int fontSize = 11;
    private int borderRadius = 0;
    private double borderWidth = 2.0;
    private String normalColor = "#FDFAF0";
    private String hoverColor = BananaTheme.GOLD_HEX;
    private String textColor = BananaTheme.BROWN_HEX;
    private String borderColor = BananaTheme.GOLD_DARK_HEX;

    public BananaButton(String text) {
        this(text, -1, -1, 0, 2.0);
    }

    public BananaButton(String text, double width, double height) {
        this(text, width, height, 0, 2.0);
    }

    public BananaButton(String text, double width, double height, int borderRadius) {
        this(text, width, height, borderRadius, 2.0);
    }

    public BananaButton(String text, double width, double height, int borderRadius, double borderWidth) {
        super(text);
        this.borderRadius = borderRadius;
        this.borderWidth = borderWidth;
        if (width > 0) setPrefWidth(width);
        if (height > 0) setPrefHeight(height);
        
        setFont(FontLoader.pixelBold(fontSize));
        setCursor(javafx.scene.Cursor.HAND);
        applyStyle(false);
        setOnMouseEntered(e -> {
            if (!isDisabled())
                applyStyle(true);
        });
        setOnMouseExited(e -> applyStyle(false));
    }

    public void setFontSize(int size) {
        this.fontSize = size;
        setFont(FontLoader.pixelBold(fontSize));
        applyStyle(false);
    }

    public void setBorderRadius(int radius) {
        this.borderRadius = radius;
        applyStyle(false);
    }

    public void setBorderWidth(double width) {
        this.borderWidth = width;
        applyStyle(false);
    }

    public void setColors(String normal, String hover, String text) {
        this.normalColor = normal;
        this.hoverColor = hover;
        this.textColor = text;
        applyStyle(false);
    }

    public void setBorderColor(String color) {
        this.borderColor = color;
        applyStyle(false);
    }

    public void applyStyle(boolean hovered) {
        String bg = hovered ? hoverColor : normalColor;
        setStyle(
                "-fx-background-color: " + bg + ";" +
                        "-fx-background-radius: " + borderRadius + "px;" +
                        "-fx-border-color: " + borderColor + ";" +
                        "-fx-border-radius: " + borderRadius + "px;" +
                        "-fx-border-width: " + borderWidth + ";" +
                        "-fx-text-fill: " + textColor + ";" +
                        "-fx-font-family: 'Pixelify Sans';" +
                        "-fx-font-weight: bold;" +
                        "-fx-font-size: " + fontSize + "px;" +
                        "-fx-padding: 10 20 10 20;" +
                        "-fx-cursor: hand;");
    }
}