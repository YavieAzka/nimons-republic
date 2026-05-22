package bananarep.infra;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class GameEventBus {

    // Singleton
    private static volatile GameEventBus instance;
    private GameEventBus() {}
    public static GameEventBus getInstance() {
        if (instance == null) {
            synchronized (GameEventBus.class) {
                if (instance == null) instance = new GameEventBus();
            }
        }
        return instance;
    }

    // ConcurrentHashMap + CopyOnWriteArrayList → aman dari background thread (timer, dll.)
    private final Map<GameEvent.EventType, CopyOnWriteArrayList<Consumer<GameEvent>>> subscribers =
            new ConcurrentHashMap<>();

    /** Subscribe ke satu EventType. Simpan token untuk unsubscribe nanti. */
    public SubscriptionToken subscribe(GameEvent.EventType type, Consumer<GameEvent> handler) {
        Objects.requireNonNull(type,    "EventType tidak boleh null");
        Objects.requireNonNull(handler, "handler tidak boleh null");
        subscribers.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(handler);
        return new SubscriptionToken(type, handler);
    }

    /** Subscribe ke banyak EventType sekaligus dengan handler yang sama. */
    public List<SubscriptionToken> subscribeAll(Collection<GameEvent.EventType> types,
                                                Consumer<GameEvent> handler) {
        List<SubscriptionToken> tokens = new ArrayList<>();
        for (GameEvent.EventType type : types) tokens.add(subscribe(type, handler));
        return tokens;
    }

    /** Batalkan subscription. Panggil saat controller di-dispose agar tidak memory leak. */
    public void unsubscribe(SubscriptionToken token) {
        if (token == null) return;
        CopyOnWriteArrayList<Consumer<GameEvent>> list = subscribers.get(token.type);
        if (list != null) list.remove(token.handler);
    }

    public void unsubscribeAll(Collection<SubscriptionToken> tokens) {
        if (tokens != null) tokens.forEach(this::unsubscribe);
    }

    /** Dispatch event ke semua subscriber. Error di satu handler tidak menghentikan yang lain. */
    public void publish(GameEvent event) {
        Objects.requireNonNull(event, "GameEvent tidak boleh null");
        CopyOnWriteArrayList<Consumer<GameEvent>> handlers = subscribers.get(event.getType());
        if (handlers == null || handlers.isEmpty()) return;
        for (Consumer<GameEvent> handler : handlers) {
            try {
                handler.accept(event);
            } catch (Exception e) {
                System.err.println("[GameEventBus] Handler error: " + event.getType() + " — " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    /** Reset semua subscriber — panggil saat game baru / load game. */
    public void clearAll() { subscribers.clear(); }

    /** Jumlah subscriber untuk suatu event (debugging). */
    public int subscriberCount(GameEvent.EventType type) {
        CopyOnWriteArrayList<Consumer<GameEvent>> list = subscribers.get(type);
        return list == null ? 0 : list.size();
    }

    /** Token untuk unsubscribe. Simpan sebagai field di controller. */
    public static final class SubscriptionToken {
        private final GameEvent.EventType type;
        private final Consumer<GameEvent> handler;
        private SubscriptionToken(GameEvent.EventType type, Consumer<GameEvent> handler) {
            this.type = type; this.handler = handler;
        }
        public GameEvent.EventType getType() { return type; }
    }
}