package bananarep.manager;

import bananarep.context.BoardContext;
import bananarep.context.EconomyContext;
import bananarep.context.PlayerContext;
import bananarep.exception.BuildException;
import bananarep.exception.BuildException.Reason;
import bananarep.infra.GameEvent;
import bananarep.infra.GameEventBus;
import bananarep.interfaces.Player;
import bananarep.model.board.Board;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.ResourceType;

import java.util.*;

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

    public HexTile getCurrentRobberTile() {
        return boardContext.getTileById(boardContext.getRobberHexId());
    }

    public void moveRobber(HexTile targetTile) {
        if (targetTile == null)
            throw new IllegalArgumentException("Target tile tidak boleh null");

        HexTile current = getCurrentRobberTile();
        if (current != null && current.getId() == targetTile.getId())
            throw new BuildException(Reason.INVALID_ROBBER_MOVE,
                    "PurpleNimon tidak bisa tetap di tile yang sama (tile " + targetTile.getId() + ").");

        boardContext.setRobberHexId(targetTile.getId());
        GameEventBus.getInstance().publish(
                new GameEvent(GameEvent.EventType.ROBBER_MOVED,
                        "SYSTEM", String.valueOf(targetTile.getId())));
    }

    public List<Player> getStealCandidates(HexTile targetTile, Player thief) {
        if (targetTile == null)
            throw new IllegalArgumentException("Target tile tidak boleh null");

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
            if (hasResource && !candidates.contains(owner))
                candidates.add(owner);
        }
        return candidates;
    }

    public void stealRandom(Player thief, Player victim) {
        if (thief == null || victim == null)
            throw new IllegalArgumentException("Thief dan victim tidak boleh null");
        if (thief.equals(victim))
            throw new IllegalArgumentException("Tidak bisa mencuri dari diri sendiri");

        List<ResourceType> available = new ArrayList<>();
        for (ResourceType r : ResourceType.values()) {
            int count = victim.getResourceCount(r);
            for (int i = 0; i < count; i++)
                available.add(r);
        }
        if (available.isEmpty())
            return;

        ResourceType chosen = available.get(new Random().nextInt(available.size()));
        victim.removeResource(chosen, 1);
        thief.addResource(chosen, 1);

        GameEventBus.getInstance().publish(
                new GameEvent(GameEvent.EventType.RESOURCE_STOLEN,
                        thief.getName(),
                        new GameEvent.ResourceStolenPayload(
                                thief.getName(), victim.getName(), chosen.name())));
    }

    public Map<Player, Integer> getDiscardRequirements() {
        Map<Player, Integer> requirements = new LinkedHashMap<>();
        for (Player p : playerContext.getAllPlayers()) {
            int total = p.getTotalResourceCount(); // tidak perlu instanceof lagi
            if (total > 7)
                requirements.put(p, total / 2);
        }
        return requirements;
    }

    public void executeDiscard(Player player, Map<ResourceType, Integer> toDiscard) {
        if (player == null)
            throw new IllegalArgumentException("Player tidak boleh null");
        if (toDiscard == null || toDiscard.isEmpty())
            throw new IllegalArgumentException("Discard map tidak boleh kosong");

        int totalDiscard = toDiscard.values().stream().mapToInt(Integer::intValue).sum();
        int required = player.getTotalResourceCount() / 2; // tidak perlu instanceof

        // ← INI yang diganti dari assert → exception proper
        if (totalDiscard != required)
            throw new BuildException(Reason.INVALID_DISCARD,
                    "Jumlah discard harus " + required + ", dapat " + totalDiscard + ".");

        for (Map.Entry<ResourceType, Integer> entry : toDiscard.entrySet()) {
            if (entry.getValue() <= 0)
                continue;
            player.removeResource(entry.getKey(), entry.getValue());
            economyContext.returnToBank(entry.getKey(), entry.getValue());
        }
    }

    public void handleKnightCard(Player player, HexTile targetTile) {
        if (player == null || targetTile == null)
            throw new IllegalArgumentException("Player dan targetTile tidak boleh null");
        moveRobber(targetTile);
        GameEventBus.getInstance().publish(
                new GameEvent(GameEvent.EventType.KNIGHT_PLAYED, player.getName(),
                        new GameEvent.KnightPlayedPayload(
                                player.getName(),
                                String.valueOf(targetTile.getId()),
                                null)));
    }
}