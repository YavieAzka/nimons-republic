package bananarep.gui.game;

import bananarep.gui.assets.FontLoader;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Komponen UI khusus untuk menampilkan status giliran (Current State) 
 * dan menangani animasi kocokan dadu secara mandiri.
 */
public class GameStateCard extends VBox {

    private final Label instructionLabel;
    private final Label diceLabel;
    private final Button manualDiceBtn;
    private boolean isRolling = false;

    public GameStateCard() {
        super(8); // spacing antar elemen
        
        // Gaya layout persis seperti kartu lama di GameRightPanel
        setStyle("-fx-background-color: #FDF6E3; " +
                 "-fx-background-radius: 8; -fx-padding: 12; " +
                 "-fx-border-color: #C8A83A; -fx-border-radius: 8; -fx-border-width: 2;");

        Label title = new Label("CURRENT STATE");
        title.setFont(FontLoader.pixelBold(14));
        title.setStyle("-fx-text-fill: #8B6914;");
        title.setMaxWidth(Double.MAX_VALUE);
        title.setAlignment(Pos.CENTER);

        instructionLabel = new Label("Menunggu permainan dimulai...");
        instructionLabel.setFont(FontLoader.interBold(12));
        instructionLabel.setStyle("-fx-text-fill: #3B2B0F;");
        instructionLabel.setWrapText(true);

        diceLabel = new Label("");
        diceLabel.setFont(FontLoader.pixel(28));
        diceLabel.setStyle("-fx-text-fill: #E67E22; -fx-font-weight: bold;");
        diceLabel.setAlignment(Pos.CENTER);
        diceLabel.setMaxWidth(Double.MAX_VALUE);

        manualDiceBtn = new Button("SET MANUAL");
        manualDiceBtn.setFont(FontLoader.pixel(8));
        manualDiceBtn.getStyleClass().add("action-button");
        manualDiceBtn.setStyle("-fx-padding: 4 8 4 8; -fx-font-size: 10px;");

        VBox content = new VBox(8, instructionLabel, diceLabel, manualDiceBtn);
        content.setAlignment(Pos.CENTER);

        getChildren().addAll(title, content);
    }

    public Button getManualDiceBtn() { return manualDiceBtn; }
    public void setInstruction(String text) { instructionLabel.setText(text); }
    public void setDiceVisual(String text) { diceLabel.setText(text); }
    public boolean isRolling() { return isRolling; }

    /**
     * Memainkan animasi visual 1 detik sebelum memanggil aksi utama.
     */
    public void playRollAnimation(Runnable onBackendRoll, Runnable onSafeNetComplete) {
        if (isRolling) return;
        isRolling = true;
        
        Timeline rollAnimation = new Timeline();
        
        // Frame Animasi Visual Acak
        for (int i = 0; i < 10; i++) {
            rollAnimation.getKeyFrames().add(new KeyFrame(
                Duration.seconds(i * 0.1),
                e -> setDiceVisual("🎲 " + ((int)(Math.random() * 11) + 2))
            ));
        }
        
        // Frame Eksekusi Hasil Akhir
        rollAnimation.getKeyFrames().add(new KeyFrame(
            Duration.seconds(1.0),
            e -> {
                onBackendRoll.run(); 
                isRolling = false;
                if (onSafeNetComplete != null) onSafeNetComplete.run(); 
            }
        ));
        
        rollAnimation.play();
    }
}