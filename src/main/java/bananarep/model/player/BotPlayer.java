package bananarep.model.player;

import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.interfaces.PlayerStrategy;
import bananarep.model.board.ResourceType;

import java.util.*;

/**
 * Pemain bot di Banana Republic.
 *
 * BotPlayer sama-sama implements Player seperti HumanPlayer (polymorphism).
 * Bedanya: BotPlayer punya PlayerStrategy yang menentukan keputusannya.
 *
 * Desain (Strategy Pattern):
 *   BotPlayer --uses--> PlayerStrategy (interface)
 *                              ^
 *                  GreedyBot   AggressiveBot   (plugin .jar)
 *
 * PlayerStrategy di-inject saat konstruksi — bisa dari plugin .jar
 * via BotPluginLoader, atau DefaultBotStrategy sebagai fallback.
 */
public class BotPlayer implements Player {

    // ---------------------------------------------------------------
    // State dasar
    // ---------------------------------------------------------------
    private final String         name;
    private final PlayerColor    color;
    private final PlayerStrategy strategy;

    // ---------------------------------------------------------------
    // Hitung bangunan (sesuai Player interface)
    // ---------------------------------------------------------------
    private int roadCount;
    private int settlementCount;
    private int cityCount;
    private int longestRoadLength;

    // ---------------------------------------------------------------
    // Sumber daya
    // ---------------------------------------------------------------
    private final Map<ResourceType, Integer> resources;

    // ---------------------------------------------------------------
    // Kartu Temuan Dr. Neroifa di tangan
    // ---------------------------------------------------------------
    private final List<String> experimentCardsInHand;

    // ---------------------------------------------------------------
    // Kartu Penjaga yang sudah dimainkan (untuk Largest Army)
    // ---------------------------------------------------------------
    private int knightCardsPlayed;

    // ---------------------------------------------------------------
    // Kartu Spesial & VP Rahasia
    // ---------------------------------------------------------------
    private boolean hasLongestRoad;
    private boolean hasLargestArmy;
    private int     secretVictoryPoints;

    // ---------------------------------------------------------------
    // Constructor
    // ---------------------------------------------------------------

    public BotPlayer(String name, PlayerColor color, PlayerStrategy strategy) {
        assert name != null && !name.isBlank() : "Nama bot tidak boleh kosong";
        assert color    != null                : "Warna bot tidak boleh null";
        assert strategy != null                : "Strategy tidak boleh null — pakai DefaultBotStrategy";

        this.name     = name;
        this.color    = color;
        this.strategy = strategy;

        this.roadCount         = 0;
        this.settlementCount   = 0;
        this.cityCount         = 0;
        this.longestRoadLength = 0;

        this.resources = new EnumMap<>(ResourceType.class);
        for (ResourceType type : ResourceType.values()) {
            resources.put(type, 0);
        }

        this.experimentCardsInHand = new ArrayList<>();
        this.knightCardsPlayed     = 0;
        this.hasLongestRoad        = false;
        this.hasLargestArmy        = false;
        this.secretVictoryPoints   = 0;
    }

    // ---------------------------------------------------------------
    // Aksi giliran bot — dipanggil oleh GameEngine
    // ---------------------------------------------------------------

    /**
     * Delegasikan semua keputusan giliran ke strategy.
     * GameEngine memanggil ini setelah dadu dilempar untuk fase Trade/Build.
     */
    public void executeTurn(GameState state) {
        assert state != null : "GameState tidak boleh null saat giliran bot";
        strategy.takeTurn(state, this);
    }

    /** Nama strategi yang dipakai, untuk ditampilkan di UI. */
    public String getStrategyName() {
        return strategy.getStrategyName();
    }

    // ---------------------------------------------------------------
    // Implementasi Player interface
    // ---------------------------------------------------------------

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
        assert roadCount > 0 : "Road count cannot be negative";
        roadCount--;
    }

    @Override
    public void incrementSettlementCount() {
        settlementCount++;
    }

    @Override
    public void decrementSettlementCount() {
        assert settlementCount > 0 : "Settlement count cannot be negative";
        settlementCount--;
    }

    @Override
    public void incrementCityCount() {
        cityCount++;
    }

    @Override
    public void decrementCityCount() {
        assert cityCount > 0 : "City count cannot be negative";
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
        assert type != null : "ResourceType tidak boleh null";
        return resources.getOrDefault(type, 0);
    }

    @Override
    public void addResource(ResourceType type, int amount) {
        assert type   != null : "ResourceType tidak boleh null";
        assert amount >  0    : "Amount harus positif";
        resources.merge(type, amount, Integer::sum);
    }

    @Override
    public void removeResource(ResourceType type, int amount) {
        assert type   != null                   : "ResourceType tidak boleh null";
        assert amount >  0                      : "Amount harus positif";
        assert getResourceCount(type) >= amount :
            "Bot resource " + type + " tidak cukup: punya "
            + getResourceCount(type) + ", butuh " + amount;

        resources.put(type, resources.get(type) - amount);
    }

    public int getBuildingVP() {
        return (settlementCount * 1) + (cityCount * 2);
    }

    public int getTotalResourceCount() {
        return resources.values().stream().mapToInt(Integer::intValue).sum();
    }

    // ---------------------------------------------------------------
    // Kartu Temuan Dr. Neroifa
    // ---------------------------------------------------------------

    public void addExperimentCard(String cardType) {
        assert cardType != null && !cardType.isBlank() : "Tipe kartu tidak valid";
        experimentCardsInHand.add(cardType);
    }

    public boolean removeExperimentCard(String cardType) {
        return experimentCardsInHand.remove(cardType);
    }

    public List<String> getExperimentCardsInHand() {
        return Collections.unmodifiableList(experimentCardsInHand);
    }

    public int getExperimentCardCount() {
        return experimentCardsInHand.size();
    }

    // Knight Card (Kartu Penjaga) — untuk Largest Army

    public void playKnightCard() {
        knightCardsPlayed++;
    }

    public int getKnightCardsPlayed() {
        return knightCardsPlayed;
    }

    // Kartu Spesial

    public void setHasLongestRoad(boolean hasLongestRoad) {
        this.hasLongestRoad = hasLongestRoad;
    }

    public boolean hasLongestRoad() {
        return hasLongestRoad;
    }

    public void setHasLargestArmy(boolean hasLargestArmy) {
        this.hasLargestArmy = hasLargestArmy;
    }

    public boolean hasLargestArmy() {
        return hasLargestArmy;
    }
    // VP Rahasia

    public void addSecretVP(int amount) {
        assert amount > 0 : "Secret VP harus positif";
        this.secretVictoryPoints += amount;
    }

    public int getSecretVictoryPoints() {
        return secretVictoryPoints;
    }

    // Getter util

    public PlayerColor getPlayerColor() {
        return color;
    }

    public Map<ResourceType, Integer> getResourceSnapshot() {
        return Collections.unmodifiableMap(new EnumMap<>(resources));
    }

    @Override
    public String toString() {
        return "BotPlayer{name='" + name + "', strategy=" + strategy.getStrategyName()
                + ", color=" + color + ", buildingVP=" + getBuildingVP() + "}";
    }
}
