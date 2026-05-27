package bananarep.gui.base;

import bananarep.gui.assets.StyleSheetPaths;
import javafx.scene.Parent;
import javafx.scene.layout.Region;

import java.util.Objects;

public abstract class BaseScreen {
    protected final Parent root;

    public BaseScreen(Parent root) {
        this.root = root;
        if (root instanceof Region) {
            try {
                String css = Objects.requireNonNull(getClass().getResource(StyleSheetPaths.MAIN_MENU)).toExternalForm();
                ((Region) root).getStylesheets().add(css);
            } catch (Exception e) {
                System.err.println("Warning: Could not load stylesheet: " + StyleSheetPaths.MAIN_MENU);
            }
        }
        buildUI();
    }

    public Parent getRoot() {
        return root;
    }

    protected abstract void buildUI();
}
