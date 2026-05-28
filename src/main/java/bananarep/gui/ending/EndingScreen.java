package bananarep.gui.ending;

import bananarep.gui.base.AnimatedScreen;
import bananarep.gui.components.BananaButton;
import bananarep.gui.SceneManager;
import javafx.geometry.Pos;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.Label;
import javafx.scene.paint.Color;

public class EndingScreen extends AnimatedScreen {
    private FireworkCanvas canvas;

    public EndingScreen() {
        super(new StackPane());
    }

    @Override
    protected void buildUI() {
        StackPane stack = (StackPane) root;
        stack.setStyle("-fx-background-color: #0d0820;");

        // Background Image
        try {
            var stream = getClass().getResourceAsStream("/assets/background/EndScreen.jpg");
            if (stream != null) {
                ImageView bg = new ImageView(new Image(stream));
                bg.setPreserveRatio(false);
                bg.fitWidthProperty().bind(stack.widthProperty());
                bg.fitHeightProperty().bind(stack.heightProperty());
                stack.getChildren().add(bg);
            }
        } catch (Exception e) {
            System.err.println("[EndingScreen] Failed to load background: " + e.getMessage());
        }

        canvas = new FireworkCanvas(1280, 720);
        // Bind canvas size to stack size
        canvas.widthProperty().bind(stack.widthProperty());
        canvas.heightProperty().bind(stack.heightProperty());
        
        VBox ui = new VBox(20);
        ui.setAlignment(Pos.CENTER);
        
        Label title = new Label("GAME OVER");
        title.setTextFill(Color.WHITE);
        title.setStyle("-fx-font-size: 48px; -fx-font-weight: bold;");
        
        BananaButton backToMenu = new BananaButton("BACK TO MAIN MENU");
        backToMenu.setOnAction(e -> SceneManager.getInstance().navigate(SceneManager.Screen.MAIN_MENU));
        
        ui.getChildren().addAll(title, backToMenu);
        
        stack.getChildren().addAll(canvas, ui);
    }

    @Override
    protected void tick(long now) {
        if (canvas != null) {
            canvas.tick(now);
        }
    }
}
