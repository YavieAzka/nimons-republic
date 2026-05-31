package bananarep.gui.dialog;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.components.BananaButton;
import bananarep.gui.theme.BananaTheme;
import bananarep.gui.utils.AnimationUtils;
import bananarep.gui.utils.ImageUtils;
import bananarep.interfaces.Player;
import bananarep.infra.GameFacade;
import bananarep.model.board.ResourceType;
import bananarep.model.player.PlayerColor;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.util.EnumMap;
import java.util.Map;

/**
 * TradeOfferDialogController displays the proposed trade details to the Target Player,
 * with buttons to Accept, Reject, or Counter the proposal.
 */
public class TradeOfferDialogController {

    public interface TradeDecisionListener {
        void onAccept();
        void onReject();
        void onCounter(Map<ResourceType, Integer> counterOfferMap, Map<ResourceType, Integer> counterRequestMap);
    }

    private final Pane overlayHost;
    private final GameFacade facade;
    private final Player offeringPlayer;
    private final Player targetPlayer;
    private final Map<ResourceType, Integer> offerMap;
    private final Map<ResourceType, Integer> requestMap;
    private final TradeDecisionListener listener;

    private StackPane overlayPane;

    public TradeOfferDialogController(Pane overlayHost, GameFacade facade, Player offeringPlayer, Player targetPlayer,
                                      Map<ResourceType, Integer> offerMap, Map<ResourceType, Integer> requestMap,
                                      TradeDecisionListener listener) {
        this.overlayHost = overlayHost;
        this.facade = facade;
        this.offeringPlayer = offeringPlayer;
        this.targetPlayer = targetPlayer;
        this.offerMap = offerMap;
        this.requestMap = requestMap;
        this.listener = listener;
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
        dialog.setMaxWidth(720);
        dialog.setMaxHeight(Region.USE_PREF_SIZE);
        DialogUtils.applyDialogStyle(dialog);

        dialog.getChildren().addAll(buildHeader(), buildBody(), buildFooter());

        StackPane.setAlignment(dialog, Pos.CENTER);
        overlay.getChildren().add(dialog);
        return overlay;
    }

    private HBox buildHeader() {
        Node icon = ImageUtils.loadIcon(getClass(), "/assets/icons/others/TradeIcon.png", 38, "⇄");
        return DialogUtils.buildHeader(icon, "Trade Resources");
    }

    private VBox buildBody() {
        VBox body = new VBox(18);
        body.setPadding(new Insets(20, 24, 16, 24));
        body.setAlignment(Pos.CENTER);

        // 1. Proposer Section
        Label incomingLabel = new Label("Incoming offer from");
        incomingLabel.setFont(FontLoader.pixelBold(16));
        incomingLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        Node avatar = buildProposerAvatar();

        Label nameLabel = new Label(offeringPlayer.getName());
        nameLabel.setFont(FontLoader.pixelBold(18));
        nameLabel.setTextFill(Color.web(getPlayerHexColor(offeringPlayer.getColor())));

        VBox proposerBox = new VBox(6, incomingLabel, avatar, nameLabel);
        proposerBox.setAlignment(Pos.CENTER);

        // 2. Visual terms display (YOU RECEIVE vs YOU GIVE)
        HBox termsRow = new HBox(20);
        termsRow.setAlignment(Pos.CENTER);
        HBox.setHgrow(termsRow, Priority.ALWAYS);

        VBox receiveCol = buildTermsColumn("YOU WILL RECEIVE", offerMap, true);
        VBox giveCol = buildTermsColumn("YOU WILL GIVE", requestMap, false);

        termsRow.getChildren().addAll(receiveCol, giveCol);

        body.getChildren().addAll(proposerBox, termsRow);
        return body;
    }

    private Node buildProposerAvatar() {
        String colorName = offeringPlayer.getColor().name();
        String minionPath = switch (colorName) {
            case "RED" -> "/assets/minions/RedMinion.png";
            case "BLUE" -> "/assets/minions/BlueMinion.png";
            case "GREEN" -> "/assets/minions/GreenMinion.png";
            case "YELLOW" -> "/assets/minions/YellowMinion.png";
            default -> "/assets/minions/YellowMinion.png";
        };
        Node icon = ImageUtils.loadIcon(getClass(), minionPath, 64, "👤");

        String borderHex = switch (offeringPlayer.getColor()) {
            case RED -> "#F4A0A0";
            case BLUE -> "#A0B8F0";
            case GREEN -> "#A0D4A0";
            case YELLOW -> "#F0D870";
            default -> "#C0C0C0";
        };

        StackPane avatarBox = new StackPane(icon);
        avatarBox.setPrefSize(84, 84);
        avatarBox.setMaxSize(84, 84);
        avatarBox.setAlignment(Pos.CENTER);
        avatarBox.setStyle(
                "-fx-background-color: " + borderHex + ";" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: " + BananaTheme.GOLD_DARK_HEX + ";" +
                        "-fx-border-width: 2.5;" +
                        "-fx-border-radius: 12;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 6, 0, 0, 2);");
        return avatarBox;
    }

    private VBox buildTermsColumn(String titleText, Map<ResourceType, Integer> resourceMap, boolean isReceive) {
        VBox col = new VBox(10);
        col.setAlignment(Pos.TOP_CENTER);
        col.setMinWidth(300);
        col.setPadding(new Insets(12));
        
        String colBg = isReceive ? "rgba(74, 170, 74, 0.08)" : "rgba(226, 92, 58, 0.08)";
        String colBorder = isReceive ? "#4AAA4A" : "#E25C3A";
        
        col.setStyle(
            "-fx-background-color: " + colBg + ";" +
            "-fx-background-radius: 12;" +
            "-fx-border-color: " + colBorder + ";" +
            "-fx-border-width: 2;" +
            "-fx-border-radius: 12;"
        );

        Label title = new Label(titleText);
        title.setFont(FontLoader.pixelBold(13));
        title.setTextFill(Color.web(isReceive ? "#385723" : "#C00000"));

        FlowPane tilesContainer = new FlowPane(8, 8);
        tilesContainer.setAlignment(Pos.CENTER);

        boolean hasAny = false;
        for (ResourceType r : ResourceType.values()) {
            int count = resourceMap.getOrDefault(r, 0);
            if (count > 0) {
                tilesContainer.getChildren().add(buildStaticResourceTile(r, count));
                hasAny = true;
            }
        }

        if (!hasAny) {
            Label none = new Label("Nothing");
            none.setFont(FontLoader.interBold(12));
            none.setTextFill(Color.GRAY);
            tilesContainer.getChildren().add(none);
        }

        col.getChildren().addAll(title, tilesContainer);
        return col;
    }

    private VBox buildStaticResourceTile(ResourceType type, int count) {
        VBox tile = new VBox(4);
        tile.setAlignment(Pos.CENTER);
        tile.setMinWidth(80);
        tile.setMaxWidth(80);
        tile.setPadding(new Insets(6, 4, 6, 4));
        tile.setStyle(
                "-fx-background-color: #FEF0A9;" +
                        "-fx-background-radius: 8;" +
                        "-fx-border-color: #C8A830;" +
                        "-fx-border-width: 1.5;" +
                        "-fx-border-radius: 8;");

        Node icon = loadResourceIcon(type, 32);
        
        String capitalized = type.name().charAt(0) + type.name().substring(1).toLowerCase();
        if (type == ResourceType.ORE) {
            capitalized = "Rock";
        }
        Label name = new Label(capitalized);
        name.setFont(FontLoader.pixelBold(10));
        name.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        Label countLabel = new Label(count + "x");
        countLabel.setFont(FontLoader.interBold(11));
        countLabel.setTextFill(Color.web(BananaTheme.BROWN_HEX));

        tile.getChildren().addAll(icon, name, countLabel);
        return tile;
    }

    private HBox buildFooter() {
        HBox footer = new HBox(16);
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(12, 24, 20, 24));

        BananaButton rejectBtn = new BananaButton("REJECT", 160, 44, 8);
        rejectBtn.setColors("#A85A32", "#BC6B42", "#FFFFFF");
        rejectBtn.setBorderColor("#5C3018");
        rejectBtn.setFontSize(13);
        rejectBtn.setOnAction(e -> {
            hide();
            if (listener != null) {
                listener.onReject();
            }
        });

        BananaButton counterBtn = new BananaButton("COUNTER", 160, 44, 8);
        counterBtn.setColors("#E2C04A", "#F0D364", "#5B3A1C");
        counterBtn.setBorderColor("#B28F12");
        counterBtn.setFontSize(13);
        counterBtn.setOnAction(e -> {
            hide();
            if (listener != null) {
                // Reverse the offer terms for countering!
                // OfferMap becomes the target's starting request map,
                // and RequestMap becomes the target's starting offer map.
                listener.onCounter(requestMap, offerMap);
            }
        });

        BananaButton acceptBtn = new BananaButton("ACCEPT", 160, 44, 8);
        acceptBtn.setColors("#E2F0D9", "#F2F9ED", "#385723");
        acceptBtn.setBorderColor("#385723");
        acceptBtn.setFontSize(13);
        acceptBtn.setOnAction(e -> {
            hide();
            if (listener != null) {
                listener.onAccept();
            }
        });

        footer.getChildren().addAll(rejectBtn, counterBtn, acceptBtn);
        return footer;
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
}
