package bananarep.context;

import bananarep.interfaces.Player;
import bananarep.model.player.PlayerColor;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class PlayerContext {
    private final List<Player> players;
    private final Map<String, Player> playerByName;
    private final Map<PlayerColor, Player> playerByColor;

    public PlayerContext(List<Player> players) {
        this.players = players;
        this.playerByName = players.stream()
                .collect(Collectors.toMap(Player::getName, p -> p));
        this.playerByColor = players.stream()
                .collect(Collectors.toMap(Player::getColor, p -> p));
    }

    public List<Player> getAllPlayers() { return players; }

    public Player getPlayerByName(String name) { return playerByName.get(name); }

    public Player getPlayerByColor(PlayerColor color) { return playerByColor.get(color); }

    public int getPlayerCount() { return players.size(); }
}