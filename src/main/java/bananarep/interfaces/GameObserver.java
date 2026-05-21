package bananarep.interfaces;
import bananarep.infra.GameEvent;

public interface  GameObserver {
    public void onGameEvent(GameEvent gameEvent);
}
