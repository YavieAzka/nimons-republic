package bananarep.plugin;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.interfaces.PlayerStrategy;
import bananarep.model.board.ResourceType;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * A comprehensive test bot strategy that exercises all newly added GameState methods.
 */
public class FullTestBotStrategy implements PlayerStrategy {

    @Override
    public void takeTurn(GameState state, Player player) {
        System.out.println("[FullTestBot] " + player.getName() + " is taking its automated turn!");

        // 1. Queries
        int vp = state.getTotalVP(player);
        boolean won = state.hasWon(player);
        System.out.println("[FullTestBot] VP: " + vp + ", Has Won: " + won);

        // 2. Building Queries & Building
        if (state.canBuildCity(player)) {
            System.out.println("[FullTestBot] Attempting to build city...");
            // state.buildCity(player, "0");
        }
        if (state.canBuildSettlement(player)) {
            System.out.println("[FullTestBot] Attempting to build settlement...");
            // state.buildSettlement(player, "0");
        }
        if (state.canBuildRoad(player)) {
            System.out.println("[FullTestBot] Attempting to build road...");
            // state.buildRoad(player, "0");
        }
        if (state.canBuyDevelopmentCard(player)) {
            System.out.println("[FullTestBot] Buying development card...");
            state.buyDevelopmentCard(player);
        }

        // 3. Trade
        int woodRatio = state.getBestPortRatio(player, ResourceType.WOOD);
        System.out.println("[FullTestBot] Best port ratio for WOOD is " + woodRatio);

        if (state.canDoMaritimeTrade(player, ResourceType.WOOD, ResourceType.BRICK)) {
            System.out.println("[FullTestBot] Executing maritime trade...");
            state.maritimeTrade(player, ResourceType.WOOD, woodRatio, ResourceType.BRICK, 1);
        }

        Map<ResourceType, Integer> requestMap = new HashMap<>();
        requestMap.put(ResourceType.BRICK, 1);
        List<Player> targets = state.getEligibleTradeTargets(player, requestMap);
        System.out.println("[FullTestBot] Eligible trade targets for 1 BRICK: " + targets.size());

        // 4. Cards
        System.out.println("[FullTestBot] Card checking...");
        for (ExperimentCard card : player.getExperimentCardsInHand()) {
            System.out.println("[FullTestBot] Playing card: " + card.getCardName());
            state.playCard(player, card);
            break; // play one card max
        }
    }

    @Override
    public String getStrategyName() {
        return "Full Feature Test Bot";
    }
}
