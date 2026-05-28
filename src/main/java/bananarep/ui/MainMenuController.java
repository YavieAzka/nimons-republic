package bananarep.ui;

import java.io.IOException;
import java.util.Objects;

import bananarep.infra.GameFacade;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;

public class MainMenuController {

    @FXML private Button newGameButton;
    @FXML private Button loadGameButton;
    @FXML private Button exitButton;

    private final GameFacade facade = GameFacade.getInstance();

    // @FXML
    // private void handleNewGame() throws IOException {
    //     Parent lobby = FXMLLoader.load(
    //             Objects.requireNonNull(getClass().getResource("/fxml/lobby.fxml")));
    //     Stage stage = (Stage) newGameButton.getScene().getWindow();
    //     stage.setScene(new Scene(lobby));
    // }

    @FXML
    private void handleNewGame() throws IOException {
        FXMLLoader loader = new FXMLLoader(
                Objects.requireNonNull(getClass().getResource("/fxml/game.fxml")));
        Parent game = loader.load();

        bananarep.model.board.Board board =
                new bananarep.model.board.StandardMapGenerator().generateBoard();
        bananarep.ui.GameBoardController controller = loader.getController();
        controller.setBoard(board);

        ((Stage) newGameButton.getScene().getWindow()).setScene(new Scene(game));
        ((Stage) newGameButton.getScene().getWindow()).setScene(new Scene(game));
        ((Stage) newGameButton.getScene().getWindow()).setMaximized(true);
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