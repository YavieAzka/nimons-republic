package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.game.GameBottomBar;
import bananarep.gui.game.GameRightPanel;
import bananarep.infra.GameFacade;
import bananarep.interfaces.Player;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.stage.StageStyle;

public class ManualDiceDialog {

    public static void show(GameFacade facade, GameBottomBar bottomBar, 
                            GameRightPanel rightPanel, Player p, Runnable onRollStart) {
        
        Dialog<int[]> dialog = new Dialog<>();
        dialog.initStyle(StageStyle.UNDECORATED);

        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.setStyle("-fx-background-color: #FDF6E3; -fx-border-color: #C8A83A; " +
                            "-fx-border-width: 3; -fx-border-radius: 5; -fx-background-radius: 5;");
        
        Label headerLabel = new Label("Masukkan Nilai Dadu (1 - 6)");
        headerLabel.setFont(FontLoader.pixelBold(16));
        headerLabel.setStyle("-fx-text-fill: #3B2B0F;");
        headerLabel.setPadding(new Insets(15, 10, 10, 10));
        dialogPane.setHeader(headerLabel);

        TextField d1Field = new TextField();
        d1Field.setPromptText("D1");
        d1Field.setPrefWidth(55);
        d1Field.setFont(FontLoader.pixelBold(14));
        d1Field.setStyle("-fx-background-color: #FFF; -fx-border-color: #C8A83A; -fx-text-fill: #3B2B0F; -fx-alignment: center;");

        TextField d2Field = new TextField();
        d2Field.setPromptText("D2");
        d2Field.setPrefWidth(55);
        d2Field.setFont(FontLoader.pixelBold(14));
        d2Field.setStyle("-fx-background-color: #FFF; -fx-border-color: #C8A83A; -fx-text-fill: #3B2B0F; -fx-alignment: center;");

        Label l1 = new Label("Dadu 1:");
        l1.setFont(FontLoader.pixel(12));
        l1.setStyle("-fx-text-fill: #3B2B0F;");
        
        Label l2 = new Label("Dadu 2:");
        l2.setFont(FontLoader.pixel(12));
        l2.setStyle("-fx-text-fill: #3B2B0F;");

        HBox inputBox = new HBox(10, l1, d1Field, l2, d2Field);
        inputBox.setAlignment(Pos.CENTER);
        inputBox.setPadding(new Insets(10, 15, 15, 15));
        dialogPane.setContent(inputBox);

        ButtonType okButtonType = new ButtonType("OKE", ButtonBar.ButtonData.OK_DONE);
        dialogPane.getButtonTypes().addAll(okButtonType, ButtonType.CANCEL);

        Button okButton = (Button) dialogPane.lookupButton(okButtonType);
        okButton.setDisable(true);
        okButton.setFont(FontLoader.pixelBold(12));
        okButton.setStyle("-fx-background-color: #c4a96a; -fx-text-fill: #2b1a00; -fx-cursor: hand;");
        
        Button cancelBtn = (Button) dialogPane.lookupButton(ButtonType.CANCEL);
        cancelBtn.setFont(FontLoader.pixelBold(12));
        cancelBtn.setStyle("-fx-background-color: #e0d0a8; -fx-text-fill: #2b1a00; -fx-cursor: hand;");

        ChangeListener<String> validator = (obs, oldV, newV) -> {
            boolean valid = false;
            try {
                int v1 = Integer.parseInt(d1Field.getText());
                int v2 = Integer.parseInt(d2Field.getText());
                if (v1 >= 1 && v1 <= 6 && v2 >= 1 && v2 <= 6) valid = true;
            } catch (NumberFormatException ignored) {}
            okButton.setDisable(!valid); 
        };
        d1Field.textProperty().addListener(validator);
        d2Field.textProperty().addListener(validator);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == okButtonType) {
                return new int[]{ Integer.parseInt(d1Field.getText()), Integer.parseInt(d2Field.getText()) };
            }
            return null;
        });

        dialog.showAndWait().ifPresent(result -> {
            onRollStart.run(); // Mengunci state isRolling di GameScreen
            bottomBar.rollDiceButton.setDisable(true);
            facade.rollDice(p, result[0], result[1]);
            
            int total = facade.getLastDiceTotal();
            rightPanel.setDiceAnimation("🎲 " + total);

            if (total != 7) {
                bottomBar.setPhase("BUILD / TRADE");
                bottomBar.setStatus("Rolled " + total + "!");
                bottomBar.enableBuildAndTradeButtons();
                rightPanel.setGameInstruction("🔨 Bangun, berdagang, atau akhiri giliran.");
            }
        });
    }
}