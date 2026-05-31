package bananarep.interfaces;

import bananarep.model.board.ResourceType;
import bananarep.model.player.PlayerColor;
import java.util.List;

public interface Player {
    // Identitas
    String getName();

    PlayerColor getColor();
    
    PlayerColor getPlayerColor();

    // Hitung bangunan
    int getRoadCount();

    int getSettlementCount();

    int getCityCount();

    void incrementRoadCount();

    void decrementRoadCount();

    void incrementSettlementCount();

    void decrementSettlementCount();

    void incrementCityCount();

    void decrementCityCount();

    // Sumber daya
    int getResourceCount(ResourceType type);

    void removeResource(ResourceType type, int amount);

    void addResource(ResourceType type, int amount);

    int getTotalResourceCount(); // ← TAMBAHAN: hilangkan instanceof di RobberManager

    // Longest Road
    int getLongestRoadLength();

    void setLongestRoadLength(int length);

    boolean hasLongestRoad();

    void setHasLongestRoad(boolean has);

    // Largest Army
    int getKnightCardsPlayed();

    void playKnightCard();

    boolean hasLargestArmy();

    void setHasLargestArmy(boolean has);

    // VP
    int getBuildingVP();
    
    int getWatchtowerVP();
    
    int getLaboratoryVP();

    int getSecretVictoryPoints();

    void addSecretVP(int amount);

    // ── Kartu Temuan ────────────────────────────────────────────────
    // TAMBAHAN: semua method kartu masuk interface agar CardManager
    // tidak perlu instanceof HumanPlayer

    /** Semua kartu di tangan pemain (unmodifiable). */
    List<ExperimentCard> getExperimentCardsInHand();

    /** Tambah kartu ke tangan, tandai sebagai baru dibeli giliran ini. */
    void addExperimentCardBoughtThisTurn(ExperimentCard card);

    /** Hapus kartu dari tangan (saat dimainkan). */
    boolean removeExperimentCard(ExperimentCard card);

    /** True jika kartu ini baru dibeli di giliran yang sedang berjalan. */
    boolean isBoughtThisTurn(ExperimentCard card);

    /** Reset flag baru-dibeli di akhir giliran. */
    void clearBoughtThisTurnFlags();

    /** Evaluasi proposal trading domestik untuk BotPlayer. Mengembalikan null untuk pemain manusia. */
    default bananarep.model.player.TradeDecisionResponse decideTrade(
            java.util.Map<bananarep.model.board.ResourceType, Integer> offerMap,
            java.util.Map<bananarep.model.board.ResourceType, Integer> requestMap) {
        return null;
    }
}