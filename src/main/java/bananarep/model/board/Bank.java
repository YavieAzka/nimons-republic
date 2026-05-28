package bananarep.model.board;

import bananarep.context.EconomyContext;

public class Bank implements bananarep.interfaces.Bank {
    private final EconomyContext economyContext;

    public Bank(EconomyContext economyContext) {
        this.economyContext = economyContext;
    }

    @Override
    public boolean hasResource(ResourceType type, int amount) {
        return economyContext.bankHas(type, amount);
    }

    @Override
    public void takeResource(ResourceType type, int amount) {
        economyContext.takeFromBank(type, amount);
    }

    @Override
    public void returnResource(ResourceType type, int amount) {
        economyContext.returnToBank(type, amount);
    }

    @Override
    public int getStock(ResourceType type) {
        return economyContext.getBankAmount(type);
    }
}
