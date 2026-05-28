package bananarep.gui.mainmenu;

import bananarep.gui.SceneManager;
import bananarep.gui.components.BananaButton;
import javafx.application.Platform;

/**
 * Wires button actions to SceneManager navigation.
 * Keeps event-handling logic out of MainMenuScreen (SRP).
 */
public class MainMenuController {

    private final MainMenuScreen screen;

    public MainMenuController(MainMenuScreen screen) {
        this.screen = screen;
    }

    public void bindNewGame(BananaButton btn) {
        btn.setOnAction(e -> SceneManager.getInstance().navigate(SceneManager.Screen.ENDING));
    }

    public void bindLoadGame(BananaButton btn) {
        btn.setOnAction(e -> {
            // TODO: open file chooser dialog, then navigate to GAME with loaded state
            SceneManager.getInstance().navigate(SceneManager.Screen.GAME);
        });
    }

    public void bindExit(BananaButton btn) {
        btn.setOnAction(e -> Platform.exit());
    }
}
