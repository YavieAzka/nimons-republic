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
        btn.setOnAction(e -> {
            // TODO (Orang 3): Ganti navigate langsung dengan:
            //   1. Tampilkan LobbyScreen untuk input nama pemain
            //   2. LobbyController membuat GameScreen(players, board)
            //   3. SceneManager.getInstance().setScreen(Screen.GAME, gameScreen)
            //   4. SceneManager.getInstance().navigate(Screen.GAME)
            SceneManager.getInstance().navigate(SceneManager.Screen.GAME);
        });
    }
 
    public void bindLoadGame(BananaButton btn) {
        btn.setOnAction(e -> {
            // TODO (Orang 5): Buka file chooser dialog, load game state, lalu navigate ke GAME
            // FileChooser fc = new FileChooser();
            // File file = fc.showOpenDialog(stage);
            // if (file != null) facade.loadGame(file.getAbsolutePath());
            // SceneManager.getInstance().navigate(SceneManager.Screen.GAME);
            System.out.println("[MainMenuController] Load Game belum diimplementasi.");
        });
    }
 
    public void bindExit(BananaButton btn) {
        btn.setOnAction(e -> Platform.exit());
    }
}
 