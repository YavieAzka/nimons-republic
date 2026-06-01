package bananarep.infra;

import java.time.Instant;

public final class GameEvent {

    public enum EventType {
        // Giliran
        TURN_STARTED, TURN_ENDED,
        TIMER_TICK, TIMER_EXPIRED, // TIMER_TICK payload = sisa detik (Integer)

        // Dadu
        DICE_ROLLED, // payload = total (Integer)
        DICE_SEVEN_ROLLED, // payload = 7, aktifkan Nimon Ungu

        // Sumber daya
        RESOURCE_PRODUCED, // payload = ResourceProducedPayload
        PRODUCTION_SUMMARY, // payload = ProductionSummaryPayload
        RESOURCE_STOLEN, // payload = ResourceStolenPayload
        RESOURCE_DISCARDED, // payload = ResourceDiscardedPayload
        BANK_SHORTAGE, // payload = ResourceType

        // Pembangunan
        ROAD_BUILT, // payload = pathId (String)
        SETTLEMENT_BUILT, // payload = intersectionId (String)
        CITY_BUILT, // payload = intersectionId (String)

        // Kartu
        DEV_CARD_BOUGHT, DEV_CARD_PLAYED, // DEV_CARD_PLAYED payload = nama kartu
        KNIGHT_ACTIVATED,
        KNIGHT_PLAYED, // payload = KnightPlayedPayload
        MONOPOLY_PLAYED, // payload = nama resource
        ROAD_BUILDING_PLAYED,

        // Nimon Ungu
        ROBBER_MOVED, // payload = hexId (String)

        // Perdagangan
        TRADE_PROPOSED, // payload = TradeOffer
        TRADE_ACCEPTED, TRADE_REJECTED, TRADE_COUNTER,
        MARITIME_TRADE_DONE,

        // Kartu Spesial
        LONGEST_ROAD_CLAIMED, // payload = nama pemain baru
        LARGEST_ARMY_CLAIMED, // payload = nama pemain baru

        // Sistem
        VICTORY_DECLARED, // payload = nama pemenang
        GAME_SAVED, GAME_LOADED,
        PLUGIN_LOADED, // payload = nama plugin
    }

    private final EventType type;
    private final String source; // nama pemain / "SYSTEM"
    private final Object payload; // bisa null
    private final Instant timestamp;

    public GameEvent(EventType type, String source, Object payload) {
        if (type == null)
            throw new IllegalArgumentException("EventType tidak boleh null");
        if (source == null)
            throw new IllegalArgumentException("source tidak boleh null");
        this.type = type;
        this.source = source;
        this.payload = payload;
        this.timestamp = Instant.now();
    }

    public GameEvent(EventType type, String source) {
        this(type, source, null);
    }

    public EventType getType() {
        return type;
    }

    public String getSource() {
        return source;
    }

    public Object getPayload() {
        return payload;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public <T> T getPayloadAs(Class<T> clazz) {
        return clazz.cast(payload);
    }

    @Override
    public String toString() {
        return String.format("GameEvent[%s | src=%s | payload=%s | ts=%s]",
                type, source, payload, timestamp);
    }

    // --- Payload classes ---

    public static final class ResourceProducedPayload {
        public final String playerName;
        public final String resourceType;
        public final int amount;

        public ResourceProducedPayload(String playerName, String resourceType, int amount) {
            this.playerName = playerName;
            this.resourceType = resourceType;
            this.amount = amount;
        }
    }

    public static final class ProductionSummaryPayload {
        public final java.util.Map<String, java.util.Map<String, Integer>> distribution;

        public ProductionSummaryPayload(java.util.Map<String, java.util.Map<String, Integer>> distribution) {
            this.distribution = distribution;
        }
    }

    public static final class ResourceStolenPayload {
        public final String thief, victim, resourceType;

        public ResourceStolenPayload(String thief, String victim, String resourceType) {
            this.thief = thief;
            this.victim = victim;
            this.resourceType = resourceType;
        }
    }

    public static final class ResourceDiscardedPayload {
        public final String playerName;
        public final int totalDiscarded;

        public ResourceDiscardedPayload(String playerName, int totalDiscarded) {
            this.playerName = playerName;
            this.totalDiscarded = totalDiscarded;
        }
    }

    public static final class KnightPlayedPayload {
        public final String playerName, targetHex, stolenFrom; // stolenFrom bisa null

        public KnightPlayedPayload(String playerName, String targetHex, String stolenFrom) {
            this.playerName = playerName;
            this.targetHex = targetHex;
            this.stolenFrom = stolenFrom;
        }
    }
}