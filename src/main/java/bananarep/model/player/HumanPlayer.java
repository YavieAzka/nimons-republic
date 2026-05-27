package bananarep.model.player;

import bananarep.interfaces.Player;
import bananarep.model.board.ResourceType;

import java.util.*;

/**
 * Representasi pemain manusia di Banana Republic.
 *
 * Tanggung jawab:
 *  - Menyimpan resource (sumber daya) yang dimiliki
 *  - Melacak semua bangunan di papan (Road, Watchtower, Lab)
 *  - Menghitung VP dari bangunan (tidak termasuk Kartu Spesial & VP Rahasia — itu ScoreManager)
 *  - Mencatat Kartu Penjaga yang sudah dimainkan (untuk Largest Army)
 *  - Menyimpan Kartu Temuan Dr. Neroifa di tangan
 *
 * Komposisi (composition):
 *  - Memiliki Map<ResourceType, Integer> untuk resource
 *
 * Inheritance/Polymorphism:
 *  - Implements Player interface — HumanPlayer dan BotPlayer sama-sama Player
 */
public class HumanPlayer implements Player {

    // ---------------------------------------------------------------
    // State dasar
    // ---------------------------------------------------------------
    private final String      name;
    private final PlayerColor color;

    // ---------------------------------------------------------------
    // Hitung bangunan (sesuai Player interface)
    // ---------------------------------------------------------------
    private int roadCount;
    private int settlementCount;
    private int cityCount;
    private int longestRoadLength;

    // ---------------------------------------------------------------
    // Sumber daya (resource cards)
    // ---------------------------------------------------------------
    /** Jumlah kartu sumber daya per jenis. Key selalu ada untuk semua ResourceType. */
    private final Map<ResourceType, Integer> resources;

    // ---------------------------------------------------------------
    // Kartu Temuan Dr. Neroifa di tangan (belum dimainkan)
    // ---------------------------------------------------------------
    private final List<String> experimentCardsInHand;

    // ---------------------------------------------------------------
    // Untuk Largest Army — jumlah Knight Card yang sudah DIMAINKAN
    // ---------------------------------------------------------------
    private int knightCardsPlayed;

    // ---------------------------------------------------------------
    // Kartu Spesial yang dipegang (Longest Road / Largest Army)
    // ---------------------------------------------------------------
    private boolean hasLongestRoad;
    private boolean hasLargestArmy;

    // ---------------------------------------------------------------
    // Kartu VP Rahasia (Victory Point Cards dari Kartu Temuan)
    // ---------------------------------------------------------------
    private int secretVictoryPoints;

    // ---------------------------------------------------------------
    // Constructor
    // ---------------------------------------------------------------

    public HumanPlayer(String name, PlayerColor color) {
        assert name != null && !name.isBlank() : "Nama pemain tidak boleh kosong";
        assert color != null : "Warna pemain tidak boleh null";

        this.name  = name;
        this.color = color;

        this.roadCount         = 0;
        this.settlementCount   = 0;
        this.cityCount         = 0;
        this.longestRoadLength = 0;

        // Inisialisasi semua resource ke 0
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
        assert type   != null  : "ResourceType tidak boleh null";
        assert amount >  0     : "Amount harus positif, dapat: " + amount;

        resources.merge(type, amount, Integer::sum);
    }

    @Override
    public void removeResource(ResourceType type, int amount) {
        assert type   != null                         : "ResourceType tidak boleh null";
        assert amount >  0                            : "Amount harus positif";
        assert getResourceCount(type) >= amount       :
            "Resource " + type + " tidak cukup: punya " + getResourceCount(type) + ", butuh " + amount;

        resources.put(type, resources.get(type) - amount);
    }

    // ---------------------------------------------------------------
    // VP dari bangunan saja (tidak termasuk kartu spesial & VP rahasia)
    // ---------------------------------------------------------------

    /**
     * Hitung VP yang berasal dari bangunan di papan.
     * Watchtower = 1 VP, Laboratory = 2 VP, Road = 0 VP.
     *
     * Catatan: ScoreManager akan menggabungkan ini dengan VP kartu spesial.
     */
    public int getBuildingVP() {
        return (settlementCount * 1) + (cityCount * 2);
    }

    // ---------------------------------------------------------------
    // Total resource di tangan (untuk cek aturan Nimon Ungu > 7)
    // ---------------------------------------------------------------

    /** Jumlah total semua kartu sumber daya di tangan pemain. */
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

    /** Catat 1 Kartu Penjaga dimainkan. */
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
    // VP Rahasia (Victory Point Cards)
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

    /** Snapshot resource untuk ditampilkan di UI (tidak bisa dimodifikasi). */
    public Map<ResourceType, Integer> getResourceSnapshot() {
        return Collections.unmodifiableMap(new EnumMap<>(resources));
    }

    @Override
    public String toString() {
        return "HumanPlayer{name='" + name + "', color=" + color
                + ", resources=" + getTotalResourceCount()
                + ", buildingVP=" + getBuildingVP() + "}";
    }
}
