package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.components.BananaButton;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.Player;
import bananarep.manager.RobberManager;
import bananarep.model.board.HexTile;
import bananarep.model.player.PlayerColor;
import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import javafx.scene.control.ScrollPane;

import java.util.List;

/**
 * Dialog "Resource Theft" — muncul setelah Nimon Ungu dipindah (Knight/dadu 7).
 * Pemain memilih 1 kandidat untuk dicuri resource-nya secara acak.
 *
 * Cara pakai:
 * StealDialogController dialog = new StealDialogController(
 * overlayPane, robberManager, thief, targetTile,
 * onConfirm, onCancel
 * );
 * dialog.show();
 */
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

    public StealDialogController(Pane overlayHost,
            RobberManager robberManager,
            Player thief,
            HexTile targetTile,
            StealCallback onConfirm,
            Runnable onCancel) {
        this.overlayHost = overlayHost;
        this.robberManager = robberManager;
        this.thief = thief;
        this.targetTile = targetTile;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public void show() {
        List<Player> candidates = robberManager.getStealCandidates(targetTile, thief);
        overlayPane = buildOverlay(candidates);
        overlayHost.getChildren().add(overlayPane);
        animateIn(overlayPane);
    }

    public void hide() {
        if (overlayPane != null) {
            animateOut(overlayPane, () -> overlayHost.getChildren().remove(overlayPane));
        }
    }

    // ── Build UI ──────────────────────────────────────────────────────────────

    private StackPane buildOverlay(List<Player> candidates) {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.55);");

        VBox dialog = new VBox(0);
        dialog.setMaxWidth(640);
        dialog.setStyle(
                "-fx-background-color: #FEFCE8;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: " + BananaTheme.GOLD_HEX + ";" +
                        "-fx-border-width: 3;" +
                        "-fx-border-radius: 16;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 28, 0, 0, 8);");

        dialog.getChildren().addAll(
                buildHeader(),
                buildBody(candidates));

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

    // ── Header ────────────────────────────────────────────────────────────────

    private HBox buildHeader() {
        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 24, 14, 24));
        header.setStyle(
                "-fx-background-color: " + BananaTheme.GOLD_HEX + ";" +
                        "-fx-background-radius: 13 13 0 0;");

        Node icon = loadIcon("/assets/cards/KnightCard.png", 38);

        Label title = new Label("Resource Theft");
        title.setFont(FontLoader.pixel(20));
        title.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        header.getChildren().addAll(icon, title);
        return header;
    }

    // ── Body ──────────────────────────────────────────────────────────────────

    private VBox buildBody(List<Player> candidates) {
        VBox body = new VBox(18);
        body.setPadding(new Insets(24, 28, 24, 28));

        // Instruksi
        Label instruction = new Label(
                "Select ONE PLAYER bordering the Purple\nNimon new location");
        instruction.setFont(FontLoader.interBold(14));
        instruction.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        instruction.setAlignment(Pos.CENTER);
        instruction.setMaxWidth(Double.MAX_VALUE);

        // Kandidat cards
        HBox candidateRow = new HBox(16);
        candidateRow.setAlignment(Pos.CENTER);
        candidateRow.setPadding(new Insets(8, 0, 8, 0));

        // Scroll wrapper kalau kandidat banyak
        ScrollPane scroll = new ScrollPane(candidateRow);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setFitToHeight(true);
        scroll.setPrefHeight(250);
        scroll.setStyle(
                "-fx-background: transparent;" +
                        "-fx-background-color: rgba(255,255,255,0.5);" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: #E0D090;" +
                        "-fx-border-width: 1;" +
                        "-fx-border-radius: 12;");

        if (candidates.isEmpty()) {
            Label noTarget = new Label("Tidak ada pemain yang bisa dicuri\ndi sekitar tile ini.");
            noTarget.setFont(FontLoader.inter(13));
            noTarget.setTextFill(Color.web("#9A8060"));
            noTarget.setAlignment(Pos.CENTER);
            noTarget.setPadding(new Insets(30));
            candidateRow.setAlignment(Pos.CENTER);
            candidateRow.getChildren().add(noTarget);
        } else {
            for (int i = 0; i < candidates.size(); i++) {
                candidateRow.getChildren().add(buildPlayerCard(candidates.get(i), i));
            }
        }

        // Tombol footer
        HBox buttons = buildButtons(candidates.isEmpty());

        body.getChildren().addAll(instruction, scroll, buttons);
        return body;
    }

    // ── Player Card ───────────────────────────────────────────────────────────

    private VBox buildPlayerCard(Player p, int index) {
        VBox card = new VBox(10);
        card.setAlignment(Pos.TOP_CENTER);
        card.setMinWidth(175);
        card.setMaxWidth(175);
        card.setCursor(javafx.scene.Cursor.HAND);
        card.setStyle(buildPlayerCardStyle(p, false));

        // Player minion image
        Node avatar = loadPlayerAvatar(p, 72);
        StackPane avatarBox = new StackPane(avatar);
        avatarBox.setPadding(new Insets(10, 10, 6, 10));
        avatarBox.setStyle(
                "-fx-background-color: " + getPlayerBgColor(p) + ";" +
                        "-fx-background-radius: 8 8 0 0;");

        // Name
        Label name = new Label(p.getName());
        name.setFont(FontLoader.pixel(13));
        name.setTextFill(Color.web(getPlayerTextColor(p)));
        name.setAlignment(Pos.CENTER);
        name.setMaxWidth(175);

        // Resource count
        int total = p.getTotalResourceCount();
        Label resCount = new Label(total + " Resource Cards");
        resCount.setFont(FontLoader.inter(11));
        resCount.setTextFill(Color.web("#7A6030"));
        resCount.setAlignment(Pos.CENTER);

        // Divider
        Region divider = new Region();
        divider.setMinHeight(1);
        divider.setStyle("-fx-background-color: #E0D090;");

        // Random item indicator
        VBox randomBox = new VBox(4);
        randomBox.setAlignment(Pos.CENTER);
        randomBox.setPadding(new Insets(8, 0, 10, 0));
        Label questionMark = new Label("?");
        questionMark.setFont(FontLoader.pixel(28));
        questionMark.setTextFill(Color.web("#B09040"));
        questionMark.setStyle(
                "-fx-background-color: rgba(255,220,80,0.25);" +
                        "-fx-background-radius: 6;" +
                        "-fx-padding: 4 12 4 12;");
        Label randomLabel = new Label("RANDOM ITEM");
        randomLabel.setFont(FontLoader.pixel(9));
        randomLabel.setTextFill(Color.web("#9A8030"));
        randomBox.getChildren().addAll(questionMark, randomLabel);

        card.getChildren().addAll(avatarBox, name, resCount, divider, randomBox);

        // Hover/select
        card.setOnMouseEntered(e -> {
            if (selectedVictim != p)
                card.setStyle(buildPlayerCardStyle(p, true));
        });
        card.setOnMouseExited(e -> {
            if (selectedVictim != p)
                card.setStyle(buildPlayerCardStyle(p, false));
        });
        card.setOnMouseClicked(e -> selectVictim(p, card));

        // Stagger animation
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

    // ── Footer Buttons ────────────────────────────────────────────────────────

    private HBox buildButtons(boolean noCandidates) {
        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER);
        row.setPadding(new Insets(4, 0, 0, 0));

        BananaButton cancelBtn = new BananaButton("Cancel", BananaButton.Variant.SECONDARY);
        cancelBtn.setPrefWidth(180);
        cancelBtn.setOnAction(e -> {
            hide();
            if (onCancel != null)
                onCancel.run();
        });

        BananaButton confirmBtn = new BananaButton("Confirm Steal");
        confirmBtn.setPrefWidth(220);
        confirmBtn.setDisable(true);
        confirmBtn.setUserData("confirmBtn");
        confirmBtn.setOnAction(e -> {
            if (selectedVictim != null) {
                hide();
                if (onConfirm != null)
                    onConfirm.onSteal(selectedVictim);
            }
        });

        // Simpan ref untuk update
        row.setUserData(confirmBtn);

        if (noCandidates) {
            // Tidak ada kandidat — hanya tombol OK
            BananaButton okBtn = new BananaButton("OK (Skip Steal)");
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

    // ── Selection ─────────────────────────────────────────────────────────────

    private void selectVictim(Player p, VBox card) {
        // Reset semua card
        if (overlayPane != null) {
            StackPane overlay = overlayPane;
            VBox dialog = (VBox) overlay.getChildren().get(0);
            VBox body = (VBox) dialog.getChildren().get(1);
            ScrollPane scroll = (ScrollPane) body.getChildren().get(1);
            HBox row = (HBox) scroll.getContent();
            for (Node n : row.getChildren()) {
                if (n instanceof VBox vc) {
                    Object data = vc.getUserData();
                    if (data instanceof Player pp)
                        vc.setStyle(buildPlayerCardStyle(pp, false));
                }
            }
        }

        if (selectedVictim == p) {
            selectedVictim = null;
            card.setStyle(buildPlayerCardStyle(p, false));
        } else {
            selectedVictim = p;
            card.setUserData(p);
            card.setStyle(
                    buildPlayerCardStyle(p, true) +
                            "-fx-border-color: #FFD966; -fx-border-width: 3;");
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
        if (buttons.getUserData() instanceof BananaButton btn) {
            btn.setDisable(selectedVictim == null);
        }
    }

    // ── Style Helpers ─────────────────────────────────────────────────────────

    private String buildPlayerCardStyle(Player p, boolean hovered) {
        String bg = hovered ? "#FFF8C0" : "#FFFDE8";
        String border = hovered ? "#FFD700" : "#D4B87A";
        String shadow = hovered
                ? "-fx-effect: dropshadow(gaussian, rgba(255,200,50,0.5), 12, 0, 0, 4);"
                : "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 8, 0, 0, 3);";
        return "-fx-background-color: " + bg + ";" +
                "-fx-background-radius: 10;" +
                "-fx-border-color: " + border + ";" +
                "-fx-border-width: 2;" +
                "-fx-border-radius: 10;" +
                shadow;
    }

    private String getPlayerBgColor(Player p) {
        return switch (p.getColor()) {
            case RED -> "#FFE8E8";
            case BLUE -> "#E8F0FF";
            case GREEN -> "#E8FFE8";
            case YELLOW -> "#FFFCE0";
            default -> "#F0F0F0";
        };
    }

    private String getPlayerTextColor(Player p) {
        return switch (p.getColor()) {
            case RED -> "#C0392B";
            case BLUE -> "#2471A3";
            case GREEN -> "#1E8449";
            case YELLOW -> "#B7950B";
            default -> BananaTheme.BROWN_HEX;
        };
    }

    // ── Image Helpers ─────────────────────────────────────────────────────────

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
