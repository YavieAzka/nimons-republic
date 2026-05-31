package bananarep.model.player;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.Player;
import bananarep.model.board.ResourceType;

import java.util.*;

public class HumanPlayer implements Player {

    private final String name;
    private final PlayerColor color;

    private int roadCount;
    private int settlementCount;
    private int cityCount;
    private int longestRoadLength;

    private final Map<ResourceType, Integer> resources;

    private final List<ExperimentCard> experimentCardsInHand;

    private final Set<ExperimentCard> boughtThisTurn;

    private int knightCardsPlayed;
    private boolean hasLongestRoad;
    private boolean hasLargestArmy;
    private int secretVictoryPoints;

    public HumanPlayer(String name, PlayerColor color) {
        assert name != null && !name.isBlank() : "Nama pemain tidak boleh kosong";
        assert color != null : "Warna pemain tidak boleh null";

        this.name = name;
        this.color = color;

        this.roadCount = 0;
        this.settlementCount = 0;
        this.cityCount = 0;
        this.longestRoadLength = 0;

        this.resources = new EnumMap<>(ResourceType.class);
        for (ResourceType type : ResourceType.values()) {
            resources.put(type, 0);
        }

        this.experimentCardsInHand = new ArrayList<>();
        this.boughtThisTurn = new HashSet<>();
        this.knightCardsPlayed = 0;
        this.hasLongestRoad = false;
        this.hasLargestArmy = false;
        this.secretVictoryPoints = 0;
    }

    // Player interface

    @Override
    public String getName() {
        return name;
    }

    @Override
    public PlayerColor getColor() {
        return color;
    }

    @Override
    public int getRoadCount() {
        return roadCount;
    }

    @Override
    public int getSettlementCount() {
        return settlementCount;
    }

    @Override
    public int getCityCount() {
        return cityCount;
    }

    @Override
    public void incrementRoadCount() {
        roadCount++;
    }

    @Override
    public void decrementRoadCount() {
        assert roadCount > 0;
        roadCount--;
    }

    @Override
    public void incrementSettlementCount() {
        settlementCount++;
    }

    @Override
    public void decrementSettlementCount() {
        assert settlementCount > 0;
        settlementCount--;
    }

    @Override
    public void incrementCityCount() {
        cityCount++;
    }

    @Override
    public void decrementCityCount() {
        assert cityCount > 0;
        cityCount--;
    }

    @Override
    public int getLongestRoadLength() {
        return longestRoadLength;
    }

    @Override
    public void setLongestRoadLength(int length) {
        this.longestRoadLength = length;
    }

    @Override
    public int getResourceCount(ResourceType type) {
        assert type != null;
        return resources.getOrDefault(type, 0);
    }

    @Override
    public void addResource(ResourceType type, int amount) {
        assert type != null && amount > 0;
        resources.merge(type, amount, Integer::sum);
    }

    @Override
    public void removeResource(ResourceType type, int amount) {
        assert type != null && amount > 0;
        assert getResourceCount(type) >= amount : "Resource tidak cukup";
        resources.put(type, resources.get(type) - amount);
    }

    @Override
    public int getBuildingVP() {
        return settlementCount + (cityCount * 2);
    }

    @Override
    public int getWatchtowerVP() {
        return settlementCount;
    }

    @Override
    public int getLaboratoryVP() {
        return cityCount * 2;
    }

    @Override
    public int getSecretVictoryPoints() {
        return secretVictoryPoints;
    }

    @Override
    public void addSecretVP(int amount) {
        assert amount > 0;
        secretVictoryPoints += amount;
    }

    @Override
    public boolean hasLongestRoad() {
        return hasLongestRoad;
    }

    @Override
    public void setHasLongestRoad(boolean v) {
        this.hasLongestRoad = v;
    }

    @Override
    public boolean hasLargestArmy() {
        return hasLargestArmy;
    }

    @Override
    public void setHasLargestArmy(boolean v) {
        this.hasLargestArmy = v;
    }

    @Override
    public int getKnightCardsPlayed() {
        return knightCardsPlayed;
    }

    @Override
    public void playKnightCard() {
        knightCardsPlayed++;
    }

    // ExperimentCard management

    public void addExperimentCard(ExperimentCard card) {
        assert card != null : "Card tidak boleh null";
        experimentCardsInHand.add(card);
    }

    public void addExperimentCardBoughtThisTurn(ExperimentCard card) {
        assert card != null : "Card tidak boleh null";
        experimentCardsInHand.add(card);
        boughtThisTurn.add(card);
    }

    public boolean removeExperimentCard(ExperimentCard card) {
        boughtThisTurn.remove(card);
        return experimentCardsInHand.remove(card);
    }

    public List<ExperimentCard> getExperimentCardsInHand() {
        return Collections.unmodifiableList(experimentCardsInHand);
    }

    public boolean isBoughtThisTurn(ExperimentCard card) {
        return boughtThisTurn.contains(card);
    }

    public void clearBoughtThisTurnFlags() {
        boughtThisTurn.clear();
    }

    public int getExperimentCardCount() {
        return experimentCardsInHand.size();
    }

    // Util

    public int getTotalResourceCount() {
        return resources.values().stream().mapToInt(Integer::intValue).sum();
    }

    public PlayerColor getPlayerColor() {
        return color;
    }

    public Map<ResourceType, Integer> getResourceSnapshot() {
        return Collections.unmodifiableMap(new EnumMap<>(resources));
    }

    @Override
    public String toString() {
        return "HumanPlayer{name='" + name + "', color=" + color
                + ", resources=" + getTotalResourceCount()
                + ", buildingVP=" + getBuildingVP() + "}";
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (!(obj instanceof HumanPlayer))
            return false;
        return this.getName().equals(((HumanPlayer) obj).getName());
    }

    @Override
    public int hashCode() {
        return getName().hashCode();
    }
}