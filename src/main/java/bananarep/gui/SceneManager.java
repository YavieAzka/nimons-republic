package bananarep.gui;

import bananarep.gui.base.BaseScreen;
import bananarep.gui.base.AnimatedScreen;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public class SceneManager {
    private static SceneManager instance;
    private Stage stage;
    private Function<Screen, BaseScreen> screenFactory;
    private final Map<Screen, BaseScreen> screens = new HashMap<>();

    public enum Screen {
        MAIN_MENU,
        LOBBY,
        GAME,
        ENDING
    }

    private SceneManager() {}

    public static SceneManager getInstance() {
        if (instance == null) {
            instance = new SceneManager();
        }
        return instance;
    }

    public void init(Stage stage, Function<Screen, BaseScreen> screenFactory) {
        this.stage = stage;
        this.screenFactory = screenFactory;
    }

    public void navigate(Screen screenType) {
        if (stage == null) {
            throw new IllegalStateException("SceneManager not initialized. Call init() first.");
        }

        BaseScreen screen = screens.get(screenType);
        if (screen == null) {
            if (screenFactory == null) {
                throw new IllegalStateException("Screen factory not set.");
            }
            screen = screenFactory.apply(screenType);
            if (screen != null) {
                screens.put(screenType, screen);
            }
        }

        if (screen == null) {
            System.err.println("Failed to navigate to: " + screenType);
            return;
        }

        // Stop current animated screen if any
        if (stage.getScene() != null && stage.getScene().getUserData() instanceof AnimatedScreen) {
            ((AnimatedScreen) stage.getScene().getUserData()).stop();
        }

        Scene scene = new Scene(screen.getRoot());
        scene.setUserData(screen);
        stage.setScene(scene);

        if (screen instanceof AnimatedScreen) {
            ((AnimatedScreen) screen).start();
        }
    }
}
