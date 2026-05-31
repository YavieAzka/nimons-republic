package bananarep.model.player;

import bananarep.interfaces.ExperimentCard;
import bananarep.interfaces.GameState;
import bananarep.interfaces.Player;
import bananarep.interfaces.PlayerStrategy;
import bananarep.model.board.ResourceType;

import java.util.*;

public class BotPlayer implements Player {

    private final String name;
    private final PlayerColor color;
    private final PlayerStrategy strategy;

    private int roadCount;
    private int settlementCount;
    private int cityCount;
    private int longestRoadLength;

    private final Map<ResourceType, Integer> resources;

    // ← field kartu cukup dideklarasikan sekali di sini, TIDAK di constructor
    private final List<ExperimentCard> experimentCardsInHand = new ArrayList<>();
    private final Set<ExperimentCard> boughtThisTurn = new HashSet<>();

    private int knightCardsPlayed;
    private boolean hasLongestRoad;
    private boolean hasLargestArmy;
    private int secretVictoryPoints;

    public BotPlayer(String name, PlayerColor color, PlayerStrategy strategy) {
        if (name == null || name.isBlank())
            throw new IllegalArgumentException("Nama bot tidak boleh kosong");
        if (color == null)
            throw new IllegalArgumentException("Warna bot tidak boleh null");
        if (strategy == null)
            throw new IllegalArgumentException("Strategy tidak boleh null — pakai DefaultBotStrategy");

        this.name = name;
        this.color = color;
        this.strategy = strategy;

        this.resources = new EnumMap<>(ResourceType.class);
        for (ResourceType type : ResourceType.values())
            resources.put(type, 0);

        // ← JANGAN inisialisasi experimentCardsInHand dan boughtThisTurn di sini,
        // sudah diinisialisasi di deklarasi field di atas
    }

    // --- Aksi giliran bot ---

    public void executeTurn(GameState state) {
        if (state == null)
            throw new IllegalArgumentException("GameState tidak boleh null");
        strategy.takeTurn(state, this);
    }

    public String getStrategyName() {
        return strategy.getStrategyName();
    }

    // --- Player interface ---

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
        roadCount--;
    }

    @Override
    public void incrementSettlementCount() {
        settlementCount++;
    }

    @Override
    public void decrementSettlementCount() {
        settlementCount--;
    }

    @Override
    public void incrementCityCount() {
        cityCount++;
    }

    @Override
    public void decrementCityCount() {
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
        if (type == null)
            throw new IllegalArgumentException("ResourceType tidak boleh null");
        return resources.getOrDefault(type, 0);
    }

    @Override
    public void addResource(ResourceType type, int amount) {
        if (type == null || amount <= 0)
            throw new IllegalArgumentException("ResourceType tidak boleh null dan amount harus positif");
        resources.merge(type, amount, Integer::sum);
    }

    @Override
    public void removeResource(ResourceType type, int amount) {
        if (type == null || amount <= 0)
            throw new IllegalArgumentException("ResourceType tidak boleh null dan amount harus positif");
        if (getResourceCount(type) < amount)
            throw new IllegalStateException("Bot resource " + type + " tidak cukup: punya "
                    + getResourceCount(type) + ", butuh " + amount);
        resources.put(type, resources.get(type) - amount);
    }

    @Override
    public int getTotalResourceCount() {
        return resources.values().stream().mapToInt(Integer::intValue).sum();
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
        if (amount <= 0)
            throw new IllegalArgumentException("Secret VP harus positif");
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

    // --- Kartu Temuan (Player interface) ---

    @Override
    public List<ExperimentCard> getExperimentCardsInHand() {
        return Collections.unmodifiableList(experimentCardsInHand);
    }

    @Override
    public void addExperimentCardBoughtThisTurn(ExperimentCard card) {
        if (card == null)
            return;
        experimentCardsInHand.add(card);
        boughtThisTurn.add(card);
    }

    @Override
    public boolean removeExperimentCard(ExperimentCard card) {
        boughtThisTurn.remove(card);
        return experimentCardsInHand.remove(card);
    }

    @Override
    public boolean isBoughtThisTurn(ExperimentCard card) {
        return boughtThisTurn.contains(card);
    }

    @Override
    public void clearBoughtThisTurnFlags() {
        boughtThisTurn.clear();
    }

    // --- Util ---

    public PlayerColor getPlayerColor() {
        return color;
    }

    public Map<ResourceType, Integer> getResourceSnapshot() {
        return Collections.unmodifiableMap(new EnumMap<>(resources));
    }

    public int getExperimentCardCount() {
        return experimentCardsInHand.size();
    }

    @Override
    public TradeDecisionResponse decideTrade(Map<ResourceType, Integer> offerMap, Map<ResourceType, Integer> requestMap) {
        // 1. Cek kecukupan sumber daya yang diminta
        for (ResourceType r : ResourceType.values()) {
            int needed = requestMap.getOrDefault(r, 0);
            if (needed > 0 && getResourceCount(r) < needed) {
                return new TradeDecisionResponse(TradeDecisionResponse.Decision.REJECT, null, null);
            }
        }

        // 2. Hitung nilai utilitas transaksi berdasarkan kelangkaan kartu Bot
        int utilityGain = 0;
        for (ResourceType r : ResourceType.values()) {
            int offered = offerMap.getOrDefault(r, 0);
            int requested = requestMap.getOrDefault(r, 0);
            int val = Math.max(1, 5 - getResourceCount(r));
            utilityGain += (offered * val) - (requested * val);
        }

        // 3. Ambil keputusan
        if (utilityGain >= 2) {
            return new TradeDecisionResponse(TradeDecisionResponse.Decision.ACCEPT, null, null);
        } else if (utilityGain < -1) {
            return new TradeDecisionResponse(TradeDecisionResponse.Decision.REJECT, null, null);
        } else {
            Map<ResourceType, Integer> counterOfferMap = new EnumMap<>(ResourceType.class);
            Map<ResourceType, Integer> counterRequestMap = new EnumMap<>(ResourceType.class);

            for (ResourceType r : ResourceType.values()) {
                counterOfferMap.put(r, requestMap.getOrDefault(r, 0));
                counterRequestMap.put(r, offerMap.getOrDefault(r, 0));
            }

            // Tingkatkan counter-offer untuk Bot, minta tambahan 1 resource langka
            ResourceType bestToReceive = null;
            int maxVal = -1;
            for (ResourceType r : ResourceType.values()) {
                if (counterRequestMap.getOrDefault(r, 0) > 0) {
                    int val = Math.max(1, 5 - getResourceCount(r));
                    if (val > maxVal) {
                        maxVal = val;
                        bestToReceive = r;
                    }
                }
            }

            if (bestToReceive != null) {
                counterRequestMap.put(bestToReceive, counterRequestMap.get(bestToReceive) + 1);
            } else {
                // Alternatif: Kurangi 1 dari resource yang diberikan bot jika jumlahnya > 1
                ResourceType bestToReduce = null;
                int minVal = 999;
                for (ResourceType r : ResourceType.values()) {
                    if (counterOfferMap.getOrDefault(r, 0) > 1) {
                        int val = Math.max(1, 5 - getResourceCount(r));
                        if (val < minVal) {
                            minVal = val;
                            bestToReduce = r;
                        }
                    }
                }
                if (bestToReduce != null) {
                    counterOfferMap.put(bestToReduce, counterOfferMap.get(bestToReduce) - 1);
                }
            }

            return new TradeDecisionResponse(TradeDecisionResponse.Decision.COUNTER, counterOfferMap, counterRequestMap);
        }
    }

    @Override
    public String toString() {
        return "BotPlayer{name='" + name + "', strategy=" + strategy.getStrategyName()
                + ", color=" + color + ", buildingVP=" + getBuildingVP() + "}";
    }
}