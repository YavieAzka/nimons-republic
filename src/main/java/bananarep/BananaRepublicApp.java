package bananarep;

import bananarep.gui.SceneManager;
import bananarep.gui.assets.FontLoader;
import bananarep.gui.ending.EndingScreen;
import bananarep.gui.game.GameScreen;
import bananarep.gui.mainmenu.MainMenuScreen;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;

public class BananaRepublicApp extends Application {

    @Override
    public void init() {
        try {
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
            primaryStage.setResizable(true);
            primaryStage.initStyle(javafx.stage.StageStyle.UNDECORATED);

            // Show dan maximize DULU sebelum navigate
            // agar stage.getWidth()/getHeight() di SceneManager sudah bernilai benar
            primaryStage.show();
            primaryStage.setMaximized(true);

            SceneManager.getInstance().init(primaryStage, screen -> switch (screen) {
                case MAIN_MENU -> new MainMenuScreen();
                case ENDING    -> new EndingScreen();
                case GAME      -> new GameScreen();
                // TODO (Orang 3): case LOBBY -> new LobbyScreen();
                default -> null;
            });

            SceneManager.getInstance().navigate(SceneManager.Screen.MAIN_MENU);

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