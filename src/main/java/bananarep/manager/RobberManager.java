package bananarep.manager;

import bananarep.context.BoardContext;
import bananarep.context.EconomyContext;
import bananarep.context.PlayerContext;
import bananarep.infra.GameEvent;
import bananarep.infra.GameEventBus;
import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.ResourceType;
import bananarep.model.player.HumanPlayer;

import java.util.*;

/**
 * Mengelola semua hal terkait PurpleNimon (robber).
 */
public class RobberManager {

    private final Board board;
    private final BoardContext boardContext;
    private final PlayerContext playerContext;
    private final EconomyContext economyContext;

    public RobberManager(Board board,
            BoardContext boardContext,
            PlayerContext playerContext,
            EconomyContext economyContext) {
        this.board = board;
        this.boardContext = boardContext;
        this.playerContext = playerContext;
        this.economyContext = economyContext;
    }

    // --- moveRobber & getCurrentRobberTile ---

    public HexTile getCurrentRobberTile() {
        return boardContext.getTileById(boardContext.getRobberHexId());
    }

    public void moveRobber(HexTile targetTile) {
        assert targetTile != null : "Target tile tidak boleh null";
        HexTile current = getCurrentRobberTile();
        assert current == null || current.getId() != targetTile.getId()
                : "PurpleNimon tidak bisa tetap di tile yang sama";
        boardContext.setRobberHexId(targetTile.getId());
        GameEventBus.getInstance().publish(
                new GameEvent(GameEvent.EventType.ROBBER_MOVED,
                        "SYSTEM", String.valueOf(targetTile.getId())));
    }

    // --- getStealCandidates ---

    public List<Player> getStealCandidates(HexTile targetTile, Player thief) {
        assert targetTile != null : "Target tile tidak boleh null";
        List<Player> candidates = new ArrayList<>();
        for (Intersection intersection : board.getIntersectionsOfTile(targetTile)) {
            if (intersection.isEmpty())
                continue;
            Player owner = intersection.getBuilding().getOwner();
            if (owner == null || owner.equals(thief))
                continue;
            boolean hasResource = false;
            for (ResourceType r : ResourceType.values()) {
                if (owner.getResourceCount(r) > 0) {
                    hasResource = true;
                    break;
                }
            }
            if (hasResource && !candidates.contains(owner)) {
                candidates.add(owner);
            }
        }
        return candidates;
    }

    // --- stealRandom ---

    public void stealRandom(Player thief, Player victim) {
        assert thief != null && victim != null : "Thief dan victim tidak boleh null";
        assert !thief.equals(victim) : "Tidak bisa mencuri dari diri sendiri";

        // Kumpulkan semua resource yang dimiliki victim
        List<ResourceType> available = new ArrayList<>();
        for (ResourceType r : ResourceType.values()) {
            int count = victim.getResourceCount(r);
            for (int i = 0; i < count; i++)
                available.add(r);
        }

        if (available.isEmpty())
            return; // victim tidak punya resource

        // Pilih 1 secara acak
        ResourceType chosen = available.get(new Random().nextInt(available.size()));
        victim.removeResource(chosen, 1);
        thief.addResource(chosen, 1);

        GameEventBus.getInstance().publish(
                new GameEvent(GameEvent.EventType.RESOURCE_STOLEN,
                        thief.getName(),
                        new GameEvent.ResourceStolenPayload(
                                thief.getName(), victim.getName(), chosen.name())));
    }

    // --- getDiscardRequirements ---

    public Map<Player, Integer> getDiscardRequirements() {
        Map<Player, Integer> requirements = new LinkedHashMap<>();
        for (Player p : playerContext.getAllPlayers()) {
            int total = getTotalResourceCount(p);
            if (total > 7) {
                requirements.put(p, total / 2); // floor(total/2)
            }
        }
        return requirements;
    }

    // --- executeDiscard ---

    public void executeDiscard(Player player, Map<ResourceType, Integer> toDiscard) {
        assert player != null : "Player tidak boleh null";
        assert toDiscard != null && !toDiscard.isEmpty() : "Discard map tidak boleh kosong";

        int totalDiscard = toDiscard.values().stream().mapToInt(Integer::intValue).sum();
        int required = getTotalResourceCount(player) / 2;
        assert totalDiscard == required
                : "Jumlah discard harus " + required + ", dapat " + totalDiscard;

        for (Map.Entry<ResourceType, Integer> entry : toDiscard.entrySet()) {
            if (entry.getValue() <= 0)
                continue;
            player.removeResource(entry.getKey(), entry.getValue());
            economyContext.returnToBank(entry.getKey(), entry.getValue());
        }
    }

    // --- handleKnightCard ---

    public void handleKnightCard(Player player, HexTile targetTile) {
        assert player != null && targetTile != null : "Player dan targetTile tidak boleh null";
        moveRobber(targetTile);
        GameEventBus.getInstance().publish(
                new GameEvent(GameEvent.EventType.KNIGHT_PLAYED, player.getName(),
                        new GameEvent.KnightPlayedPayload(
                                player.getName(),
                                String.valueOf(targetTile.getId()),
                                null)));
    }

    // --- Helper ---

    private int getTotalResourceCount(Player player) {
        if (player instanceof HumanPlayer) {
            return ((HumanPlayer) player).getTotalResourceCount();
        }
        // Fallback untuk BotPlayer atau implementasi lain
        int total = 0;
        for (ResourceType r : ResourceType.values()) {
            total += player.getResourceCount(r);
        }
        return total;
    }
}