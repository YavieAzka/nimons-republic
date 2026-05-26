package bananarep.model.build;

/**
 * Value object yang dikembalikan BuildManager setelah operasi berhasil.
 *
 * Membawa informasi ringkas tentang apa yang baru dibangun sehingga
 * layer UI / controller bisa memperbarui tampilan tanpa perlu query ulang.
 */
public class BuildResult {

    public enum Type {
        ROAD,
        SETTLEMENT,
        CITY,
        DEVELOPMENT_CARD
    }

    private final Type   type;
    private final int    targetId;   // pathId atau intersectionId yang dibangun
    private final String ownerName;

    public BuildResult(Type type, int targetId, String ownerName) {
        this.type      = type;
        this.targetId  = targetId;
        this.ownerName = ownerName;
    }

    public Type   getType()      { return type; }
    public int    getTargetId()  { return targetId; }
    public String getOwnerName() { return ownerName; }

    @Override
    public String toString() {
        return "BuildResult{type=" + type + ", targetId=" + targetId
             + ", owner=" + ownerName + "}";
    }
}