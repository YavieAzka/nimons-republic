package bananarep.gui.dialog;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.components.BananaButton;
import bananarep.gui.theme.BananaTheme;
import bananarep.gui.utils.AnimationUtils;
import bananarep.gui.utils.ImageUtils;
import bananarep.infra.GameFacade;
import bananarep.interfaces.Player;
import bananarep.model.board.ResourceType;
import bananarep.model.player.PlayerColor;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

public class TradeDialogController {

    private static TradeDialogController activeInstance = null;
    private boolean isCounterOffer = false;
    private Runnable onClose;
    private Runnable onRejectCallback;

    public void setOnRejectCallback(Runnable onRejectCallback) {
        this.onRejectCallback = onRejectCallback;
    }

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

    // State fields for Maritime Trade
    private int selectedRatio = 4;
    private boolean selectedHarborIsSpecific = false;
    private ResourceType selectedHarborResourceType = null;
    private ResourceType selectedGiveResource = null;
    private ResourceType selectedReceiveResource = null;
    private VBox harborCardsListContainer;
    private HBox receiveResourceRowContainer;
    private VBox giveSectionBox;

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

    public TradeDialogController(Pane overlayHost, GameFacade facade, Player offeringPlayer, Player selectedTargetPlayer, Map<ResourceType, Integer> initialOfferMap, Map<ResourceType, Integer> initialRequestMap, Runnable onComplete) {
        this.overlayHost = overlayHost;
        this.facade = facade;
        this.offeringPlayer = offeringPlayer;
        this.selectedTargetPlayer = selectedTargetPlayer;
        this.onComplete = onComplete;
        this.isCounterOffer = true;

        for (ResourceType r : ResourceType.values()) {
            offerMap.put(r, initialOfferMap.getOrDefault(r, 0));
            requestMap.put(r, initialRequestMap.getOrDefault(r, 0));
        }
    }

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    public void show() {
        if (activeInstance != null) {
            return;
        }
        activeInstance = this;
        try {
            overlayPane = buildOverlay();
            overlayHost.getChildren().add(overlayPane);
            AnimationUtils.animateInFromTop(overlayPane);
        } catch (Exception e) {
            activeInstance = null;
            e.printStackTrace();
            throw e;
        }
    }

    public void hide() {
        if (activeInstance == this) {
            activeInstance = null;
        }
        if (overlayPane != null) {
            AnimationUtils.animateOut(overlayPane, () -> {
                overlayHost.getChildren().remove(overlayPane);
                if (onClose != null) {
                    onClose.run();
                }
            });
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

        if (isCounterOffer) {
            domesticTab = new Label("Counter-Offer");
            domesticTab.setFont(FontLoader.pixelBold(14));
            domesticTab.setTextFill(Color.web(BananaTheme.BROWN_HEX));
            domesticTab.setStyle("-fx-border-color: transparent transparent " + BananaTheme.BROWN_HEX
                    + " transparent; -fx-border-width: 0 0 3 0; -fx-padding: 0 0 2 0;");
            tabHeader.getChildren().add(domesticTab);
        } else {
            domesticTab = new Label("Domestic Trade");
            domesticTab.setFont(FontLoader.pixelBold(14));
            domesticTab.setOnMouseClicked(e -> switchTab(true));

            maritimeTab = new Label("Maritime Trade");
            maritimeTab.setFont(FontLoader.pixelBold(14));
            maritimeTab.setOnMouseClicked(e -> switchTab(false));

            tabHeader.getChildren().addAll(domesticTab, maritimeTab);
        }
        return tabHeader;
    }

    private void switchTab(boolean domestic) {
        this.isDomesticTab = domestic;
        bodyContainer.getChildren().clear();

        if (domestic) {
            if (domesticTab != null) {
                domesticTab.setTextFill(Color.web(BananaTheme.BROWN_HEX));
                domesticTab.setOpacity(1.0);
                domesticTab.setStyle("-fx-border-color: transparent transparent " + BananaTheme.BROWN_HEX
                        + " transparent; -fx-border-width: 0 0 3 0; -fx-padding: 0 0 2 0; -fx-cursor: hand;");
            }

            if (maritimeTab != null) {
                maritimeTab.setTextFill(Color.web("#9A8060"));
                maritimeTab.setOpacity(0.65);
                maritimeTab.setStyle("-fx-padding: 0 0 2 0; -fx-cursor: hand;");
            }

            bodyContainer.getChildren().add(buildDomesticBody());
        } else {
            if (maritimeTab != null) {
                maritimeTab.setTextFill(Color.web(BananaTheme.BROWN_HEX));
                maritimeTab.setOpacity(1.0);
                maritimeTab.setStyle("-fx-border-color: transparent transparent " + BananaTheme.BROWN_HEX
                        + " transparent; -fx-border-width: 0 0 3 0; -fx-padding: 0 0 2 0; -fx-cursor: hand;");
            }

            if (domesticTab != null) {
                domesticTab.setTextFill(Color.web("#9A8060"));
                domesticTab.setOpacity(0.65);
                domesticTab.setStyle("-fx-padding: 0 0 2 0; -fx-cursor: hand;");
            }

            bodyContainer.getChildren().add(buildMaritimeBody());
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
                offerLabel, playerListContainer);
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

        Map<ResourceType, Integer> targetMap = isGive ? offerMap : requestMap;
        int val = targetMap.getOrDefault(type, 0);
        Label countLabel = new Label(val + "x");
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
                        "-fx-opacity: " + (canMinus ? "1.0" : "0.5") + ";");

        plus.setStyle(
                "-fx-background-color: " + (canPlus ? BananaTheme.GOLD_DARK_HEX : "rgba(0,0,0,0.15)") + ";" +
                        "-fx-background-radius: 12;" +
                        "-fx-min-width: 22;" +
                        "-fx-min-height: 22;" +
                        "-fx-max-width: 22;" +
                        "-fx-max-height: 22;" +
                        "-fx-alignment: center;" +
                        "-fx-cursor: " + (canPlus ? "hand" : "default") + ";" +
                        "-fx-opacity: " + (canPlus ? "1.0" : "0.5") + ";");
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
                        "-fx-cursor: " + (isEligible ? "hand" : "default") + ";");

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
            name.setStyle("-fx-border-color: transparent transparent " + getPlayerHexColor(p.getColor())
                    + " transparent; -fx-border-width: 0 0 1.5 0;");
        }

        if (isEligible) {
            tile.setOnMouseClicked(e -> {
                selectedTargetPlayer = p;
                refreshPlayerList();
                refreshSubmitButton();
            });
        } else {
            if (isSelected && !isCounterOffer) {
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

        BananaButton cancelBtn = new BananaButton(isCounterOffer ? "REJECT" : "CANCEL");
        cancelBtn.setPrefWidth(140);
        if (isCounterOffer) {
            cancelBtn.setColors("#A85A32", "#BC6B42", "#FFFFFF");
            cancelBtn.setBorderColor("#5C3018");
        } else {
            cancelBtn.setColors(BananaTheme.CREAM_HEX, BananaTheme.CREAM_HEX, BananaTheme.BROWN_HEX);
        }
        cancelBtn.setOnAction(e -> {
            hide();
            if (isCounterOffer && onRejectCallback != null) {
                onRejectCallback.run();
            }
        });

        submitBtn = new BananaButton("SUBMIT OFFER");
        submitBtn.setPrefWidth(160);
        submitBtn.setColors(BananaTheme.GOLD_HEX, BananaTheme.GOLD_HEX, BananaTheme.BROWN_HEX);
        submitBtn.setOnAction(e -> handleSubmit());

        footer.getChildren().addAll(cancelBtn, submitBtn);
        refreshSubmitButton();
        return footer;
    }

    private void handleSubmit() {
        try {
            if (isDomesticTab) {
                if (selectedTargetPlayer == null)
                    return;

                hide();

                // State 1: Initiate multi-stage player-to-player trade flow
                TradeFlowCoordinator coordinator = new TradeFlowCoordinator(overlayHost, facade, onComplete);
                coordinator.startTradeFlow(offeringPlayer, selectedTargetPlayer, offerMap, requestMap);
            } else {
                if (selectedGiveResource == null || selectedReceiveResource == null)
                    return;
                int giveAmount = selectedRatio;
                
                hide();
                
                boolean success = facade.maritimeTrade(
                        offeringPlayer,
                        selectedGiveResource,
                        giveAmount,
                        selectedReceiveResource,
                        1);

                if (success) {
                    new TradeResultNotification(
                            overlayHost,
                            "Trade Successful!",
                            "Traded " + giveAmount + " " + selectedGiveResource.name() + " for 1 " + selectedReceiveResource.name() + ".",
                            onComplete
                    ).show();
                } else {
                    new TradeResultNotification(
                            overlayHost,
                            "Trade Failed!",
                            "An error occurred executing the transaction.",
                            onComplete
                    ).show();
                }
            }
        } catch (Exception ex) {
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.ERROR);
            alert.initOwner(overlayPane.getScene().getWindow());
            alert.setTitle("Trade Error");
            alert.setHeaderText(null);
            alert.setContentText(ex.getMessage());
            alert.showAndWait();
        }
    }

    private void refreshSubmitButton() {
        if (submitBtn == null)
            return;

        if (!isDomesticTab) {
            boolean valid = selectedGiveResource != null
                    && selectedReceiveResource != null
                    && selectedGiveResource != selectedReceiveResource
                    && offeringPlayer.getResourceCount(selectedGiveResource) >= selectedRatio;
            submitBtn.setDisable(!valid);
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
        if (isCounterOffer) {
            return selectedTargetPlayer != null ? List.of(selectedTargetPlayer) : List.of();
        }
        return facade.getAllPlayers().stream()
                .filter(p -> !p.equals(offeringPlayer))
                .toList();
    }

    private String getPlayerHexColor(PlayerColor color) {
        if (color == null)
            return "#C8A830";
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
        if (color == null)
            return "transparent";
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

    // ── Maritime Trade Helpers & Components ─────────────────────────────────

    private static class HarborOption {
        final String name;
        final int ratio;
        final boolean isSpecific;
        final ResourceType resourceType;
        final String iconPath;

        HarborOption(String name, int ratio, boolean isSpecific, ResourceType resourceType, String iconPath) {
            this.name = name;
            this.ratio = ratio;
            this.isSpecific = isSpecific;
            this.resourceType = resourceType;
            this.iconPath = iconPath;
        }
    }

    private boolean hasHarbor(int ratio, ResourceType resourceType) {
        if (facade.getBoard() == null) {
            return false;
        }
        for (bananarep.model.board.Intersection intersection : facade.getBoard().getAllIntersections()) {
            bananarep.model.player.Building building = intersection.getBuilding();
            if (building == null || !building.getOwner().equals(offeringPlayer))
                continue;

            List<bananarep.model.board.Harbor> harbors = facade.getBoard().getHarborsAtIntersection(intersection);
            for (bananarep.model.board.Harbor harbor : harbors) {
                if (harbor.getTradeRatio() == ratio) {
                    if (ratio == 3) {
                        return true;
                    }
                    if (ratio == 2 && harbor.getResourceType() == resourceType) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private VBox buildMaritimeBody() {
        VBox body = new VBox(12);
        body.setPadding(new Insets(12, 24, 12, 24));
        body.setAlignment(Pos.CENTER_LEFT);

        Label pickLabel = new Label("PICK A HARBOUR TRADE");
        pickLabel.setFont(FontLoader.pixelBold(12));
        pickLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        harborCardsListContainer = new VBox(8);
        ScrollPane scrollPane = new ScrollPane(harborCardsListContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(180);
        scrollPane.setMaxHeight(180);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-padding: 0;");
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        giveSectionBox = new VBox(6);
        giveSectionBox.setAlignment(Pos.CENTER_LEFT);

        Label receiveLabel = new Label("I WANT TO RECEIVE");
        receiveLabel.setFont(FontLoader.pixelBold(12));
        receiveLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        receiveResourceRowContainer = new HBox(8);
        receiveResourceRowContainer.setAlignment(Pos.CENTER_LEFT);

        body.getChildren().addAll(
                pickLabel, scrollPane,
                giveSectionBox,
                receiveLabel, receiveResourceRowContainer);

        // Find default unlocked trade option (first usable option)
        List<HarborOption> options = List.of(
                new HarborOption("Bank Trade", 4, false, null, "/assets/buildings/bank/Bank.png"),
                new HarborOption("Wood Port", 2, true, ResourceType.WOOD, "/assets/icons/resources/Wood.png"),
                new HarborOption("Brick Port", 2, true, ResourceType.BRICK, "/assets/icons/resources/Brick.png"),
                new HarborOption("Wheat Port", 2, true, ResourceType.WHEAT, "/assets/icons/resources/Wheat.png"),
                new HarborOption("Rock Port", 2, true, ResourceType.ORE, "/assets/icons/resources/Rock.png"),
                new HarborOption("Banana Port", 2, true, ResourceType.BANANA, "/assets/icons/resources/Banana.png"),
                new HarborOption("General Port", 3, false, null, "/assets/icons/others/GeneralIcon.png"));

        for (HarborOption opt : options) {
            boolean isUnlocked = (opt.ratio == 4) || hasHarbor(opt.ratio, opt.resourceType);
            boolean hasEnoughResource;
            if (opt.isSpecific) {
                hasEnoughResource = offeringPlayer.getResourceCount(opt.resourceType) >= opt.ratio;
            } else {
                hasEnoughResource = List.of(ResourceType.values()).stream()
                        .anyMatch(r -> offeringPlayer.getResourceCount(r) >= opt.ratio);
            }
            if (isUnlocked && hasEnoughResource) {
                selectedRatio = opt.ratio;
                selectedHarborIsSpecific = opt.isSpecific;
                selectedHarborResourceType = opt.resourceType;
                if (opt.isSpecific) {
                    selectedGiveResource = opt.resourceType;
                }
                break;
            }
        }

        refreshMaritimeUI();
        return body;
    }

    private void refreshMaritimeUI() {
        if (harborCardsListContainer == null)
            return;
        harborCardsListContainer.getChildren().clear();

        List<HarborOption> options = List.of(
                new HarborOption("Bank Trade", 4, false, null, "/assets/buildings/bank/Bank.png"),
                new HarborOption("Wood Port", 2, true, ResourceType.WOOD, "/assets/icons/resources/Wood.png"),
                new HarborOption("Brick Port", 2, true, ResourceType.BRICK, "/assets/icons/resources/Brick.png"),
                new HarborOption("Wheat Port", 2, true, ResourceType.WHEAT, "/assets/icons/resources/Wheat.png"),
                new HarborOption("Rock Port", 2, true, ResourceType.ORE, "/assets/icons/resources/Rock.png"),
                new HarborOption("Banana Port", 2, true, ResourceType.BANANA, "/assets/icons/resources/Banana.png"),
                new HarborOption("General Port", 3, false, null, "/assets/icons/others/GeneralIcon.png"));

        for (HarborOption opt : options) {
            boolean isUnlocked = (opt.ratio == 4) || hasHarbor(opt.ratio, opt.resourceType);

            // A card is usable if unlocked AND the player has enough of the offered
            // resource to meet the ratio
            boolean hasEnoughResource;
            if (opt.isSpecific) {
                hasEnoughResource = offeringPlayer.getResourceCount(opt.resourceType) >= opt.ratio;
            } else {
                hasEnoughResource = List.of(ResourceType.values()).stream()
                        .anyMatch(r -> offeringPlayer.getResourceCount(r) >= opt.ratio);
            }

            boolean isUsable = isUnlocked && hasEnoughResource;
            boolean isSelected = (selectedRatio == opt.ratio)
                    && (selectedHarborIsSpecific == opt.isSpecific)
                    && (selectedHarborResourceType == opt.resourceType);

            HBox card = new HBox(12);
            card.setAlignment(Pos.CENTER_LEFT);
            card.setPadding(new Insets(8, 16, 8, 16));

            String bgCol, borderCol, borderW;
            if (isSelected) {
                bgCol = "#FFF6C3";
                borderCol = "#B25A12";
                borderW = "3.0";
            } else if (isUnlocked) {
                bgCol = "#FEE782";
                borderCol = "#D4A020";
                borderW = "1.5";
            } else {
                bgCol = "#D6CCA9";
                borderCol = "#B0A683";
                borderW = "1.5";
            }

            double opacity = isUnlocked ? 1.0 : 0.6;
            String cursor = isUsable ? "hand" : "default";

            card.setStyle(
                    "-fx-background-color: " + bgCol + ";" +
                            "-fx-background-radius: 12;" +
                            "-fx-border-color: " + borderCol + ";" +
                            "-fx-border-width: " + borderW + ";" +
                            "-fx-border-radius: 12;" +
                            "-fx-opacity: " + opacity + ";" +
                            "-fx-cursor: " + cursor + ";");

            // 1. Icon Box
            Node icon = ImageUtils.loadIcon(getClass(), opt.iconPath, 36, "⚓");
            StackPane iconBox = new StackPane(icon);
            iconBox.setMinSize(40, 40);
            iconBox.setAlignment(Pos.CENTER);

            // 2. Text Box
            VBox textBox = new VBox(2);
            textBox.setAlignment(Pos.CENTER_LEFT);
            Label title = new Label(opt.name);
            title.setFont(FontLoader.pixelBold(13));
            title.setTextFill(Color.web("#5B3A1C"));

            String descText;
            if (!isUnlocked) {
                descText = "You need observation post in the intersection";
            } else if (opt.isSpecific) {
                descText = "You can trade 2 " + opt.name.split(" ")[0].toLowerCase() + " for any resource";
            } else {
                descText = "You can trade " + opt.ratio + " resources for any resource";
            }
            Label desc = new Label(descText);
            desc.setFont(FontLoader.inter(10));
            desc.setTextFill(Color.web(isUnlocked ? "#5B3A1C" : "#8A7D5E"));

            textBox.getChildren().addAll(title, desc);
            HBox.setHgrow(textBox, Priority.ALWAYS);

            // 3. Ratio Pill
            Label ratioLabel = new Label(opt.ratio + " : 1");
            ratioLabel.setFont(FontLoader.pixelBold(12));
            ratioLabel.setTextFill(Color.web("#5B3A1C"));
            ratioLabel.setStyle(
                    "-fx-background-color: #E2C04A;" +
                            "-fx-background-radius: 8;" +
                            "-fx-padding: 3 8 3 8;" +
                            "-fx-alignment: center;");

            // 4. Lock Icon Box
            String lockIconPath = isUnlocked ? "/assets/icons/others/UnlockedLock.png"
                    : "/assets/icons/others/LockedLock.png";
            Node lockIcon = ImageUtils.loadIcon(getClass(), lockIconPath, 20, isUnlocked ? "🔓" : "🔒");
            StackPane lockBox = new StackPane(lockIcon);
            lockBox.setMinSize(24, 24);
            lockBox.setAlignment(Pos.CENTER);

            card.getChildren().addAll(iconBox, textBox, ratioLabel, lockBox);

            if (isUsable) {
                card.setOnMouseClicked(e -> {
                    selectedRatio = opt.ratio;
                    selectedHarborIsSpecific = opt.isSpecific;
                    selectedHarborResourceType = opt.resourceType;

                    if (opt.isSpecific) {
                        selectedGiveResource = opt.resourceType;
                    } else {
                        if (selectedGiveResource != null
                                && offeringPlayer.getResourceCount(selectedGiveResource) < selectedRatio) {
                            selectedGiveResource = null;
                        }
                    }

                    if (selectedReceiveResource == selectedGiveResource) {
                        selectedReceiveResource = null;
                    }

                    refreshMaritimeUI();
                    refreshSubmitButton();
                });
            }

            harborCardsListContainer.getChildren().add(card);
        }

        // Update Give Section
        giveSectionBox.getChildren().clear();
        Label giveLabel = new Label("I WANT TO GIVE (" + selectedRatio + ":1)");
        giveLabel.setFont(FontLoader.pixelBold(12));
        giveLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));
        giveSectionBox.getChildren().add(giveLabel);

        HBox giveRow = new HBox(8);
        giveRow.setAlignment(Pos.CENTER_LEFT);
        for (ResourceType r : ResourceType.values()) {
            if (selectedHarborIsSpecific && r != selectedHarborResourceType) {
                VBox disabledTile = buildMaritimeResourceTile(r, true);
                giveRow.getChildren().add(disabledTile);
            } else {
                giveRow.getChildren().add(buildMaritimeResourceTile(r, true));
            }
        }
        giveSectionBox.getChildren().add(giveRow);

        // Update Receive Row
        receiveResourceRowContainer.getChildren().clear();
        for (ResourceType r : ResourceType.values()) {
            receiveResourceRowContainer.getChildren().add(buildMaritimeResourceTile(r, false));
        }
    }

    private VBox buildMaritimeResourceTile(ResourceType type, boolean isGive) {
        VBox tile = new VBox(4);
        tile.setAlignment(Pos.CENTER);
        tile.setMinWidth(70);
        tile.setMaxWidth(70);
        tile.setPadding(new Insets(6, 4, 6, 4));

        boolean isSelected = isGive ? (selectedGiveResource == type) : (selectedReceiveResource == type);
        boolean isEnabled;

        if (isGive) {
            if (selectedHarborIsSpecific) {
                isEnabled = (type == selectedHarborResourceType);
            } else {
                isEnabled = offeringPlayer.getResourceCount(type) >= selectedRatio;
            }
        } else {
            isEnabled = selectedGiveResource != null && selectedGiveResource != type;
        }

        String bgCol = isSelected ? "rgba(226, 92, 58, 0.15)" : "#FEF0A9";
        String borderCol = isSelected ? "#E25C3A" : "#C8A830";
        double opacity = isEnabled ? 1.0 : 0.4;
        String cursor = isEnabled ? "hand" : "default";

        tile.setStyle(
                "-fx-background-color: " + bgCol + ";" +
                        "-fx-background-radius: 8;" +
                        "-fx-border-color: " + borderCol + ";" +
                        "-fx-border-width: " + (isSelected ? "2.5" : "1.5") + ";" +
                        "-fx-border-radius: 8;" +
                        "-fx-opacity: " + opacity + ";" +
                        "-fx-cursor: " + cursor + ";");

        Node icon = loadResourceIcon(type, 30);
        tile.getChildren().add(icon);

        if (isGive) {
            Label countLabel = new Label(offeringPlayer.getResourceCount(type) + "x");
            countLabel.setFont(FontLoader.interBold(10));
            countLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));
            tile.getChildren().add(countLabel);
        }

        if (isEnabled) {
            tile.setOnMouseClicked(e -> {
                if (isGive) {
                    selectedGiveResource = type;
                    if (selectedReceiveResource == selectedGiveResource) {
                        selectedReceiveResource = null;
                    }
                } else {
                    selectedReceiveResource = type;
                }
                refreshMaritimeUI();
                refreshSubmitButton();
            });
        }

        return tile;
    }
}
