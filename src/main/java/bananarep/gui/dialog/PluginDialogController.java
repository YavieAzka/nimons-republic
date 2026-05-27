package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.components.DialogButton;
import bananarep.gui.theme.BananaTheme;
import bananarep.infra.GameFacade;
import bananarep.plugin.CardPluginLoader;
import bananarep.plugin.PluginLoader;
import bananarep.model.card.Deck;
import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.File;

/**
 * Dialog "Settings & Plugins" — muncul saat pemain klik tombol gear di game
 * board.
 *
 * Fitur:
 * - Save Current Game → panggil GameFacade.saveGame()
 * - Load Card Plugin → buka file chooser .jar, load via CardPluginLoader
 *
 * Cara pakai:
 * new PluginDialogController(overlayPane, gameFacade, deck,
 * ownerWindow).show();
 */
public class PluginDialogController {

    private final Pane overlayHost;
    private final GameFacade gameFacade;
    private final Deck deck;
    private final Window ownerWindow;
    private final Runnable onClose;

    private StackPane overlayPane;

    // Status label untuk feedback
    private Label statusLabel;

    public PluginDialogController(Pane overlayHost,
            GameFacade gameFacade,
            Deck deck,
            Window ownerWindow,
            Runnable onClose) {
        this.overlayHost = overlayHost;
        this.gameFacade = gameFacade;
        this.deck = deck;
        this.ownerWindow = ownerWindow;
        this.onClose = onClose;
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public void show() {
        overlayPane = buildOverlay();
        overlayHost.getChildren().add(overlayPane);
        animateIn(overlayPane);
    }

    public void hide() {
        if (overlayPane != null)
            animateOut(overlayPane, () -> overlayHost.getChildren().remove(overlayPane));
    }

    // ── Build UI ──────────────────────────────────────────────────────────────

    private StackPane buildOverlay() {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.55);");

        VBox dialog = new VBox(0);
        dialog.setMaxWidth(640);
        dialog.setMaxHeight(Region.USE_PREF_SIZE);
        dialog.setStyle(
                "-fx-background-color: #FEFCE8;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 3;" +
                        "-fx-border-radius: 16;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 28, 0, 0, 8);");

        dialog.getChildren().addAll(buildHeader(), buildBody());

        StackPane.setAlignment(dialog, Pos.CENTER);
        overlay.getChildren().add(dialog);

        overlay.setOnMouseClicked(e -> {
            if (e.getTarget() == overlay) {
                hide();
                if (onClose != null)
                    onClose.run();
            }
        });
        return overlay;
    }

    // ── Header ────────────────────────────────────────────────────────────────

    private HBox buildHeader() {
        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 24, 14, 24));
        header.setStyle(
                "-fx-background-color: " + BananaTheme.HEADER_BG_HEX + ";" + "-fx-background-radius: 13 13 0 0;");

        Node icon = loadIcon("/assets/icons/others/SettingsPluginIconHeader.png", 38);

        javafx.scene.text.Text title = new javafx.scene.text.Text("Settings & Plugins");
        title.setFont(FontLoader.pixel(26));
        title.setFill(Color.web(BananaTheme.GOLD_HEX));
        title.setStyle("-fx-stroke: #A07810; -fx-stroke-width: 0.8px;");

        header.getChildren().addAll(icon, title);
        return header;
    }

    // ── Body ──────────────────────────────────────────────────────────────────

    private VBox buildBody() {
        VBox body = new VBox(20);
        body.setPadding(new Insets(24, 28, 24, 28));
        body.setAlignment(Pos.CENTER);

        // Dua card di baris tengah
        HBox cardRow = new HBox(20);
        cardRow.setAlignment(Pos.CENTER);
        cardRow.getChildren().addAll(
                buildActionCard(
                        "/assets/icons/others/SaveGameIcon.png",
                        "Save Current\nGame",
                        "SAVE STATE",
                        this::handleSaveGame),
                buildActionCard(
                        "/assets/icons/others/LoadPluginIcon.png",
                        "Load Card\nPlugin (.jar)",
                        "BROWSE FILES",
                        this::handleLoadPlugin));

        // Status label — feedback setelah aksi
        statusLabel = new Label("");
        statusLabel.setFont(FontLoader.inter(11));
        statusLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        statusLabel.setAlignment(Pos.CENTER);
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);

        // Exit button
        DialogButton exitBtn = new DialogButton("EXIT");
        exitBtn.setPrefWidth(180);
        exitBtn.setOnAction(e -> {
            hide();
            if (onClose != null)
                onClose.run();
        });

        HBox exitRow = new HBox(exitBtn);
        exitRow.setAlignment(Pos.CENTER_RIGHT);

        body.getChildren().addAll(cardRow, statusLabel, exitRow);
        return body;
    }

    // ── Action Card ───────────────────────────────────────────────────────────

    private VBox buildActionCard(String iconPath, String labelText, String btnText, Runnable action) {
        VBox card = new VBox(14);
        card.setAlignment(Pos.CENTER);
        card.setMinWidth(200);
        card.setMaxWidth(220);
        card.setPadding(new Insets(20, 16, 16, 16));
        card.setStyle(
                "-fx-background-color: #FEFCE8;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 2;" +
                        "-fx-border-radius: 12;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 8, 0, 0, 2);");

        // Icon
        Node icon = loadIcon(iconPath, 64);
        StackPane iconBox = new StackPane(icon);
        iconBox.setPrefSize(80, 80);

        // Label
        Label label = new Label(labelText);
        label.setFont(FontLoader.pixel(13));
        label.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        label.setAlignment(Pos.CENTER);
        label.setWrapText(true);
        label.setMaxWidth(180);

        // Button
        DialogButton btn = new DialogButton(btnText);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> action.run());

        card.getChildren().addAll(iconBox, label, btn);
        return card;
    }

    // ── Action Handlers ───────────────────────────────────────────────────────

    private void handleSaveGame() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Save Game");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Banana Republic Save (*.json)", "*.json"));
        fc.setInitialFileName("savegame.json");

        File file = fc.showSaveDialog(ownerWindow);
        if (file != null) {
            try {
                gameFacade.saveGame(file.getAbsolutePath());
                showStatus("✓ Game saved to: " + file.getName(), false);
            } catch (Exception ex) {
                showStatus("✗ Save failed: " + ex.getMessage(), true);
            }
        }
    }

    private void handleLoadPlugin() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Load Card Plugin");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("JAR Plugin (*.jar)", "*.jar"));

        File file = fc.showOpenDialog(ownerWindow);
        if (file != null) {
            // Minta nama class dari plugin
            showClassNameInput(file);
        }
    }

    private void showClassNameInput(File jarFile) {
        // Overlay kedua — input nama kelas
        VBox inputDialog = new VBox(14);
        inputDialog.setMaxWidth(420);
        inputDialog.setMaxHeight(Region.USE_PREF_SIZE);
        inputDialog.setPadding(new Insets(20, 24, 20, 24));
        inputDialog.setAlignment(Pos.CENTER_LEFT);
        inputDialog.setStyle(
                "-fx-background-color: #FEFCE8;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 2;" +
                        "-fx-border-radius: 12;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.35), 20, 0, 0, 6);");

        Label fileLabel = new Label("File: " + jarFile.getName());
        fileLabel.setFont(FontLoader.inter(11));
        fileLabel.setTextFill(Color.web("#9A8060"));

        Label prompt = new Label("Nama kelas (contoh: com.plugin.MyCard):");
        prompt.setFont(FontLoader.interBold(13));
        prompt.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        TextField classInput = new TextField();
        classInput.setFont(FontLoader.inter(12));
        classInput.setPromptText("com.example.PluginCard");
        classInput.setStyle(
                "-fx-background-color: white;" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 1.5;" +
                        "-fx-border-radius: 6;" +
                        "-fx-background-radius: 6;" +
                        "-fx-padding: 8 10 8 10;");

        HBox btnRow = new HBox(10);
        btnRow.setAlignment(Pos.CENTER_RIGHT);

        DialogButton cancelBtn = new DialogButton("CANCEL");
        cancelBtn.setPrefWidth(120);

        DialogButton loadBtn = new DialogButton("LOAD");
        loadBtn.setPrefWidth(120);

        btnRow.getChildren().addAll(cancelBtn, loadBtn);
        inputDialog.getChildren().addAll(fileLabel, prompt, classInput, btnRow);

        // Tambah ke overlay yang sama
        StackPane.setAlignment(inputDialog, Pos.CENTER);
        overlayPane.getChildren().add(inputDialog);

        // Animasi masuk
        inputDialog.setOpacity(0);
        inputDialog.setScaleX(0.92);
        inputDialog.setScaleY(0.92);
        FadeTransition ft = new FadeTransition(Duration.millis(150), inputDialog);
        ft.setToValue(1);
        ft.play();
        ScaleTransition st = new ScaleTransition(Duration.millis(180), inputDialog);
        st.setToX(1);
        st.setToY(1);
        st.play();

        cancelBtn.setOnAction(e -> overlayPane.getChildren().remove(inputDialog));

        loadBtn.setOnAction(e -> {
            String className = classInput.getText().trim();
            if (className.isEmpty()) {
                classInput.setStyle(
                        "-fx-border-color: #E05050;" +
                                "-fx-border-width: 2;" +
                                "-fx-border-radius: 6;" +
                                "-fx-background-radius: 6;" +
                                "-fx-padding: 8 10 8 10;");
                return;
            }
            overlayPane.getChildren().remove(inputDialog);
            try {
                CardPluginLoader loader = new CardPluginLoader(deck);
                loader.load(jarFile.getAbsolutePath(), className);
                showStatus("✓ Plugin loaded: " + jarFile.getName(), false);
            } catch (Exception ex) {
                showStatus("✗ Load failed: " + ex.getMessage(), true);
            }
        });
    }

    // ── Status Feedback ───────────────────────────────────────────────────────

    private void showStatus(String msg, boolean isError) {
        if (statusLabel == null)
            return;
        statusLabel.setText(msg);
        statusLabel.setTextFill(isError ? Color.web("#C0392B") : Color.web("#1E8449"));
        statusLabel.setVisible(true);
        statusLabel.setManaged(true);

        // Auto-hide setelah 3 detik
        PauseTransition pause = new PauseTransition(Duration.seconds(3));
        pause.setOnFinished(e -> {
            statusLabel.setVisible(false);
            statusLabel.setManaged(false);
        });
        pause.play();
    }

    // ── Image Helpers ─────────────────────────────────────────────────────────

    private Node loadIcon(String path, double size) {
        try {
            var stream = getClass().getResourceAsStream(path);
            if (stream != null) {
                ImageView iv = new ImageView(new Image(stream));
                iv.setFitWidth(size);
                iv.setFitHeight(size);
                iv.setPreserveRatio(true);
                return iv;
            }
        } catch (Exception ignored) {
        }
        // Fallback text icon
        Label fb = new Label(getFallbackIcon(path));
        fb.setStyle("-fx-font-size: " + (size * 0.65) + ";");
        return fb;
    }

    private String getFallbackIcon(String path) {
        if (path.contains("Save"))
            return "💾";
        if (path.contains("Plugin") || path.contains("Load"))
            return "🔌";
        return "⚙";
    }

    // ── Animations ────────────────────────────────────────────────────────────

    private void animateIn(StackPane overlay) {
        overlay.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(180), overlay);
        ft.setToValue(1);
        ft.play();
        VBox dialog = (VBox) overlay.getChildren().get(0);
        dialog.setScaleX(0.92);
        dialog.setScaleY(0.92);
        ScaleTransition st = new ScaleTransition(Duration.millis(200), dialog);
        st.setToX(1);
        st.setToY(1);
        st.setInterpolator(Interpolator.SPLINE(0.34, 1.0, 0.64, 1.0));
        st.play();
    }

    private void animateOut(StackPane overlay, Runnable after) {
        FadeTransition ft = new FadeTransition(Duration.millis(140), overlay);
        ft.setToValue(0);
        ft.setOnFinished(e -> {
            if (after != null)
                after.run();
        });
        ft.play();
    }
}