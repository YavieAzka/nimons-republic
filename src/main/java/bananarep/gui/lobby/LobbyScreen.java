package bananarep.gui.lobby;

import java.util.Objects;

import bananarep.gui.base.BaseScreen;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

public class LobbyScreen extends BaseScreen {

    public LobbyScreen() throws Exception {
        super(loadFxml());
    }

    private static Parent loadFxml() throws Exception {
        return FXMLLoader.load(
            Objects.requireNonNull(LobbyScreen.class.getResource("/fxml/lobby.fxml"))
        );
    }

    @Override
    protected void buildUI() {
        // FXML handles the UI building
    }
}
