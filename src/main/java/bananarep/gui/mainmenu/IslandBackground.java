package bananarep.gui.mainmenu;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

import java.util.Objects;

/**
 * Island visual anchored to the bottom-center of the main menu.
 *
 * Tries to load MainMenuScreen.png from resources/assets/background; falls back to a
 * programmatic placeholder so development can proceed without the asset.
 */
public class IslandBackground extends Pane {

    public IslandBackground(int sceneW, int sceneH) {
        setPrefSize(sceneW, sceneH);
        setPickOnBounds(false); // clicks pass through

        // Sky gradient as underlay/fallback
        javafx.scene.shape.Rectangle sky = new javafx.scene.shape.Rectangle(sceneW, sceneH);
        sky.setFill(new javafx.scene.paint.LinearGradient(0, 0, 0, 1, true, javafx.scene.paint.CycleMethod.NO_CYCLE,
            new javafx.scene.paint.Stop(0, javafx.scene.paint.Color.web("#87CEEB")),
            new javafx.scene.paint.Stop(1, javafx.scene.paint.Color.web("#B0E0FF"))));
        getChildren().add(sky);

        try {
            var stream = getClass().getResourceAsStream("/assets/background/MainMenuScreen.png");
            if (stream != null) {
                ImageView iv = new ImageView(new Image(stream));
                iv.setFitWidth(sceneW);
                iv.setFitHeight(sceneH);
                iv.setPreserveRatio(false);
                getChildren().add(iv);
                return; // Use image if available
            }
        } catch (Exception ignored) {}
        
        // draw a simple green ellipse to represent the island (fallback if image missing)
        javafx.scene.shape.Ellipse island = new javafx.scene.shape.Ellipse(
            sceneW / 2.0, sceneH * 0.82, 320, 80);
        island.setFill(javafx.scene.paint.Color.web("#7AB85A"));
        island.setEffect(new javafx.scene.effect.DropShadow(24,
            javafx.scene.paint.Color.rgb(0, 180, 80, 0.3)));

        // A second lighter ellipse on top
        javafx.scene.shape.Ellipse hilite = new javafx.scene.shape.Ellipse(
            sceneW / 2.0, sceneH * 0.80, 290, 65);
        hilite.setFill(javafx.scene.paint.Color.web("#ADE88A"));

        getChildren().addAll(island, hilite);
    }
}
