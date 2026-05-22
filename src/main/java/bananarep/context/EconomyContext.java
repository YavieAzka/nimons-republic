package bananarep.context;

import bananarep.model.board.ResourceType;
import java.util.EnumMap;
import java.util.Map;

public class EconomyContext {
    private static final int INITIAL_BANK = 19;
    private final Map<ResourceType, Integer> bank;

    public EconomyContext() {
        bank = new EnumMap<>(ResourceType.class);
        for (ResourceType r : ResourceType.values()) {
            bank.put(r, INITIAL_BANK);
        }
    }

    public int getBankAmount(ResourceType type) { return bank.getOrDefault(type, 0); }

    public boolean bankHas(ResourceType type, int amount) {
        return getBankAmount(type) >= amount;
    }

    public void takeFromBank(ResourceType type, int amount) {
        bank.merge(type, -amount, Integer::sum);
    }

    public void returnToBank(ResourceType type, int amount) {
        bank.merge(type, amount, Integer::sum);
    }

    public Map<ResourceType, Integer> getBankSnapshot() {
        return new EnumMap<>(bank);
    }
}