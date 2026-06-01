package bananarep.plugin;

import bananarep.interfaces.ExperimentCard;
import bananarep.model.card.Deck;

public class CardPluginLoader extends PluginLoader {

    private final Deck deck;

    public CardPluginLoader(Deck deck) {
        this.deck = deck;
    }

    @SuppressWarnings("unchecked")
    @Override
    public ExperimentCard load(String jarPath, String className) throws PluginLoadException {
        Object instance = loadClass(jarPath, className);

        if (!(instance instanceof ExperimentCard)) {
            throw new PluginLoadException(
                    "Kelas " + className + " tidak mengimplementasikan ExperimentCard");
        }

        ExperimentCard card = (ExperimentCard) instance;
        deck.addPluginCard(card);
        bananarep.infra.GameFacade.getInstance().logAction(
                "Plugin card loaded: " + card.getCardName() + " added to the deck.");
        return card;
    }
}
