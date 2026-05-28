package bananarep.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import bananarep.gui.base.AnimatedScreen;
import bananarep.gui.base.BaseScreen;
import bananarep.gui.utils.SoundManager;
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

        // --- Audio Management ---
        if (screenType == Screen.ENDING) {
            SoundManager.getInstance().stopBgm();
        } else {
            SoundManager.getInstance().playBgm("/assets/sounds/Sand_Between_Toes.mp3");
        }

        // Ambil ukuran stage yang sudah maximize
        // isMaximized() true → gunakan ukuran layar via Screen bounds
        double w, h;
        if (stage.isMaximized()) {
            // Pakai ukuran visual stage saat maximize
            javafx.geometry.Rectangle2D bounds =
                javafx.stage.Screen.getPrimary().getVisualBounds();
            w = bounds.getWidth();
            h = bounds.getHeight();
        } else {
            w = stage.getWidth();
            h = stage.getHeight();
        }

        // Set ukuran root agar mengisi layar
        if (finalScreen.getRoot() instanceof javafx.scene.layout.Region) {
            javafx.scene.layout.Region r =
                (javafx.scene.layout.Region) finalScreen.getRoot();
            r.setPrefWidth(w);
            r.setPrefHeight(h);
            r.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        }

        Scene scene = new Scene(finalScreen.getRoot(), w, h);
        scene.setUserData(finalScreen);
        stage.setScene(scene);

        // Bind scene size ke stage untuk resize dinamis
        scene.widthProperty().addListener((obs, oldW, newW) -> {
            if (finalScreen.getRoot() instanceof javafx.scene.layout.Region) {
                ((javafx.scene.layout.Region) finalScreen.getRoot())
                    .setPrefWidth(newW.doubleValue());
            }
        });
        scene.heightProperty().addListener((obs, oldH, newH) -> {
            if (finalScreen.getRoot() instanceof javafx.scene.layout.Region) {
                ((javafx.scene.layout.Region) finalScreen.getRoot())
                    .setPrefHeight(newH.doubleValue());
            }
        });

        // Mulai animasi jika animated screen
        if (finalScreen instanceof AnimatedScreen) {
            ((AnimatedScreen) finalScreen).start();
        }
    }
}