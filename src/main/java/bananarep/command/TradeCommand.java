package bananarep.command;

import java.util.Map;

import bananarep.interfaces.GameCommand;
import bananarep.interfaces.Player;
import bananarep.manager.TradeManager;
import bananarep.model.board.ResourceType;

/**
 * Command untuk satu transaksi perdagangan yang sudah disepakati.
 *
 * Mendukung dua mode:
 * * Player Trade : pertukaran resource antar dua pemain (domestic trade)
 * * Bank Trade   : pertukaran resource pemain dengan bank (maritime trade)
 * 
 * Tidak mendukung free-trade
 * Tidak mendukung pertukaran sejenis
 *
 * tidak mendukung undoCmd()
 */
public class TradeCommand implements GameCommand {

    public enum TradeType {
        PLAYER_TRADE,
        BANK_TRADE
    }

    private final TradeType tradeType;
    private final TradeManager tradeManager;

    private final Player offeringPlayer;
    private final Player requestedPlayer; // null jika ke Bank
    
    private final Map<ResourceType, Integer> offerMap;
    private final Map<ResourceType, Integer> requestMap;

    private final ResourceType bankOfferResource;
    private final int bankOfferAmount;
    private final ResourceType bankReceiveResource;
    private final int bankReceiveAmount;
    private final int portRatio;


    public TradeType getTradeType() { return tradeType; }
    public Player getOfferingPlayer() { return offeringPlayer; }
    public Player getRequestedPlayer() { return requestedPlayer; }
    public Map<ResourceType, Integer> getOfferMap() { return offerMap; }
    public Map<ResourceType, Integer> getRequestMap() { return requestMap; }
    public ResourceType getBankOfferResource() { return bankOfferResource; }
    public int getBankOfferAmount() { return bankOfferAmount; }
    public ResourceType getBankReceiveResource(){ return bankReceiveResource; }
    public int getBankReceiveAmount() { return bankReceiveAmount; }
    public int getPortRatio() { return portRatio; }


    /**
     * Buat TradeCommand untuk Player Trade (Domestic Trade)
     *
     * Dipanggil setelah Pemain Aktif dan target sepakat (salah satu pihak memilih Accept)
     *
     * @param tradeManager      manager yang mengeksekusi trade
     * @param offeringPlayer    pemain yang mengajukan penawaran
     * @param requestedPlayer   pemain target yang menerima/memberi resource
     * @param offerMap          map resource yang ditawarkan offeringPlayer
     * @param requestMap        map resource yang diminta offeringPlayer
     */
    public TradeCommand(TradeManager tradeManager,
                        Player offeringPlayer,
                        Player requestedPlayer,
                        Map<ResourceType, Integer> offerMap,
                        Map<ResourceType, Integer> requestMap) {
        assert tradeManager != null : "TradeManager tidak boleh null";
        assert offeringPlayer != null : "OfferingPlayer tidak boleh null";
        assert requestedPlayer != null : "RequestedPlayer tidak boleh null";
        assert offerMap != null && !offerMap.isEmpty() : "offerMap tidak boleh kosong";
        assert requestMap != null && !requestMap.isEmpty() : "requestMap tidak boleh kosong";

        this.tradeType = TradeType.PLAYER_TRADE;
        this.tradeManager = tradeManager;
        this.offeringPlayer = offeringPlayer;
        this.requestedPlayer = requestedPlayer;
        this.offerMap = offerMap;
        this.requestMap = requestMap;

        // Bank field (unused)
        this.bankOfferResource = null;
        this.bankOfferAmount = 0;
        this.bankReceiveResource = null;
        this.bankReceiveAmount = 0;
        this.portRatio = 0;
    }

    /**
     * Buat TradeCommand untuk Bank Trade (Maritime Trade)
     *
     * @param tradeManager        manager yang mengeksekusi trade
     * @param offeringPlayer      pemain yang menjual ke bank
     * @param bankOfferResource   resource yang dijual (harus satu jenis)
     * @param bankOfferAmount     jumlah resource yang dijual
     * @param bankReceiveResource resource yang diterima dari bank
     * @param bankReceiveAmount   jumlah resource yang diterima
     * @param portRatio           rasio pelabuhan: 4 (default), 3 (umum), atau 2 (khusus)
     */
    public TradeCommand(TradeManager tradeManager,
                        Player offeringPlayer,
                        ResourceType bankOfferResource,
                        int bankOfferAmount,
                        ResourceType bankReceiveResource,
                        int bankReceiveAmount,
                        int portRatio) {
        assert tradeManager != null : "TradeManager tidak boleh null";
        assert offeringPlayer != null : "OfferingPlayer tidak boleh null";
        assert bankOfferResource != null : "BankOfferResource tidak boleh null";
        assert bankReceiveResource != null : "BankReceiveResource tidak boleh null";
        assert bankOfferAmount > 0 : "bankOfferAmount harus positif";
        assert bankReceiveAmount > 0 : "bankReceiveAmount harus positif";
        assert portRatio == 2 || portRatio == 3 || portRatio == 4 : "portRatio harus 2, 3, atau 4";

        this.tradeType = TradeType.BANK_TRADE;
        this.tradeManager = tradeManager;
        this.offeringPlayer = offeringPlayer;
        this.bankOfferResource = bankOfferResource;
        this.bankOfferAmount = bankOfferAmount;
        this.bankReceiveResource = bankReceiveResource;
        this.bankReceiveAmount = bankReceiveAmount;
        this.portRatio = portRatio;

        // Player field (unused)
        this.requestedPlayer = null;
        this.offerMap = null;
        this.requestMap = null;
    }

    /**
     * Eksekusi transaksi (Domestic/Maritime Trade)
     * * Melakukan perdagangan berdasarkan current TradeManager
     *
     * @throws TradeManager.IllegalTradeException jika validasi gagal
     */
    @Override
    public void executeCmd() {
        if (tradeType == TradeType.PLAYER_TRADE) {
            tradeManager.acceptPlayerTrade(offeringPlayer,
                                           requestedPlayer,
                                           offerMap,
                                           requestMap);
        } else {
            tradeManager.doMaritimeTrade(offeringPlayer,
                                         bankOfferResource, 
                                         bankOfferAmount,
                                         bankReceiveResource, 
                                         bankReceiveAmount,
                                         portRatio);
        }
    }

    /**
     * Trade tidak mendukung undo, transaksi bersifat final setelah disepakati
     *
     * @throws UnsupportedOperationException
     */
    @Override
    public void undoCmd() {
        throw new UnsupportedOperationException("TradeCommand tidak mendukung undo");
    }
}
