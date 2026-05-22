package bananarep.ui;

import bananarep.infra.GameFacade;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.scene.control.Button;

import java.io.IOException;
import java.util.Objects;

public class MainMenuController {

    @FXML private Button newGameButton;
    @FXML private Button loadGameButton;
    @FXML private Button exitButton;

    private final GameFacade facade = GameFacade.getInstance();

    @FXML
    private void handleNewGame() throws IOException {
        Parent lobby = FXMLLoader.load(
                Objects.requireNonNull(getClass().getResource("/fxml/lobby.fxml")));
        Stage stage = (Stage) newGameButton.getScene().getWindow();
        stage.setScene(new Scene(lobby));
    }

    @FXML
    private void handleLoadGame() {
        // TODO: buka file chooser → facade.loadGame(path)
    }

    @FXML
    private void handleExit() {
        System.exit(0);
    }
}