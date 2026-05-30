package bananarep.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import bananarep.gui.base.AnimatedScreen;
import bananarep.gui.base.BaseScreen;
import bananarep.gui.utils.SoundManager;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class SceneManager {
    private static SceneManager instance;
    private Stage stage;
    private Function<Screen, BaseScreen> screenFactory;
    private final Map<Screen, BaseScreen> screens = new HashMap<>();

    public enum Screen {
        MAIN_MENU, LOBBY, GAME, ENDING
    }

    private SceneManager() {}

    public static SceneManager getInstance() {
        if (instance == null) instance = new SceneManager();
        return instance;
    }

    public void init(Stage stage, Function<Screen, BaseScreen> screenFactory) {
        this.stage = stage;
        this.screenFactory = screenFactory;
    }

    /**
     * Daftarkan screen dari luar (e.g. LobbyController).
     * TODO (Orang 3): panggil ini dari LobbyController setelah membuat GameScreen(players, board)
     */
    public void setScreen(Screen screenType, BaseScreen screen) {
        screens.put(screenType, screen);
    }

    public void navigate(Screen screenType) {
        if (stage == null)
            throw new IllegalStateException("SceneManager not initialized.");

        // Stop animasi screen saat ini
        if (stage.getScene() != null
                && stage.getScene().getUserData() instanceof AnimatedScreen) {
            ((AnimatedScreen) stage.getScene().getUserData()).stop();
        }

        // Ambil atau buat screen
        BaseScreen screen = screens.get(screenType);
        if (screen == null) {
            if (screenFactory == null)
                throw new IllegalStateException("Screen factory not set.");
            screen = screenFactory.apply(screenType);
            if (screen != null) screens.put(screenType, screen);
        }
        if (screen == null) {
            System.err.println("Failed to navigate to: " + screenType);
            return;
        }

        final BaseScreen finalScreen = screen;
        Parent root = finalScreen.getRoot();

        // --- Audio Management ---
        if (screenType == Screen.ENDING) {
            SoundManager.getInstance().stopBgm();
        } else {
            SoundManager.getInstance().playBgm("/assets/sounds/Sand_Between_Toes.mp3");
        }

        // Ambil ukuran stage
        double w, h;
        if (stage.isMaximized()) {
            javafx.geometry.Rectangle2D bounds =
                javafx.stage.Screen.getPrimary().getVisualBounds();
            w = bounds.getWidth();
            h = bounds.getHeight();
        } else {
            w = stage.getWidth();
            h = stage.getHeight();
        }

        // Set ukuran root awal
        if (root instanceof javafx.scene.layout.Region r) {
            r.prefWidthProperty().unbind();
            r.prefHeightProperty().unbind();
            r.setPrefWidth(w);
            r.setPrefHeight(h);
            r.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        }

        Scene scene = stage.getScene();
        if (scene == null) {
            scene = new Scene(root, w, h);
            stage.setScene(scene);
        } else {
            // Lepaskan root dari scene lamanya jika ada (mencegah IllegalArgumentException)
            if (root.getScene() != null && root.getScene() != scene) {
                root.getScene().setRoot(new javafx.scene.layout.Region());
            }
            scene.setRoot(root);
        }
        scene.setUserData(finalScreen);

        // Bind root size ke scene size untuk resize dinamis (lebih efisien dari listener)
        if (root instanceof javafx.scene.layout.Region r) {
            r.prefWidthProperty().bind(scene.widthProperty());
            r.prefHeightProperty().bind(scene.heightProperty());
        }

        // Mulai animasi jika animated screen
        if (finalScreen instanceof AnimatedScreen) {
            ((AnimatedScreen) finalScreen).start();
        }
    }
}