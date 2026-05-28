package bananarep.cli;

import bananarep.interfaces.Player;
import bananarep.manager.ScoreManager;
import bananarep.model.board.Board;
import bananarep.model.board.HexTile;
import bananarep.model.board.Intersection;
import bananarep.model.board.ResourceType;
import bananarep.model.board.TerrainType;
import bananarep.model.player.PlayerColor;

import java.util.List;

public class CliRenderer {

    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String BLUE = "\u001B[34m";
    private static final String CYAN = "\u001B[36m";
    private static final String WHITE = "\u001B[37m";

    public static void printSeparator() {
        System.out.println(CYAN + "=".repeat(60) + RESET);
    }

    public static void printHeader(String title) {
        printSeparator();
        System.out.println(BOLD + "  " + title + RESET);
        printSeparator();
    }

    public static void printPlayerStatus(List<Player> players, ScoreManager scoreManager) {
        System.out.println(BOLD + "\n  -- STATUS PEMAIN --" + RESET);
        for (Player p : players) {
            String cc = colorOf(p.getColor());
            int vp = scoreManager.getTotalVP(p);
            System.out.printf("  %s%-12s%s VP:%-3d Jalan:%-3d Pos:%-2d Lab:%-2d Knight:%-2d%n",
                    cc + BOLD, p.getName(), RESET,
                    vp, p.getRoadCount(), p.getSettlementCount(),
                    p.getCityCount(), p.getKnightCardsPlayed());
            System.out.print("         Sumber daya: ");
            for (ResourceType r : ResourceType.values()) {
                int cnt = p.getResourceCount(r);
                if (cnt > 0)
                    System.out.printf("%s=%d ", r.name().substring(0, 2), cnt);
            }
            System.out.printf(" | Kartu: %d%n", p.getExperimentCardsInHand().size());
        }
    }

    public static void printCurrentPlayer(Player player, int turnNumber) {
        String cc = colorOf(player.getColor());
        System.out.println("\n" + BOLD + cc
                + "  > Giliran #" + turnNumber + ": " + player.getName() + RESET);
    }

    public static void printBoardSummary(Board board) {
        System.out.println(BOLD + "\n  -- PAPAN (tile) --" + RESET);
        System.out.printf("  %-4s %-14s %-6s %-8s%n", "ID", "Terrain", "Token", "Robber");
        for (HexTile tile : board.getAllTiles()) {
            String robber = tile.getHasRobber() ? RED + "YA" + RESET : "-";
            System.out.printf("  %-4d %-14s %-6d %s%n",
                    tile.getId(), terrainName(tile.getTerrain()), tile.getNumToken(), robber);
        }
    }

    public static void printIntersections(Board board) {
        System.out.println(BOLD + "\n  -- BANGUNAN DI PAPAN --" + RESET);
        boolean any = false;
        for (Intersection i : board.getAllIntersections()) {
            if (!i.isEmpty()) {
                Player owner = i.getBuilding().getOwner();
                String cc = owner != null ? colorOf(owner.getColor()) : WHITE;
                System.out.printf("  Persimpangan %3d: %s%s (%s)%s%n",
                        i.getId(), cc,
                        i.getBuilding().getClass().getSimpleName(),
                        owner != null ? owner.getName() : "?",
                        RESET);
                any = true;
            }
        }
        if (!any)
            System.out.println("  (belum ada bangunan)");
    }

    public static void printActionMenu(boolean hasRolled, boolean isSetup) {
        System.out.println(BOLD + "\n  -- AKSI --" + RESET);
        if (isSetup) {
            System.out.println("  [s <id>] Tempatkan Pos Pantau di persimpangan");
            System.out.println("  [r <id>] Tempatkan Pipa di path");
            return;
        }
        if (!hasRolled) {
            System.out.println("  [d]      Lempar dadu (acak)");
            System.out.println("  [d <n1> <n2>]  Lempar dadu manual");
        } else {
            System.out.println("  [b <id>] Bangun Pipa Transportasi di path");
            System.out.println("  [w <id>] Bangun Pos Pantau di persimpangan");
            System.out.println("  [u <id>] Upgrade Pos Pantau -> Laboratorium");
            System.out.println("  [c]      Beli Kartu Temuan");
            System.out.println("  [k <n>]  Mainkan kartu ke-n di tangan");
            System.out.println("  [e]      Akhiri giliran");
        }
        System.out.println("  [i]      Info papan & bangunan");
        System.out.println("  [p]      Status semua pemain");
        System.out.println("  [q]      Keluar");
    }

    public static void printDiceResult(int die1, int die2) {
        System.out.println(BOLD + YELLOW
                + "\n  Dadu: [" + die1 + "] + [" + die2 + "] = " + (die1 + die2) + RESET);
    }

    public static void printRobberActivated() {
        System.out.println(RED + BOLD + "\n  !! Dadu 7! PurpleNimon Aktif!" + RESET);
    }

    public static void printVictory(Player winner, int vp) {
        printSeparator();
        System.out.println(BOLD + YELLOW + "  MENANG! " + winner.getName() + " dengan " + vp + " VP!" + RESET);
        printSeparator();
    }

    public static void printError(String msg) {
        System.out.println(RED + "  [!] " + msg + RESET);
    }

    public static void printInfo(String msg) {
        System.out.println(CYAN + "  " + msg + RESET);
    }

    private static String colorOf(PlayerColor color) {
        if (color == null)
            return WHITE;
        return switch (color) {
            case RED -> RED;
            case BLUE -> BLUE;
            case GREEN -> GREEN;
            case YELLOW -> YELLOW;
            default -> WHITE;
        };
    }

    private static String terrainName(TerrainType t) {
        return switch (t) {
            case FOREST -> "Hutan (Kayu)";
            case HILL -> "Bukit (Bata)";
            case FIELD -> "Ladang (Gandum)";
            case MOUNTAIN -> "Pegunungan (Bijih)";
            case BANANAGARDEN -> "Kebun Pisang";
            case DESERT -> "Gurun";
        };
    }
}
