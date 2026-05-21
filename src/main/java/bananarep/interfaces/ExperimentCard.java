package bananarep.interfaces;

public interface  ExperimentCard {
    public String getCardName();
    public  String getDescription() ;
    public void applyEffect(GameState state, Player player);
}
