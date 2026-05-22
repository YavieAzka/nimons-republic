package bananarep.ui;

import javafx.fxml.FXML;
import javafx.scene.control.*;

public class LobbyController {

    @FXML private ComboBox<String> playerCountCombo;
    @FXML private TextField player1Name;
    @FXML private TextField player2Name;
    @FXML private TextField player3Name;
    @FXML private TextField player4Name;
    @FXML private Button loadMapPluginButton;
    @FXML private Button loadBotPluginButton;
    @FXML private Button startGameButton;

    @FXML
    public void initialize() {
        playerCountCombo.getItems().addAll("3 PLAYERS", "4 PLAYERS");
        playerCountCombo.setValue("3 PLAYERS");
    }

    @FXML
    private void handleLoadMapPlugin() {
        // TODO: Orang 3 — FileChooser → MapPluginLoader
    }

    @FXML
    private void handleLoadBotPlugin() {
        // TODO: Orang 3 — FileChooser → BotPluginLoader
    }

    @FXML
    private void handleStartGame() {
        // TODO: Orang 3 — validasi input → init GameFacade → pindah ke game.fxml
    }
}