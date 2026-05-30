package bananarep.gui.mainmenu;
 
import bananarep.gui.SceneManager;
import bananarep.gui.components.BananaButton;
import bananarep.infra.GameFacade;
import java.io.File;
import javafx.application.Platform;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
 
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
            SceneManager.getInstance().navigate(SceneManager.Screen.LOBBY);
        });
    }
 
    public void bindLoadGame(BananaButton btn) {
        btn.setOnAction(e -> {
            Stage stage = (Stage) btn.getScene().getWindow();
            FileChooser fc = new FileChooser();
            fc.setTitle("Load Game State");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON Files", "*.json"));
            File file = fc.showOpenDialog(stage);
            if (file != null) {
                try {
                    GameFacade.getInstance().loadGame(file.getAbsolutePath());
                    SceneManager.getInstance().navigate(SceneManager.Screen.GAME);
                } catch (Exception ex) {
                    System.err.println("[MainMenuController] Gagal memuat game: " + ex.getMessage());
                    ex.printStackTrace();
                }
            }
        });
    }
 
    public void bindExit(BananaButton btn) {
        btn.setOnAction(e -> Platform.exit());
    }
}
 