package bananarep.infra;

import bananarep.context.*;
import bananarep.model.board.Board;
import bananarep.model.card.Deck;

/**
 * Service untuk menyimpan dan memuat state permainan (Save/Load).
 * Diimplementasikan oleh Orang 5.
 */
public class SaveLoadService {

    public void save(String filePath,
                     TurnContext turnContext,
                     BoardContext boardContext,
                     PlayerContext playerContext,
                     EconomyContext economyContext,
                     CardContext cardContext,
                     Board board,
                     Deck deck) {
        // TODO: Implementasi serialisasi seluruh game state ke JSON (Gson/Jackson)
        System.out.println("[SaveLoadService] Menyimpan game state ke: " + filePath);
    }

    public void load(String filePath) {
        // TODO: Implementasi deserialisasi game state dari JSON
        // Setelah load selesai, rekonstruksi semua context dan manager di GameFacade
        System.out.println("[SaveLoadService] Memuat game state dari: " + filePath);
    }
}
