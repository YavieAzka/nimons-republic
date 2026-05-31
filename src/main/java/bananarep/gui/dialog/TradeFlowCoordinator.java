package bananarep.gui.dialog;

import bananarep.interfaces.Player;
import bananarep.infra.GameFacade;
import bananarep.model.board.ResourceType;
import bananarep.model.player.TradeDecisionResponse;
import javafx.scene.layout.Pane;
import java.util.Map;

/**
 * Coordinator for managing player-to-player local multiplayer trading.
 * Orchestrates device handovers, trade proposals, counter-offers, and execution.
 */
public class TradeFlowCoordinator {

    private final Pane overlayHost;
    private final GameFacade facade;
    private final Runnable onComplete;

    public TradeFlowCoordinator(Pane overlayHost, GameFacade facade, Runnable onComplete) {
        this.overlayHost = overlayHost;
        this.facade = facade;
        this.onComplete = onComplete;
    }

    /**
     * Entry point to start a domestic trade proposal flow.
     */
    public void startTradeFlow(Player offeringPlayer, Player targetPlayer, Map<ResourceType, Integer> offerMap, Map<ResourceType, Integer> requestMap) {
        TradeDecisionResponse response = targetPlayer.decideTrade(offerMap, requestMap);
        if (response != null) {
            handleBotDecision(offeringPlayer, targetPlayer, offerMap, requestMap, response);
        } else {
            showHumanTradeFlow(offeringPlayer, targetPlayer, offerMap, requestMap);
        }
    }

    private void showHumanTradeFlow(Player offeringPlayer, Player targetPlayer, Map<ResourceType, Integer> offerMap, Map<ResourceType, Integer> requestMap) {
        // Step 1.1: Handover to Target Player
        TradeHandoverController handoverToTarget = new TradeHandoverController(
            overlayHost,
            targetPlayer,
            offeringPlayer,
            "Incoming trade proposal from " + offeringPlayer.getName(),
            "PASS THE DEVICE TO THE TARGET PLAYER",
            "I AM READY. VIEW OFFER >",
            () -> {
                // Step 1.2: Display Trade Offer Dialog to the Target Player
                showTradeOfferDialog(offeringPlayer, targetPlayer, offerMap, requestMap);
            }
        );
        handoverToTarget.show();
    }

    private void handleBotDecision(Player offeringPlayer, Player targetPlayer, Map<ResourceType, Integer> offerMap, Map<ResourceType, Integer> requestMap, TradeDecisionResponse response) {
        switch (response.getDecision()) {
            case ACCEPT: {
                boolean success = facade.acceptPlayerTrade(offeringPlayer, targetPlayer, offerMap, requestMap);
                if (success) {
                    new TradeResultNotification(
                        overlayHost,
                        "Trade Successful!",
                        "Resources have been transferred between you and " + targetPlayer.getName() + ".",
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
                break;
            }
            case REJECT: {
                new TradeResultNotification(
                    overlayHost,
                    "Trade Rejected!",
                    targetPlayer.getName() + " rejected your trade proposal.",
                    onComplete
                ).show();
                break;
            }
            case COUNTER: {
                Map<ResourceType, Integer> counterOffer = response.getCounterOfferMap();
                Map<ResourceType, Integer> counterRequest = response.getCounterRequestMap();

                TradeOfferDialogController offerDialog = new TradeOfferDialogController(
                    overlayHost,
                    facade,
                    targetPlayer,      // offeringPlayer (Bot)
                    offeringPlayer,    // targetPlayer (Human)
                    counterOffer,
                    counterRequest,
                    new TradeOfferDialogController.TradeDecisionListener() {
                        @Override
                        public void onAccept() {
                            boolean success = facade.acceptPlayerTrade(targetPlayer, offeringPlayer, counterOffer, counterRequest);
                            if (success) {
                                new TradeResultNotification(
                                    overlayHost,
                                    "Trade Successful!",
                                    "Resources have been transferred between you and " + targetPlayer.getName() + ".",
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

                        @Override
                        public void onReject() {
                            new TradeResultNotification(
                                overlayHost,
                                "Trade Rejected!",
                                "You rejected " + targetPlayer.getName() + "'s counter-offer.",
                                onComplete
                            ).show();
                        }

                        @Override
                        public void onCounter(Map<ResourceType, Integer> nextOfferMap, Map<ResourceType, Integer> nextRequestMap) {
                            TradeDialogController counterEditDialog = new TradeDialogController(
                                overlayHost,
                                facade,
                                offeringPlayer,    // offeringPlayer (Human)
                                targetPlayer,      // selectedTargetPlayer (Bot)
                                nextOfferMap,
                                nextRequestMap,
                                onComplete
                            );

                            counterEditDialog.setOnRejectCallback(() -> {
                                new TradeResultNotification(
                                    overlayHost,
                                    "Trade Rejected!",
                                    "You rejected " + targetPlayer.getName() + "'s counter-offer.",
                                    onComplete
                                ).show();
                            });

                            counterEditDialog.show();
                        }
                    }
                );
                offerDialog.show();
                break;
            }
        }
    }

    private void showTradeOfferDialog(Player offeringPlayer, Player targetPlayer, Map<ResourceType, Integer> offerMap, Map<ResourceType, Integer> requestMap) {
        TradeOfferDialogController offerDialog = new TradeOfferDialogController(
            overlayHost,
            facade,
            offeringPlayer,
            targetPlayer,
            offerMap,
            requestMap,
            new TradeOfferDialogController.TradeDecisionListener() {
                @Override
                public void onAccept() {
                    // State 2: Trade Accepted
                    // Step 1.3: Handover to Offering Player
                    TradeHandoverController handoverToOffer = new TradeHandoverController(
                        overlayHost,
                        offeringPlayer,
                        targetPlayer,
                        "Trade proposal was ACCEPTED by " + targetPlayer.getName(),
                        "PASS THE DEVICE BACK TO THE OFFERING PLAYER",
                        "I AM READY. SEE DECISION >",
                        () -> {
                            // Execute the trade via Facade
                            boolean success = facade.acceptPlayerTrade(offeringPlayer, targetPlayer, offerMap, requestMap);
                            if (success) {
                                new TradeResultNotification(
                                    overlayHost,
                                    "Trade Successful!",
                                    "Resources have been transferred between you and " + targetPlayer.getName() + ".",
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
                    );
                    handoverToOffer.show();
                }

                @Override
                public void onReject() {
                    // State 3: Trade Rejected
                    // Step 1.3: Handover to Offering Player
                    TradeHandoverController handoverToOffer = new TradeHandoverController(
                        overlayHost,
                        offeringPlayer,
                        targetPlayer,
                        "Trade proposal was REJECTED by " + targetPlayer.getName(),
                        "PASS THE DEVICE BACK TO THE OFFERING PLAYER",
                        "I AM READY. SEE DECISION >",
                        () -> {
                            new TradeResultNotification(
                                overlayHost,
                                "Trade Rejected!",
                                targetPlayer.getName() + " rejected your trade proposal.",
                                onComplete
                            ).show();
                        }
                    );
                    handoverToOffer.show();
                }

                @Override
                public void onCounter(Map<ResourceType, Integer> counterOfferMap, Map<ResourceType, Integer> counterRequestMap) {
                    // State 4: Trade Countered (Counter-Offer)
                    // Render the Counter-Offer Dialog directly for the Target Player to edit.
                    // Roles are now reversed: targetPlayer is the creator/offering player,
                    // and original offeringPlayer is the selected target.
                    TradeDialogController counterEditDialog = new TradeDialogController(
                        overlayHost,
                        facade,
                        targetPlayer,       // Offering Player (Current Editor)
                        offeringPlayer,     // Target Player (Original Offerer)
                        counterOfferMap,
                        counterRequestMap,
                        onComplete
                    );

                    counterEditDialog.setOnRejectCallback(() -> {
                        // Handover back to original offering player (offeringPlayer)
                        TradeHandoverController handoverToOffer = new TradeHandoverController(
                            overlayHost,
                            offeringPlayer,
                            targetPlayer,
                            "Trade proposal was REJECTED by " + targetPlayer.getName(),
                            "PASS THE DEVICE BACK TO THE OFFERING PLAYER",
                            "I AM READY. SEE DECISION >",
                            () -> {
                                new TradeResultNotification(
                                    overlayHost,
                                    "Trade Rejected!",
                                    targetPlayer.getName() + " rejected your trade proposal.",
                                    onComplete
                                ).show();
                            }
                        );
                        handoverToOffer.show();
                    });

                    counterEditDialog.show();
                }
            }
        );
        offerDialog.show();
    }
}
