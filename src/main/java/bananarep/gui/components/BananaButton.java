package bananarep.gui.components;

import bananarep.gui.assets.FontLoader;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.util.Duration;

/**
 * Reusable styled button following the Banana Republic design system.
 *
 * Default look: cream (#FDF6E3) background, gold (#FFD966) border,
 * brown pixel-font text, 3D box-shadow bottom edge.
 * Hover: background transitions to gold (#FFD966).
 *
 * All menu and dialog buttons should use this class — never style raw Buttons.
 * CSS class: "banana-btn" (defined in main-menu.css / dialogs.css)
 */
public class BananaButton extends Button {

    public enum Variant { PRIMARY, SECONDARY, DANGER }

    public BananaButton(String text) {
        this(text, Variant.PRIMARY);
    }

    public BananaButton(String text, Variant variant) {
        super(text.toUpperCase());
        setFont(FontLoader.pixel(11));
        setCursor(Cursor.HAND);
        getStyleClass().add("banana-btn");
        getStyleClass().add("banana-btn-" + variant.name().toLowerCase());
        setPrefWidth(280);
        setPrefHeight(46);
        wireAnimations();
    }

    private void wireAnimations() {
        // Press-down: shift +2px Y on press, reset on release
        TranslateTransition pressDown = new TranslateTransition(Duration.millis(60), this);
        TranslateTransition pressUp   = new TranslateTransition(Duration.millis(60), this);

        setOnMousePressed(e -> {
            pressDown.stop();
            pressDown.setToY(3);
            pressDown.play();
        });
        setOnMouseReleased(e -> {
            pressUp.stop();
            pressUp.setToY(0);
            pressUp.play();
        });

        // Hover: slight scale-up
        ScaleTransition hoverIn  = new ScaleTransition(Duration.millis(100), this);
        ScaleTransition hoverOut = new ScaleTransition(Duration.millis(100), this);
        hoverIn.setToX(1.04); hoverIn.setToY(1.04);
        hoverOut.setToX(1.0); hoverOut.setToY(1.0);

        setOnMouseEntered(e -> { hoverOut.stop(); hoverIn.play(); });
        setOnMouseExited(e  -> { hoverIn.stop();  hoverOut.play(); });
    }
}
