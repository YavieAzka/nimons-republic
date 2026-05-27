package bananarep.exception;

public class BuildException extends RuntimeException {

    public enum Reason {
        INSUFFICIENT_RESOURCES,
        NOT_CONNECTED,
        DISTANCE_RULE_VIOLATED,
        PATH_OCCUPIED,
        INTERSECTION_OCCUPIED,
        MAX_BUILDINGS_REACHED,
        UPGRADE_REQUIRED, // Laboratorium harus upgrade dari Pos Pantau
        NOT_A_SETTLEMENT, // Target bukan Pos Pantau (tidak bisa di-upgrade)
        WRONG_OWNER, // Bangunan bukan milik pemain ini
        DECK_EMPTY, // Deck Kartu Temuan habis
        INVALID_DISCARD,
        INVALID_ROBBER_MOVE
    }

    private final Reason reason;

    public BuildException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}