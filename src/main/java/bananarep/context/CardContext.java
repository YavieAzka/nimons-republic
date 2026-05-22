package bananarep.context;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class CardContext {
    private final Deque<String> drawPile;   // sementara String @orang4 setelah selesai card baru diganti
    private final Deque<String> discardPile;
    private int knightCardsPlayed;         
    private String longestRoadOwner;        
    private String largestArmyOwner;        

    public CardContext(List<String> initDeck) {
        this.drawPile = new ArrayDeque<>(initDeck);
        this.discardPile = new ArrayDeque<>();
    }

    public String drawCard() {
        return drawPile.isEmpty() ? null : drawPile.poll();
    }

    public void discard(String card) { discardPile.push(card); }

    public boolean isDeckEmpty() { return drawPile.isEmpty(); }
    public int getDeckSize() { return drawPile.size(); }

    public String getLongestRoadOwner() { return longestRoadOwner; }
    public void setLongestRoadOwner(String name) { this.longestRoadOwner = name; }

    public String getLargestArmyOwner() { return largestArmyOwner; }
    public void setLargestArmyOwner(String name) { this.largestArmyOwner = name; }

    public int getKnightCardsPlayed() { return knightCardsPlayed; }
    public void incrementKnightCards() { this.knightCardsPlayed++; }
}