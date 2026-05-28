package bananarep;

import bananarep.gui.SceneManager;
import bananarep.gui.assets.FontLoader;
import bananarep.gui.mainmenu.MainMenuScreen;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

/**
 * JavaFX Application entry point.
 */
public class BananaRepublicApp extends Application {

    @Override
    public void init() {
        try {
            // Load fonts before any scene is created
            FontLoader.init();
        } catch (Exception e) {
            System.err.println("[BananaRepublicApp] Error during init:");
            e.printStackTrace();
        }
    }

    @Override
    public void start(Stage primaryStage) {
        try {
            primaryStage.setTitle("Banana Republic");
            primaryStage.setWidth(1280);
            primaryStage.setHeight(720);
            primaryStage.setResizable(true);
            primaryStage.setMaximized(true);

            // Register the factory
            SceneManager.getInstance().init(primaryStage, screen -> switch (screen) {
                case MAIN_MENU -> new MainMenuScreen();
                case ENDING -> new bananarep.gui.ending.EndingScreen();
                // case LOBBY -> new LobbyScreen();
                // case GAME -> new GameScreen();
                default -> null;
            });

            SceneManager.getInstance().navigate(SceneManager.Screen.MAIN_MENU);
            primaryStage.show();
        } catch (Exception e) {
            System.err.println("[BananaRepublicApp] Fatal error during start:");
            e.printStackTrace();
            Platform.exit();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
