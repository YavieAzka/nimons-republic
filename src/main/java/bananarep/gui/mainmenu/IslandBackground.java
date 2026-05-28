package bananarep.gui.mainmenu;

import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;

/**
 * Island visual anchored to the bottom-center of the main menu.
 * Responsive — mengikuti ukuran parent secara dinamis via binding.
 */
public class IslandBackground extends Pane {

    public IslandBackground(int sceneW, int sceneH) {
        // Ukuran awal dari parameter, tapi langsung di-override oleh binding
        setPrefSize(sceneW, sceneH);
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        setPickOnBounds(false);

        // Sky gradient background — stretch mengikuti Pane
        Rectangle sky = new Rectangle();
        sky.widthProperty().bind(widthProperty());
        sky.heightProperty().bind(heightProperty());
        sky.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#87CEEB")),
            new Stop(1, Color.web("#B0E0FF"))));
        getChildren().add(sky);

        try {
            var stream = getClass().getResourceAsStream("/assets/background/MainMenuScreen.png");
            if (stream != null) {
                ImageView iv = new ImageView(new Image(stream));
                // Binding ke ukuran Pane agar selalu mengisi layar
                iv.fitWidthProperty().bind(widthProperty());
                iv.fitHeightProperty().bind(heightProperty());
                iv.setPreserveRatio(false);
                getChildren().add(iv);
                return;
            }
        } catch (Exception ignored) {}

        // Fallback: gambar pulau programatik, posisi relatif terhadap ukuran Pane
        Ellipse island = new Ellipse();
        island.centerXProperty().bind(widthProperty().divide(2));
        island.centerYProperty().bind(heightProperty().multiply(0.82));
        island.radiusXProperty().bind(widthProperty().multiply(0.25));
        island.radiusYProperty().bind(heightProperty().multiply(0.11));
        island.setFill(Color.web("#7AB85A"));
        island.setEffect(new DropShadow(24, Color.rgb(0, 180, 80, 0.3)));

        Ellipse hilite = new Ellipse();
        hilite.centerXProperty().bind(widthProperty().divide(2));
        hilite.centerYProperty().bind(heightProperty().multiply(0.80));
        hilite.radiusXProperty().bind(widthProperty().multiply(0.23));
        hilite.radiusYProperty().bind(heightProperty().multiply(0.09));
        hilite.setFill(Color.web("#ADE88A"));

        getChildren().addAll(island, hilite);
    }
}