package bananarep;

import bananarep.gui.SceneManager;
import bananarep.gui.assets.FontLoader;
import bananarep.gui.ending.EndingScreen;
import bananarep.gui.game.GameScreen;
import bananarep.gui.lobby.LobbyScreen;
import bananarep.gui.mainmenu.MainMenuScreen;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.image.Image;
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
            Image appIcon = new Image(getClass().getResourceAsStream("/assets/icons/others/BananaTitle.png"));
            primaryStage.getIcons().add(appIcon);
            primaryStage.setTitle("Banana Republic");
            primaryStage.setResizable(true);
            primaryStage.initStyle(javafx.stage.StageStyle.UNDECORATED);
            primaryStage.setMaximized(true);
            primaryStage.show();

            SceneManager.getInstance().init(primaryStage, screen -> {
                try {
                    return switch (screen) {
                        case MAIN_MENU -> new MainMenuScreen();
                        case LOBBY     -> new LobbyScreen();
                        case GAME      -> new GameScreen();
                        // ENDING is never built by the factory —
                        // always registered via SceneManager.setScreen()
                        // from GameScreen when the game ends.
                        // Fallback to fake data for direct testing only.
                        case ENDING    -> new EndingScreen();
                        default -> null;
                    };
                } catch (Exception e) {
                    e.printStackTrace();
                    return null;
                }
            });

            // ── Change this to MAIN_MENU for normal flow ──────────────────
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