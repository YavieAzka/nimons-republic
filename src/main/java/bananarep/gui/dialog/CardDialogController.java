package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.components.BananaButton;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.Player;
import bananarep.manager.CardManager;
import bananarep.model.card.KnightCard;
import bananarep.model.card.MonopolyCard;
import bananarep.model.card.RoadBuildingCard;
import bananarep.model.card.VictoryPointCard;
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
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.List;

/**
 * Dialog untuk menampilkan dan memainkan Experiment Cards di tangan pemain.
 * Dipanggil saat pemain klik tombol "Cards" di GameBoardController.
 *
 * Cara pakai:
 *   CardDialogController dialog = new CardDialogController(
 *       overlayPane, cardManager, currentPlayer,
 *       onBuy, onPlay, onCancel
 *   );
 *   dialog.show();
 */
public class CardDialogController {

    // ── Dependencies ──────────────────────────────────────────────────────────
    private final Pane        overlayHost;   // StackPane dari GameBoardController
    private final CardManager cardManager;
    private final Player      player;

    // ── Callbacks ─────────────────────────────────────────────────────────────
    private final Runnable           onBuyCard;
    private final CardPlayCallback   onPlayCard;
    private final Runnable           onCancel;

    // ── State ─────────────────────────────────────────────────────────────────
    private ExperimentCard selectedCard = null;
    private StackPane      overlayPane;

    // ── Label dinamis ─────────────────────────────────────────────────────────
    private Label playBtn_label;

    @FunctionalInterface
    public interface CardPlayCallback {
        void onPlay(ExperimentCard card);
    }

    // ─────────────────────────────────────────────────────────────────────────
    public CardDialogController(Pane overlayHost,
                                CardManager cardManager,
                                Player player,
                                Runnable onBuyCard,
                                CardPlayCallback onPlayCard,
                                Runnable onCancel) {
        this.overlayHost = overlayHost;
        this.cardManager = cardManager;
        this.player      = player;
        this.onBuyCard   = onBuyCard;
        this.onPlayCard  = onPlayCard;
        this.onCancel    = onCancel;
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public void show() {
        overlayPane = buildOverlay();
        overlayHost.getChildren().add(overlayPane);
        animateIn(overlayPane);
    }

    public void hide() {
        if (overlayPane != null) {
            animateOut(overlayPane, () -> overlayHost.getChildren().remove(overlayPane));
        }
    }

    // ── Build UI ──────────────────────────────────────────────────────────────

    private StackPane buildOverlay() {
        // Semi-transparent backdrop
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.55);");
        StackPane.setAlignment(overlay, Pos.CENTER);

        // Dialog box — ukuran mengacu desain (lebar ~900, tinggi auto)
        VBox dialog = new VBox(0);
        dialog.setMaxWidth(920);
        dialog.setMaxHeight(620);
        dialog.setStyle(
            "-fx-background-color: #FDFAF0;" +
            "-fx-background-radius: 16;" +
            "-fx-border-color: " + BananaTheme.GOLD_HEX + ";" +
            "-fx-border-width: 3;" +
            "-fx-border-radius: 16;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.45), 32, 0, 0, 10);"
        );

        dialog.getChildren().addAll(
            buildHeader(),
            buildCardArea(),
            buildFooter()
        );

        overlay.getChildren().add(dialog);
        // Klik backdrop untuk tutup
        overlay.setOnMouseClicked(e -> {
            if (e.getTarget() == overlay) { hide(); if (onCancel != null) onCancel.run(); }
        });
        return overlay;
    }

    // ── Header ────────────────────────────────────────────────────────────────

    private HBox buildHeader() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(18, 24, 14, 24));
        header.setStyle(
            "-fx-background-color: " + BananaTheme.GOLD_HEX + ";" +
            "-fx-background-radius: 13 13 0 0;"
        );

        // Ikon kartu
        Node icon = loadIcon("/assets/icons/others/CardIcon.png", 42);

        Label title = new Label("Experiment Cards");
        title.setFont(FontLoader.pixel(22));
        title.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        title.setStyle("-fx-effect: dropshadow(three-pass-box, " + BananaTheme.GOLD_DARK_HEX + ", 2, 0, 1, 2);");

        header.getChildren().addAll(icon, title);
        return header;
    }

    // ── Card Scroll Area ──────────────────────────────────────────────────────

    private VBox buildCardArea() {
        HBox cardRow = new HBox(14);
        cardRow.setPadding(new Insets(16, 8, 8, 8));
        cardRow.setAlignment(Pos.CENTER_LEFT);

        List<ExperimentCard> hand = player.getExperimentCardsInHand();

        if (hand.isEmpty()) {
            Label empty = new Label("Kamu tidak punya kartu di tangan.");
            empty.setFont(FontLoader.inter(14));
            empty.setTextFill(Color.web("#9A8060"));
            empty.setPadding(new Insets(40));
            cardRow.setAlignment(Pos.CENTER);
            cardRow.getChildren().add(empty);
        } else {
            for (int i = 0; i < hand.size(); i++) {
                ExperimentCard card = hand.get(i);
                boolean playable = cardManager.canPlayCard(player, card);
                Node cardNode = buildCardTile(card, playable, i);
                cardRow.getChildren().add(cardNode);
            }
        }

        ScrollPane scroll = new ScrollPane(cardRow);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setFitToHeight(true);
        scroll.setPrefHeight(300);
        scroll.setStyle(
            "-fx-background: transparent;" +
            "-fx-background-color: transparent;" +
            "-fx-border-color: transparent;"
        );
        scroll.setPadding(new Insets(0));

        VBox area = new VBox(0);
        area.setStyle("-fx-background-color: #FDFAF0;");
        area.setPadding(new Insets(12, 16, 0, 16));
        area.getChildren().add(scroll);
        VBox.setVgrow(area, Priority.ALWAYS);
        return area;
    }

    // ── Single Card Tile ──────────────────────────────────────────────────────

    private Node buildCardTile(ExperimentCard card, boolean playable, int index) {
        VBox tile = new VBox(0);
        tile.setMinWidth(170);
        tile.setMaxWidth(170);
        tile.setPrefHeight(260);
        tile.setAlignment(Pos.TOP_CENTER);
        tile.setCursor(javafx.scene.Cursor.HAND);

        String tileStyle = buildCardStyle(card, false);
        tile.setStyle(tileStyle);

        // Image area (top ~40% of card)
        Pane imagePane = new Pane();
        imagePane.setPrefHeight(110);
        imagePane.setMinHeight(110);
        imagePane.setStyle(buildCardImageBg(card));

        Node img = loadCardImage(card, 64);
        StackPane imgWrapper = new StackPane(img);
        imgWrapper.setPrefSize(170, 110);
        imagePane.getChildren().add(imgWrapper);

        // Card name
        Label name = new Label(card.getCardName());
        name.setFont(FontLoader.pixel(13));
        name.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        name.setWrapText(true);
        name.setAlignment(Pos.CENTER);
        name.setPadding(new Insets(10, 8, 4, 8));
        name.setMaxWidth(170);
        name.setStyle("-fx-font-weight: bold;");

        // Description
        Label desc = new Label(card.getDescription());
        desc.setFont(FontLoader.inter(10));
        desc.setTextFill(Color.web("#6B5030"));
        desc.setWrapText(true);
        desc.setPadding(new Insets(2, 10, 6, 10));
        desc.setMaxWidth(170);
        desc.setAlignment(Pos.CENTER);
        VBox.setVgrow(desc, Priority.ALWAYS);

        // Status badge
        Label badge = new Label(getCardBadge(card, playable));
        badge.setFont(FontLoader.pixel(9));
        badge.setTextFill(Color.web("#8B6914"));
        badge.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-border-color: transparent;"
        );
        badge.setPadding(new Insets(6, 8, 8, 8));

        tile.getChildren().addAll(imagePane, name, desc, badge);

        // Hover + selection logic
        tile.setOnMouseEntered(e -> {
            if (selectedCard != card) tile.setStyle(buildCardStyle(card, true));
        });
        tile.setOnMouseExited(e -> {
            if (selectedCard != card) tile.setStyle(buildCardStyle(card, false));
        });
        tile.setOnMouseClicked(e -> selectCard(card, tile));

        // Stagger entrance animation
        tile.setOpacity(0);
        tile.setTranslateY(20);
        PauseTransition delay = new PauseTransition(Duration.millis(60 * index));
        delay.setOnFinished(ev -> {
            FadeTransition ft = new FadeTransition(Duration.millis(200), tile);
            ft.setToValue(1); ft.play();
            TranslateTransition tt = new TranslateTransition(Duration.millis(200), tile);
            tt.setToY(0); tt.play();
        });
        delay.play();

        return tile;
    }

    // ── Footer (buttons) ──────────────────────────────────────────────────────

    private HBox buildFooter() {
        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(16, 24, 20, 24));
        footer.setStyle("-fx-background-color: #FDFAF0; -fx-background-radius: 0 0 13 13;");

        BananaButton buyBtn = new BananaButton("Buy Card from Bank");
        buyBtn.setPrefWidth(240);
        buyBtn.setOnAction(e -> {
            hide();
            if (onBuyCard != null) onBuyCard.run();
        });

        // Spacer
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        BananaButton cancelBtn = new BananaButton("Cancel", BananaButton.Variant.SECONDARY);
        cancelBtn.setPrefWidth(140);
        cancelBtn.setOnAction(e -> { hide(); if (onCancel != null) onCancel.run(); });

        BananaButton playBtn = new BananaButton("Play Card");
        playBtn.setPrefWidth(160);
        playBtn.setDisable(true);
        playBtn.setOnAction(e -> {
            if (selectedCard != null) {
                hide();
                if (onPlayCard != null) onPlayCard.onPlay(selectedCard);
            }
        });

        // Simpan referensi untuk update saat kartu dipilih
        playBtn.setUserData("playBtn");
        footer.setUserData(playBtn);

        footer.getChildren().addAll(buyBtn, spacer, cancelBtn, playBtn);
        return footer;
    }

    // ── Selection Logic ───────────────────────────────────────────────────────

    private void selectCard(ExperimentCard card, VBox tile) {
        // Deselect semua tile dulu
        VBox cardArea = (VBox) tile.getParent().getParent().getParent().getParent();
        // Reset semua tile via parent scroll
        Node scrollNode = tile.getParent().getParent();
        if (scrollNode instanceof ScrollPane scroll) {
            HBox row = (HBox) scroll.getContent();
            for (Node n : row.getChildren()) {
                if (n instanceof VBox t) {
                    Object data = t.getUserData();
                    ExperimentCard c = (ExperimentCard) data;
                    if (c != null) t.setStyle(buildCardStyle(c, false));
                }
            }
        }

        // Toggle selection
        if (selectedCard == card) {
            selectedCard = null;
            tile.setStyle(buildCardStyle(card, false));
        } else {
            selectedCard = card;
            tile.setUserData(card);
            tile.setStyle(buildCardStyle(card, true) +
                "-fx-border-color: #FFD966; -fx-border-width: 3; -fx-border-radius: 12;");
        }
        tile.setUserData(card); // pastikan data tersimpan

        // Update tombol Play Card
        updatePlayButton();
    }

    private void updatePlayButton() {
        // Cari footer → play button
        if (overlayPane == null) return;
        StackPane overlay = overlayPane;
        VBox dialog = (VBox) overlay.getChildren().get(0);
        HBox footer = (HBox) dialog.getChildren().get(2);
        BananaButton playBtn = (BananaButton) footer.getUserData();
        if (playBtn == null) return;

        boolean canPlay = selectedCard != null && cardManager.canPlayCard(player, selectedCard);
        playBtn.setDisable(!canPlay);
        playBtn.setText(canPlay ? "PLAY CARD" : (selectedCard != null ? "CAN'T PLAY" : "PLAY CARD"));
    }

    // ── Styling Helpers ───────────────────────────────────────────────────────

    private String buildCardStyle(ExperimentCard card, boolean hovered) {
        String bg = getCardBgColor(card);
        String border = hovered ? "#FFD966" : "#D4B87A";
        String shadow = hovered
            ? "-fx-effect: dropshadow(gaussian, rgba(255,200,50,0.6), 14, 0, 0, 4);"
            : "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 8, 0, 0, 3);";
        return "-fx-background-color: " + bg + ";" +
               "-fx-background-radius: 12;" +
               "-fx-border-color: " + border + ";" +
               "-fx-border-width: 2;" +
               "-fx-border-radius: 12;" +
               shadow;
    }

    private String getCardBgColor(ExperimentCard card) {
        if (card instanceof KnightCard)       return "#EDE8FF";
        if (card instanceof VictoryPointCard) return "#FFF8DC";
        if (card instanceof RoadBuildingCard) return "#F5E8D8";
        if (card instanceof MonopolyCard)     return "#E8F0F8";
        return "#F5F0E8";
    }

    private String buildCardImageBg(ExperimentCard card) {
        String color = getCardBgColor(card);
        return "-fx-background-color: " + color + "; -fx-background-radius: 10 10 0 0;";
    }

    private String getCardBadge(ExperimentCard card, boolean playable) {
        if (card instanceof VictoryPointCard) return "PASIF";
        return playable ? "PLAYABLE" : "TIDAK BISA DIMAINKAN";
    }

    // ── Image Helpers ─────────────────────────────────────────────────────────

    private Node loadCardImage(ExperimentCard card, double size) {
        String path = getCardImagePath(card);
        return loadIcon(path, size);
    }

    private String getCardImagePath(ExperimentCard card) {
        if (card instanceof KnightCard)       return "/assets/cards/KnightCard.png";
        if (card instanceof VictoryPointCard) return "/assets/cards/SecretVP.png";
        if (card instanceof RoadBuildingCard) return "/assets/cards/QuickBuild.png";
        if (card instanceof MonopolyCard)     return "/assets/cards/Monopoly.png";
        return "/assets/icons/others/CardIcon.png";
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
        } catch (Exception ignored) {}
        // Fallback emoji label
        Label fallback = new Label("🃏");
        fallback.setStyle("-fx-font-size: " + size * 0.8 + ";");
        return fallback;
    }

    // ── Entrance / Exit Animations ────────────────────────────────────────────

    private void animateIn(StackPane overlay) {
        overlay.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(180), overlay);
        ft.setToValue(1); ft.play();

        VBox dialog = (VBox) overlay.getChildren().get(0);
        dialog.setScaleX(0.92); dialog.setScaleY(0.92);
        ScaleTransition st = new ScaleTransition(Duration.millis(200), dialog);
        st.setToX(1); st.setToY(1);
        st.setInterpolator(Interpolator.SPLINE(0.34, 1.0, 0.64, 1.0));
        st.play();
    }

    private void animateOut(StackPane overlay, Runnable after) {
        FadeTransition ft = new FadeTransition(Duration.millis(140), overlay);
        ft.setToValue(0);
        ft.setOnFinished(e -> { if (after != null) after.run(); });
        ft.play();
    }
}
