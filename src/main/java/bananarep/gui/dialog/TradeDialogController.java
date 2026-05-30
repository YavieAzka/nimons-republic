package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.components.BananaButton;
import bananarep.gui.theme.BananaTheme;
import bananarep.interfaces.Player;
import bananarep.infra.GameFacade;
import bananarep.model.board.ResourceType;
import bananarep.model.player.PlayerColor;
import bananarep.command.TradeCommand;
import bananarep.infra.GameEvent;
import bananarep.gui.utils.AnimationUtils;
import bananarep.gui.utils.ImageUtils;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class TradeDialogController {

    private final Pane overlayHost;
    private final GameFacade facade;
    private final Player offeringPlayer;
    private final Runnable onComplete;

    private final Map<ResourceType, Integer> offerMap = new EnumMap<>(ResourceType.class);
    private final Map<ResourceType, Integer> requestMap = new EnumMap<>(ResourceType.class);

    private Player selectedTargetPlayer;
    private StackPane overlayPane;
    private VBox playerListContainer;
    private BananaButton submitBtn;

    private Label domesticTab;
    private Label maritimeTab;
    private boolean isDomesticTab = true;
    private VBox bodyContainer;

    public TradeDialogController(Pane overlayHost, GameFacade facade, Player offeringPlayer, Runnable onComplete) {
        this.overlayHost = overlayHost;
        this.facade = facade;
        this.offeringPlayer = offeringPlayer;
        this.onComplete = onComplete;

        for (ResourceType r : ResourceType.values()) {
            offerMap.put(r, 0);
            requestMap.put(r, 0);
        }

        // Find default selected target player (first other player)
        List<Player> others = getOtherPlayers();
        if (!others.isEmpty()) {
            selectedTargetPlayer = others.get(0);
        }
    }

    public void show() {
        overlayPane = buildOverlay();
        overlayHost.getChildren().add(overlayPane);
        AnimationUtils.animateInFromTop(overlayPane);
    }

    public void hide() {
        if (overlayPane != null) {
            AnimationUtils.animateOut(overlayPane, () -> overlayHost.getChildren().remove(overlayPane));
        }
    }

    private StackPane buildOverlay() {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.60);");

        VBox dialog = new VBox(0);
        dialog.setMaxWidth(780);
        dialog.setMaxHeight(Region.USE_PREF_SIZE);
        DialogUtils.applyDialogStyle(dialog);

        bodyContainer = new VBox();
        bodyContainer.setAlignment(Pos.CENTER);

        dialog.getChildren().addAll(buildHeader(), buildTabs(), bodyContainer, buildFooter());

        switchTab(true);

        StackPane.setAlignment(dialog, Pos.CENTER);
        overlay.getChildren().add(dialog);
        return overlay;
    }

    private HBox buildHeader() {
        Node icon = ImageUtils.loadIcon(getClass(), "/assets/icons/others/TradeIcon.png", 38, "⇄");
        return DialogUtils.buildHeader(icon, "Trade Resources");
    }

    private HBox buildTabs() {
        HBox tabHeader = new HBox(20);
        tabHeader.setPadding(new Insets(10, 24, 10, 24));
        tabHeader.setStyle("-fx-background-color: #FEF0A9; -fx-background-radius: 0;");

        domesticTab = new Label("Domestic Trade");
        domesticTab.setFont(FontLoader.pixelBold(14));
        domesticTab.setOnMouseClicked(e -> switchTab(true));

        maritimeTab = new Label("Maritime Trade");
        maritimeTab.setFont(FontLoader.pixelBold(14));
        maritimeTab.setOnMouseClicked(e -> switchTab(false));

        tabHeader.getChildren().addAll(domesticTab, maritimeTab);
        return tabHeader;
    }

    private void switchTab(boolean domestic) {
        this.isDomesticTab = domestic;
        bodyContainer.getChildren().clear();

        if (domestic) {
            domesticTab.setTextFill(Color.web(BananaTheme.BROWN_HEX));
            domesticTab.setOpacity(1.0);
            domesticTab.setStyle("-fx-border-color: transparent transparent " + BananaTheme.BROWN_HEX + " transparent; -fx-border-width: 0 0 3 0; -fx-padding: 0 0 2 0; -fx-cursor: hand;");

            maritimeTab.setTextFill(Color.web("#9A8060"));
            maritimeTab.setOpacity(0.65);
            maritimeTab.setStyle("-fx-padding: 0 0 2 0; -fx-cursor: hand;");

            bodyContainer.getChildren().add(buildDomesticBody());
        } else {
            maritimeTab.setTextFill(Color.web(BananaTheme.BROWN_HEX));
            maritimeTab.setOpacity(1.0);
            maritimeTab.setStyle("-fx-border-color: transparent transparent " + BananaTheme.BROWN_HEX + " transparent; -fx-border-width: 0 0 3 0; -fx-padding: 0 0 2 0; -fx-cursor: hand;");

            domesticTab.setTextFill(Color.web("#9A8060"));
            domesticTab.setOpacity(0.65);
            domesticTab.setStyle("-fx-padding: 0 0 2 0; -fx-cursor: hand;");

            VBox emptyMaritime = new VBox();
            emptyMaritime.setPadding(new Insets(40, 24, 40, 24));
            emptyMaritime.setMinHeight(250);
            emptyMaritime.setAlignment(Pos.CENTER);

            Label placeholder = new Label("Maritime Trade (nanti ya wok)");
            placeholder.setFont(FontLoader.pixelBold(14));
            placeholder.setTextFill(Color.web("#9A8060"));
            placeholder.setOpacity(0.5);
            emptyMaritime.getChildren().add(placeholder);

            bodyContainer.getChildren().add(emptyMaritime);
        }

        refreshSubmitButton();
    }

    private VBox buildDomesticBody() {
        VBox body = new VBox(14);
        body.setPadding(new Insets(16, 24, 12, 24));
        body.setAlignment(Pos.CENTER_LEFT);

        // GIVE section
        Label giveLabel = new Label("I WANT TO GIVE");
        giveLabel.setFont(FontLoader.pixelBold(12));
        giveLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        HBox giveRow = new HBox(10);
        giveRow.setAlignment(Pos.CENTER);
        for (ResourceType type : ResourceType.values()) {
            giveRow.getChildren().add(buildResourceTile(type, true));
        }

        // RECEIVE section
        Label receiveLabel = new Label("I WANT TO RECEIVE");
        receiveLabel.setFont(FontLoader.pixelBold(12));
        receiveLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        HBox receiveRow = new HBox(10);
        receiveRow.setAlignment(Pos.CENTER);
        for (ResourceType type : ResourceType.values()) {
            receiveRow.getChildren().add(buildResourceTile(type, false));
        }

        // OFFER TO section
        Label offerLabel = new Label("OFFER TO");
        offerLabel.setFont(FontLoader.pixelBold(12));
        offerLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        playerListContainer = new VBox(0);
        refreshPlayerList();

        body.getChildren().addAll(
            giveLabel, giveRow,
            receiveLabel, receiveRow,
            offerLabel, playerListContainer
        );
        return body;
    }

    private VBox buildResourceTile(ResourceType type, boolean isGive) {
        VBox tile = new VBox(6);
        tile.setAlignment(Pos.TOP_CENTER);
        tile.setMinWidth(130);
        tile.setMaxWidth(130);
        tile.setPadding(new Insets(8, 6, 8, 6));
        tile.setStyle(
                "-fx-background-color: " + BananaTheme.GOLD_HEX + ";" +
                "-fx-background-radius: 10;" +
                "-fx-border-color: #C8A830;" +
                "-fx-border-width: 2;" +
                "-fx-border-radius: 10;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.10), 4, 0, 0, 1);");

        Node icon = loadResourceIcon(type, 40);
        StackPane iconBox = new StackPane(icon);
        iconBox.setMinHeight(46);
        iconBox.setPrefHeight(46);
        iconBox.setMaxHeight(46);
        iconBox.setAlignment(Pos.CENTER);

        String capitalized = type.name().charAt(0) + type.name().substring(1).toLowerCase();
        if (type == ResourceType.ORE) {
            capitalized = "Rock";
        }
        Label name = new Label(capitalized);
        name.setFont(FontLoader.pixelBold(11));
        name.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        name.setMinHeight(16);
        name.setPrefHeight(16);
        name.setMaxHeight(16);
        name.setAlignment(Pos.CENTER);

        HBox stepper = buildStepper(type, isGive);

        tile.getChildren().addAll(iconBox, name, stepper);
        return tile;
    }

    private HBox buildStepper(ResourceType type, boolean isGive) {
        HBox stepper = new HBox(6);
        stepper.setAlignment(Pos.CENTER);

        Label minus = new Label("−");
        minus.setFont(FontLoader.pixel(14));
        minus.setTextFill(Color.WHITE);
        minus.setAlignment(Pos.CENTER);

        Label countLabel = new Label("0x");
        countLabel.setFont(FontLoader.interBold(12));
        countLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        countLabel.setMinWidth(26);
        countLabel.setAlignment(Pos.CENTER);

        Label plus = new Label("+");
        plus.setFont(FontLoader.pixel(14));
        plus.setTextFill(Color.WHITE);
        plus.setAlignment(Pos.CENTER);

        updateStepperStyle(minus, plus, type, isGive);

        minus.setOnMouseClicked(e -> {
            Map<ResourceType, Integer> targetMap = isGive ? offerMap : requestMap;
            int current = targetMap.get(type);
            if (current > 0) {
                targetMap.put(type, current - 1);
                countLabel.setText(targetMap.get(type) + "x");
                updateStepperStyle(minus, plus, type, isGive);
                refreshSubmitButton();
                refreshPlayerList();
            }
        });

        plus.setOnMouseClicked(e -> {
            Map<ResourceType, Integer> targetMap = isGive ? offerMap : requestMap;
            int current = targetMap.get(type);
            int maxLimit = isGive ? offeringPlayer.getResourceCount(type) : 99;
            if (current < maxLimit) {
                targetMap.put(type, current + 1);
                countLabel.setText(targetMap.get(type) + "x");
                updateStepperStyle(minus, plus, type, isGive);
                refreshSubmitButton();
                refreshPlayerList();
            }
        });

        stepper.getChildren().addAll(minus, countLabel, plus);
        return stepper;
    }

    private void updateStepperStyle(Label minus, Label plus, ResourceType type, boolean isGive) {
        Map<ResourceType, Integer> targetMap = isGive ? offerMap : requestMap;
        int current = targetMap.get(type);
        int maxLimit = isGive ? offeringPlayer.getResourceCount(type) : 99;

        boolean canMinus = current > 0;
        boolean canPlus = current < maxLimit;

        minus.setStyle(
            "-fx-background-color: " + (canMinus ? BananaTheme.GOLD_DARK_HEX : "rgba(0,0,0,0.15)") + ";" +
            "-fx-background-radius: 12;" +
            "-fx-min-width: 22;" +
            "-fx-min-height: 22;" +
            "-fx-max-width: 22;" +
            "-fx-max-height: 22;" +
            "-fx-alignment: center;" +
            "-fx-cursor: " + (canMinus ? "hand" : "default") + ";" +
            "-fx-opacity: " + (canMinus ? "1.0" : "0.5") + ";"
        );

        plus.setStyle(
            "-fx-background-color: " + (canPlus ? BananaTheme.GOLD_DARK_HEX : "rgba(0,0,0,0.15)") + ";" +
            "-fx-background-radius: 12;" +
            "-fx-min-width: 22;" +
            "-fx-min-height: 22;" +
            "-fx-max-width: 22;" +
            "-fx-max-height: 22;" +
            "-fx-alignment: center;" +
            "-fx-cursor: " + (canPlus ? "hand" : "default") + ";" +
            "-fx-opacity: " + (canPlus ? "1.0" : "0.5") + ";"
        );
    }

    private void refreshPlayerList() {
        playerListContainer.getChildren().clear();
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);

        List<Player> others = getOtherPlayers();
        for (Player p : others) {
            boolean isEligible = facade.getTradeManager().canAcceptTrade(p, requestMap);
            row.getChildren().add(buildPlayerTile(p, isEligible));
        }

        playerListContainer.getChildren().add(row);
    }

    private VBox buildPlayerTile(Player p, boolean isEligible) {
        VBox tile = new VBox(6);
        tile.setAlignment(Pos.CENTER);
        tile.setPadding(new Insets(8, 12, 8, 12));
        tile.setMinWidth(110);
        tile.setMaxWidth(110);

        boolean isSelected = p.equals(selectedTargetPlayer);

        String borderCol = isSelected ? getPlayerHexColor(p.getColor()) : "#C8A830";
        String borderW = isSelected ? "3" : "1.5";
        String bgCol = isSelected ? getPlayerRgbaColor(p.getColor()) : "transparent";

        tile.setStyle(
            "-fx-background-color: " + bgCol + ";" +
            "-fx-background-radius: 8;" +
            "-fx-border-color: " + borderCol + ";" +
            "-fx-border-width: " + borderW + ";" +
            "-fx-border-radius: 8;" +
            "-fx-opacity: " + (isEligible ? "1.0" : "0.5") + ";" +
            "-fx-cursor: " + (isEligible ? "hand" : "default") + ";"
        );

        String colorName = p.getColor().name();
        String minionPath = switch (colorName) {
            case "RED" -> "/assets/minions/RedMinion.png";
            case "BLUE" -> "/assets/minions/BlueMinion.png";
            case "GREEN" -> "/assets/minions/GreenMinion.png";
            case "YELLOW" -> "/assets/minions/YellowMinion.png";
            default -> "/assets/minions/YellowMinion.png";
        };
        Node avatar = ImageUtils.loadIcon(getClass(), minionPath, 48, "👤");

        Label name = new Label(p.getName());
        name.setFont(FontLoader.pixelBold(10));
        name.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        if (isSelected) {
            name.setStyle("-fx-border-color: transparent transparent " + getPlayerHexColor(p.getColor()) + " transparent; -fx-border-width: 0 0 1.5 0;");
        }

        if (isEligible) {
            tile.setOnMouseClicked(e -> {
                selectedTargetPlayer = p;
                refreshPlayerList();
                refreshSubmitButton();
            });
        } else {
            if (isSelected) {
                selectedTargetPlayer = null;
                Platform.runLater(this::refreshSubmitButton);
            }
        }

        tile.getChildren().addAll(avatar, name);
        return tile;
    }

    private HBox buildFooter() {
        HBox footer = new HBox(16);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(12, 24, 16, 24));

        BananaButton cancelBtn = new BananaButton("CANCEL");
        cancelBtn.setPrefWidth(140);
        cancelBtn.setColors(BananaTheme.CREAM_HEX, BananaTheme.CREAM_HEX, BananaTheme.BROWN_HEX);
        cancelBtn.setOnAction(e -> hide());

        submitBtn = new BananaButton("SUBMIT OFFER");
        submitBtn.setPrefWidth(160);
        submitBtn.setColors(BananaTheme.GOLD_HEX, BananaTheme.GOLD_HEX, BananaTheme.BROWN_HEX);
        submitBtn.setOnAction(e -> handleSubmit());

        footer.getChildren().addAll(cancelBtn, submitBtn);
        refreshSubmitButton();
        return footer;
    }

    private void handleSubmit() {
        if (selectedTargetPlayer == null) return;
        try {
            TradeCommand tradeCmd = new TradeCommand(
                facade.getTradeManager(),
                offeringPlayer,
                selectedTargetPlayer,
                offerMap,
                requestMap
            );
            tradeCmd.executeCmd();

            facade.getEventBus().publish(new GameEvent(
                GameEvent.EventType.TRADE_ACCEPTED,
                offeringPlayer.getName(),
                null
            ));

            hide();
            if (onComplete != null) {
                onComplete.run();
            }
        } catch (Exception ex) {
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
            alert.initOwner(overlayPane.getScene().getWindow());
            alert.setTitle("Trade Error");
            alert.setHeaderText(null);
            alert.setContentText(ex.getMessage());
            alert.showAndWait();
        }
    }

    private void refreshSubmitButton() {
        if (submitBtn == null) return;

        if (!isDomesticTab) {
            submitBtn.setDisable(true);
            return;
        }

        boolean targetSelected = (selectedTargetPlayer != null);
        boolean hasOffer = offerMap.values().stream().anyMatch(v -> v > 0);
        boolean hasRequest = requestMap.values().stream().anyMatch(v -> v > 0);

        boolean valid = targetSelected && hasOffer && hasRequest;

        if (valid) {
            for (ResourceType r : ResourceType.values()) {
                if (offerMap.getOrDefault(r, 0) > 0 && requestMap.getOrDefault(r, 0) > 0) {
                    valid = false;
                    break;
                }
            }
        }

        submitBtn.setDisable(!valid);
    }

    private List<Player> getOtherPlayers() {
        return facade.getAllPlayers().stream()
                .filter(p -> !p.equals(offeringPlayer))
                .toList();
    }

    private String getPlayerHexColor(PlayerColor color) {
        if (color == null) return "#C8A830";
        return switch (color) {
            case RED -> "#E25C3A";
            case BLUE -> "#4A8FD4";
            case GREEN -> "#4AAA4A";
            case YELLOW -> "#D4A020";
            case PURPLE -> "#9B59B6";
            case ORANGE -> "#E67E22";
        };
    }

    private String getPlayerRgbaColor(PlayerColor color) {
        if (color == null) return "transparent";
        return switch (color) {
            case RED -> "rgba(226, 92, 58, 0.22)";
            case BLUE -> "rgba(74, 143, 212, 0.22)";
            case GREEN -> "rgba(74, 170, 74, 0.22)";
            case YELLOW -> "rgba(212, 160, 32, 0.22)";
            case PURPLE -> "rgba(155, 89, 182, 0.22)";
            case ORANGE -> "rgba(230, 126, 34, 0.22)";
        };
    }

    private Node loadResourceIcon(ResourceType type, double size) {
        String path = switch (type) {
            case WOOD -> "/assets/icons/resources/Wood.png";
            case BRICK -> "/assets/icons/resources/Brick.png";
            case WHEAT -> "/assets/icons/resources/Wheat.png";
            case ORE -> "/assets/icons/resources/Rock.png";
            case BANANA -> "/assets/icons/resources/Banana.png";
        };
        return ImageUtils.loadIcon(getClass(), path, size);
    }
}
