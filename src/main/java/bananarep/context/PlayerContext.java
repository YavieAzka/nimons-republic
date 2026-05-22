package bananarep.context;

import bananarep.interfaces.Player;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class PlayerContext {
    private final List<Player> players;
    private final Map<String, Player> playerByName;

    public PlayerContext(List<Player> players) {
        this.players = players;
        this.playerByName = players.stream()
                .collect(Collectors.toMap(Player::getName, p -> p));
    }

    public List<Player> getAllPlayers() { return players; }

    public Player getPlayerByName(String name) { return playerByName.get(name); }

    public int getPlayerCount() { return players.size(); }
}