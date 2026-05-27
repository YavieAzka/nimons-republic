package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.Player;
import bananarep.manager.RobberManager;
import bananarep.model.board.HexTile;
import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import javafx.scene.control.ScrollBar;
import java.util.List;

public class StealDialogController {

    private final Pane overlayHost;
    private final RobberManager robberManager;
    private final Player thief;
    private final HexTile targetTile;
    private final StealCallback onConfirm;
    private final Runnable onCancel;

    private Player selectedVictim = null;
    private StackPane overlayPane;

    @FunctionalInterface
    public interface StealCallback {
        void onSteal(Player victim);
    }

    public StealDialogController(Pane overlayHost, RobberManager robberManager, Player thief,
            HexTile targetTile, StealCallback onConfirm, Runnable onCancel) {
        this.overlayHost = overlayHost;
        this.robberManager = robberManager;
        this.thief = thief;
        this.targetTile = targetTile;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    public void show() {
        List<Player> candidates = robberManager.getStealCandidates(targetTile, thief);
        overlayPane = buildOverlay(candidates);
        overlayHost.getChildren().add(overlayPane);
        animateIn(overlayPane);
    }

    public void hide() {
        if (overlayPane != null)
            animateOut(overlayPane, () -> overlayHost.getChildren().remove(overlayPane));
    }

    private StackPane buildOverlay(List<Player> candidates) {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.55);");

        VBox dialog = new VBox(0);
        dialog.setMaxWidth(640);
        dialog.setStyle(
                "-fx-background-color: #FEFCE8;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 3;" +
                        "-fx-border-radius: 16;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 28, 0, 0, 8);");

        dialog.getChildren().addAll(buildHeader(), buildBody(candidates));
        overlay.getChildren().add(dialog);
        overlay.setOnMouseClicked(e -> {
            if (e.getTarget() == overlay) {
                hide();
                if (onCancel != null)
                    onCancel.run();
            }
        });
        return overlay;
    }

    private HBox buildHeader() {
        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 24, 14, 24));
        header.setStyle("-fx-background-color: #FFF0A0; -fx-background-radius: 13 13 0 0;");

        Node icon = loadIcon("/assets/icons/others/ResourceTheftHeaderIcon.png", 38);

        javafx.scene.text.Text title = new javafx.scene.text.Text("Resource Theft");
        title.setFont(FontLoader.pixel(26));
        title.setFill(Color.web(BananaTheme.GOLD_HEX));
        title.setStyle("-fx-stroke: #A07810; -fx-stroke-width: 0.8px;");

        header.getChildren().addAll(icon, title);
        return header;
    }

    private VBox buildBody(List<Player> candidates) {
        VBox body = new VBox(18);
        body.setPadding(new Insets(24, 28, 24, 28));

        Label instruction = new Label("Select ONE PLAYER bordering the Purple\nNimon new location");
        instruction.setFont(FontLoader.interBold(14));
        instruction.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        instruction.setAlignment(Pos.CENTER);
        instruction.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        instruction.setMaxWidth(Double.MAX_VALUE);

        HBox candidateRow = new HBox(16);
        candidateRow.setAlignment(Pos.CENTER);
        candidateRow.setPadding(new Insets(8, 8, 8, 8));

        ScrollPane scroll = new ScrollPane(candidateRow);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setFitToHeight(true);
        scroll.setPrefHeight(310);
        scroll.setStyle(
                "-fx-background: transparent;" +
                        "-fx-background-color: #E4DECD;" +
                        "-fx-border-color: transparent;" +
                        "-fx-border-width: 0;" +
                        "-fx-background-radius: 8;" +

                        "-fx-border-radius: 8;");
        scroll.skinProperty().addListener((obs, o, n) -> {
            javafx.application.Platform.runLater(() -> {
                scroll.lookupAll(".scroll-bar").forEach(node -> {
                    node.setStyle("-fx-background-color: #D8D2C2;");
                });
                scroll.lookupAll(".thumb").forEach(node -> {
                    node.setStyle("-fx-background-color: #A89880; -fx-background-radius: 4;");
                });
            });
        });

        if (candidates.isEmpty()) {
            Label noTarget = new Label("Tidak ada pemain yang bisa dicuri\ndi sekitar tile ini.");
            noTarget.setFont(FontLoader.inter(13));
            noTarget.setTextFill(Color.web("#9A8060"));
            noTarget.setAlignment(Pos.CENTER);
            noTarget.setPadding(new Insets(30));
            candidateRow.setAlignment(Pos.CENTER);
            candidateRow.getChildren().add(noTarget);
        } else {
            for (int i = 0; i < candidates.size(); i++)
                candidateRow.getChildren().add(buildPlayerCard(candidates.get(i), i));
        }

        HBox buttons = buildButtons(candidates.isEmpty());
        body.getChildren().addAll(instruction, scroll, buttons);
        return body;
    }

    private VBox buildPlayerCard(Player p, int index) {
        VBox card = new VBox(0);
        card.setAlignment(Pos.TOP_CENTER);
        card.setMinWidth(175);
        card.setMaxWidth(175);
        card.setCursor(javafx.scene.Cursor.HAND);
        card.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-background-radius: 10;" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 2;" +
                        "-fx-border-radius: 10;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 6, 0, 0, 2);");

        // ── TOP: gold — avatar kecil di tengah + nama + resource
        VBox topBox = new VBox(6);
        topBox.setAlignment(Pos.CENTER);
        topBox.setPadding(new Insets(14, 10, 12, 10));
        topBox.setMinHeight(180);
        topBox.setStyle("-fx-background-color: #FFF0A0; -fx-background-radius: 8 8 0 0;");

        Node avatar = loadPlayerAvatar(p, 56);
        StackPane avatarBox = new StackPane(avatar);
        avatarBox.setPrefSize(68, 68);
        avatarBox.setMaxSize(68, 68);
        avatarBox.setMinSize(68, 68);
        avatarBox.setStyle(
                "-fx-background-color: " + getPlayerBgColor(p) + ";" +
                        "-fx-background-radius: 8;" +
                        "-fx-border-color: rgba(80,50,0,0.5);" +
                        "-fx-border-width: 2;" +
                        "-fx-border-radius: 8;");

        Label name = new Label(p.getName());
        name.setFont(FontLoader.pixel(12));
        name.setStyle("-fx-text-fill: " + getPlayerTextColor(p)
                + "; -fx-font-family: 'Inter'; -fx-font-size: 13px; -fx-font-weight: bold;");
        name.setAlignment(Pos.CENTER);
        name.setMaxWidth(155);

        int total = p.getTotalResourceCount();
        Label resCount = new Label(total + " Resource\nCards");
        resCount.setFont(FontLoader.inter(11));
        resCount.setStyle("-fx-text-fill: " + BananaTheme.BROWN_HEX + ";");
        resCount.setAlignment(Pos.CENTER);
        resCount.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        topBox.getChildren().addAll(avatarBox, name, resCount);

        // ── DIVIDER
        Region divider = new Region();
        divider.setMinHeight(1);
        divider.setStyle("-fx-background-color: " + BananaTheme.GOLD_DARK_HEX + ";");

        // ── BOTTOM: cream — ? box + RANDOM ITEM
        VBox bottomBox = new VBox(6);
        bottomBox.setAlignment(Pos.CENTER);
        bottomBox.setPadding(new Insets(12, 10, 14, 10));
        bottomBox.setStyle(
                "-fx-background-color: #FFF8DC;" +
                        "-fx-background-radius: 0 0 8 8;");

        StackPane questionBox = new StackPane();
        questionBox.setPrefSize(50, 50);
        questionBox.setMaxSize(50, 50);
        questionBox.setStyle(
                "-fx-background-color: #FFF0B0;" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-style: dashed;" +
                        "-fx-border-width: 2;" +
                        "-fx-border-radius: 4;" +
                        "-fx-background-radius: 4;");
        Label questionMark = new Label("?");
        questionMark.setFont(FontLoader.pixel(24));
        questionMark.setStyle("-fx-text-fill: " + BananaTheme.BROWN_HEX + ";");
        questionBox.getChildren().add(questionMark);

        Label randomLabel = new Label("RANDOM ITEM");
        randomLabel.setFont(FontLoader.pixel(9));
        randomLabel.setStyle("-fx-text-fill: " + BananaTheme.BROWN_HEX + ";");

        bottomBox.getChildren().addAll(questionBox, randomLabel);
        card.getChildren().addAll(topBox, divider, bottomBox);

        // Hover — hanya avatarBox bg yang berubah
        card.setOnMouseEntered(e -> {
            if (selectedVictim != p)
                topBox.setStyle("-fx-background-color: " + BananaTheme.GOLD_HEX + "; -fx-background-radius: 8 8 0 0;");
        });
        card.setOnMouseExited(e -> {
            if (selectedVictim != p)
                topBox.setStyle("-fx-background-color: #FFF0A0; -fx-background-radius: 8 8 0 0;");
        });
        card.setOnMouseClicked(e -> selectVictim(p, card, topBox));

        // Stagger
        card.setOpacity(0);
        card.setTranslateY(15);
        PauseTransition delay = new PauseTransition(Duration.millis(80 * index));
        delay.setOnFinished(ev -> {
            FadeTransition ft = new FadeTransition(Duration.millis(200), card);
            ft.setToValue(1);
            ft.play();
            TranslateTransition tt = new TranslateTransition(Duration.millis(200), card);
            tt.setToY(0);
            tt.play();
        });
        delay.play();

        return card;
    }

    private HBox buildButtons(boolean noCandidates) {
        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER);
        row.setPadding(new Insets(4, 0, 0, 0));

        javafx.scene.control.Button cancelBtn = makeDialogButton("CANCEL");
        cancelBtn.setPrefWidth(180);
        cancelBtn.setOnAction(e -> {
            hide();
            if (onCancel != null)
                onCancel.run();
        });

        javafx.scene.control.Button confirmBtn = makeDialogButton("CONFIRM STEAL");
        confirmBtn.setPrefWidth(220);
        confirmBtn.setDisable(true);
        confirmBtn.setOnAction(e -> {
            if (selectedVictim != null) {
                hide();
                if (onConfirm != null)
                    onConfirm.onSteal(selectedVictim);
            }
        });

        row.setUserData(confirmBtn);

        if (noCandidates) {
            javafx.scene.control.Button okBtn = makeDialogButton("OK (SKIP STEAL)");
            okBtn.setPrefWidth(220);
            okBtn.setOnAction(e -> {
                hide();
                if (onCancel != null)
                    onCancel.run();
            });
            row.getChildren().add(okBtn);
        } else {
            row.getChildren().addAll(cancelBtn, confirmBtn);
        }
        return row;
    }

    private javafx.scene.control.Button makeDialogButton(String text) {
        javafx.scene.control.Button btn = new javafx.scene.control.Button(text);
        btn.setFont(FontLoader.pixel(11));
        btn.setCursor(javafx.scene.Cursor.HAND);
        applyBtnStyle(btn, false);
        btn.setOnMouseEntered(e -> applyBtnStyle(btn, true));
        btn.setOnMouseExited(e -> applyBtnStyle(btn, false));
        return btn;
    }

    private void applyBtnStyle(javafx.scene.control.Button btn, boolean hovered) {
        String bg = hovered ? BananaTheme.GOLD_HEX : "#FDFAF0";
        btn.setStyle(
                "-fx-background-color: " + bg + ";" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 2;" +
                        "-fx-text-fill: " + BananaTheme.BROWN_HEX + ";" +
                        "-fx-font-family: 'Pixelify Sans';" +
                        "-fx-font-size: 11px;" +
                        "-fx-padding: 10 20 10 20;" +
                        "-fx-cursor: hand;");
    }

    private void selectVictim(Player p, VBox card, VBox topBox) {
        if (overlayPane != null) {
            VBox dialog = (VBox) overlayPane.getChildren().get(0);
            VBox body = (VBox) dialog.getChildren().get(1);
            ScrollPane scroll = (ScrollPane) body.getChildren().get(1);
            HBox row = (HBox) scroll.getContent();
            for (Node n : row.getChildren()) {
                if (n instanceof VBox vc && vc.getUserData() instanceof Player pp) {
                    VBox tb = (VBox) vc.getChildren().get(0);
                    tb.setStyle("-fx-background-color: #FFF0A0; -fx-background-radius: 8 8 0 0;");
                }
            }
        }

        if (selectedVictim == p) {
            selectedVictim = null;
            topBox.setStyle("-fx-background-color: #FFF0A0; -fx-background-radius: 8 8 0 0;");
        } else {
            selectedVictim = p;
            topBox.setStyle("-fx-background-color: " + BananaTheme.GOLD_HEX + "; -fx-background-radius: 8 8 0 0;");
        }
        card.setUserData(p);
        updateConfirmButton();
    }

    private void updateConfirmButton() {
        if (overlayPane == null)
            return;
        VBox dialog = (VBox) overlayPane.getChildren().get(0);
        VBox body = (VBox) dialog.getChildren().get(1);
        HBox buttons = (HBox) body.getChildren().get(2);
        if (buttons.getUserData() instanceof javafx.scene.control.Button btn)
            btn.setDisable(selectedVictim == null);
    }

    private String buildAvatarBgStyle(Player p, boolean hovered) {
        String bg = hovered ? BananaTheme.GOLD_HEX : getPlayerBgColor(p);
        return "-fx-background-color: " + bg + ";" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: rgba(160,120,16,0.4);" +
                "-fx-border-width: 1;" +
                "-fx-border-radius: 8;";
    }

    private String getPlayerBgColor(Player p) {
        return switch (p.getColor()) {
            case RED -> "#F4A0A0";
            case BLUE -> "#A0B8F0";
            case GREEN -> "#A0D4A0";
            case YELLOW -> "#F0D870";
            default -> "#C0C0C0";
        };
    }

    private String getPlayerTextColor(Player p) {
        return switch (p.getColor()) {
            case RED -> "#C0392B";
            case BLUE -> "#1A5276";
            case GREEN -> "#1E8449";
            case YELLOW -> "#7D6608";
            default -> BananaTheme.BROWN_HEX;
        };
    }

    private Node loadPlayerAvatar(Player p, double size) {
        String path = switch (p.getColor()) {
            case RED -> "/assets/minions/RedMinion.png";
            case BLUE -> "/assets/minions/BlueMinion.png";
            case GREEN -> "/assets/minions/GreenMinion.png";
            case YELLOW -> "/assets/minions/YellowMinion.png";
            default -> "/assets/minions/BlueMinion.png";
        };
        return loadIcon(path, size);
    }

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
        Label fb = new Label("👤");
        fb.setStyle("-fx-font-size: " + size * 0.7 + ";");
        return fb;
    }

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