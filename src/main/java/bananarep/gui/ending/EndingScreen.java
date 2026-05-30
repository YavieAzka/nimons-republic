package bananarep.gui.ending;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import bananarep.gui.SceneManager;
import bananarep.gui.assets.FontLoader;
import bananarep.gui.base.AnimatedScreen;
import bananarep.gui.components.BananaButton;
import bananarep.interfaces.Player;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeType;
import javafx.scene.text.Text;
import javafx.util.Duration;

public class EndingScreen extends AnimatedScreen {

    private FireworkCanvas canvas;
    private List<Player> players = FakePlayerFactory.build();

    private MediaPlayer oceanPlayer;
    private AudioClip   fireworkClip;
    private long        lastFireworkSound = 0;

    private VBox leaderboardContent;

    public EndingScreen() {
        this(FakePlayerFactory.build());
    }

    public EndingScreen(List<Player> players) {
        super(new StackPane());
        this.players = (players != null && !players.isEmpty())
            ? players : FakePlayerFactory.build();
        
        // Refresh UI because super() called buildUI() before this.players was set
        ((StackPane) root).getChildren().clear();
        buildUI();
    }

    @Override
    protected void buildUI() {
        StackPane stack = (StackPane) root;

        try {
            var bgStream = getClass().getResourceAsStream("/assets/background/EndScreen.png");
            if (bgStream != null) {
                ImageView bg = new ImageView(new Image(bgStream));
                bg.setPreserveRatio(false);
                bg.fitWidthProperty().bind(stack.widthProperty());
                bg.fitHeightProperty().bind(stack.heightProperty());
                stack.getChildren().add(bg);
            } else {
                stack.setStyle("-fx-background-color: #1a1a2e;");
            }
        } catch (Exception e) {
            stack.setStyle("-fx-background-color: #1a1a2e;");
        }

        List<Player> ranked = sorted();

        HBox panels = new HBox();
        panels.setAlignment(Pos.CENTER);
        StackPane.setAlignment(panels, Pos.CENTER);

        VBox      left  = buildLeftPanel(ranked);
        StackPane right = buildRightPanel(ranked);

        left.setPrefWidth(640);
        left.setMinWidth(640);
        left.setMaxWidth(640);
        HBox.setHgrow(right, Priority.ALWAYS);

        panels.getChildren().addAll(left, right);
        stack.getChildren().add(panels);

        initAudio();
    }

    // ── LEFT PANEL ────────────────────────────────────────────────────────────
    private VBox buildLeftPanel(List<Player> ranked) {
        BorderPane bp = new BorderPane();
        bp.setStyle("-fx-background-color: #5A4A2A;");
        bp.setPadding(new Insets(36, 40, 36, 40));

        // ── TOP ───────────────────────────────────────────────────────────
        VBox topBox = new VBox(10);
        topBox.setAlignment(Pos.CENTER);

        // Banana icons
        javafx.scene.Node bananaLeft, bananaRight;
        try {
            var stream = getClass().getResourceAsStream("/assets/icons/others/BananaTitle.png");
            if (stream != null) {
                Image img = new Image(stream);
                ImageView ivL = new ImageView(img); ivL.setFitHeight(110); ivL.setPreserveRatio(true); ivL.setScaleX(-1);
                ImageView ivR = new ImageView(img); ivR.setFitHeight(110); ivR.setPreserveRatio(true);
                wiggle(ivL, 0); wiggle(ivR, 400);
                bananaLeft = ivL; bananaRight = ivR;
            } else {
                Label bl = new Label("🍌"); bl.setFont(FontLoader.pixelBold(26)); bananaLeft  = bl;
                Label br = new Label("🍌"); br.setFont(FontLoader.pixelBold(26)); bananaRight = br;
            }
        } catch (Exception e) {
            Label bl = new Label("🍌"); bl.setFont(FontLoader.pixelBold(26)); bananaLeft  = bl;
            Label br = new Label("🍌"); br.setFont(FontLoader.pixelBold(26)); bananaRight = br;
        }

        // Title with stroke
        Text titleLine1 = new Text("BANANA");
        titleLine1.setFont(FontLoader.pixelBold(70));
        titleLine1.setFill(Color.web("#FFD966"));
        titleLine1.setStroke(Color.web("#8B6914"));
        titleLine1.setStrokeWidth(3);
        titleLine1.setStrokeType(StrokeType.OUTSIDE);
        titleLine1.setEffect(new DropShadow(BlurType.THREE_PASS_BOX, Color.web("#3a2800"), 4, 0, 3, 4));

        Text titleLine2 = new Text("REPUBLIC");
        titleLine2.setFont(FontLoader.pixelBold(70));
        titleLine2.setFill(Color.web("#FFD966"));
        titleLine2.setStroke(Color.web("#8B6914"));
        titleLine2.setStrokeWidth(3);
        titleLine2.setStrokeType(StrokeType.OUTSIDE);
        titleLine2.setEffect(new DropShadow(BlurType.THREE_PASS_BOX, Color.web("#3a2800"), 4, 0, 3, 4));

        // Logo row: banana | BANANA | banana
        HBox logoRow = new HBox(10, bananaLeft, titleLine1, bananaRight);
        logoRow.setAlignment(Pos.CENTER);

        // Founder bar
        String founderName = ranked.isEmpty() ? "???" : ranked.get(0).getName().toUpperCase();
        Label founderBar = new Label("IS FOUNDED BY " + founderName + "!");
        founderBar.setFont(FontLoader.pixelBold(20));
        founderBar.setTextFill(Color.web("#3b2200"));
        founderBar.setPadding(new Insets(6, 16, 6, 16));
        founderBar.setMaxWidth(Double.MAX_VALUE);
        founderBar.setAlignment(Pos.CENTER);
        founderBar.setStyle("-fx-background-color: #C8A83A; -fx-border-color: #8B6914; -fx-border-width: 2;");

        topBox.getChildren().addAll(logoRow, titleLine2, founderBar);
        bp.setTop(topBox);

        // ── CENTER: winner minion + crown ─────────────────────────────────
        Player winner = ranked.isEmpty() ? null : ranked.get(0);
        StackPane minionStack = new StackPane();
        minionStack.setAlignment(Pos.CENTER);
        minionStack.setMaxWidth(Double.MAX_VALUE);

        javafx.scene.Node crownNode = null;
        try {
            URL crownUrl = getClass().getResource("/assets/icons/others/crown.png");
            if (crownUrl != null) {
                ImageView cv = new ImageView(new Image(crownUrl.toExternalForm()));
                cv.setFitWidth(110);
                cv.setPreserveRatio(true);
                crownNode = cv;
            }
        } catch (Exception ignored) {}
        if (crownNode == null) {
            Label ce = new Label("👑");
            ce.setFont(FontLoader.pixelBold(64));
            crownNode = ce;
        }

        ImageView minionSprite = loadMinionSprite(winner);
        VBox minionWithCrown = new VBox(-30);
        minionWithCrown.setAlignment(Pos.BOTTOM_CENTER);
        minionWithCrown.setTranslateY(-40);
        minionWithCrown.getChildren().add(crownNode);

        if (minionSprite != null) {
            minionSprite.setFitHeight(280);
            minionSprite.setPreserveRatio(true);
            minionWithCrown.getChildren().add(minionSprite);
        } else {
            Label winnerLabel = new Label(winner != null ? winner.getName() : "???");
            winnerLabel.setFont(FontLoader.pixelBold(18));
            winnerLabel.setTextFill(Color.WHITE);
            minionWithCrown.getChildren().add(winnerLabel);
        }
        minionStack.getChildren().add(minionWithCrown);

        BorderPane.setAlignment(minionStack, Pos.CENTER);
        bp.setCenter(minionStack);

        // ── BOTTOM: buttons ───────────────────────────────────────────────
        BananaButton mainMenuBtn = new BananaButton("MAIN MENU", 240, 75, 15, 3);
        mainMenuBtn.setFontSize(20);
        mainMenuBtn.setOnAction(e -> { stopAudio(); SceneManager.getInstance().navigate(SceneManager.Screen.MAIN_MENU); });

        BananaButton showRecapBtn = new BananaButton("SHOW RECAP", 240, 75, 15, 3);
        showRecapBtn.setFontSize(20);
        showRecapBtn.setOnAction(e -> animateLeaderboardIn());

        HBox btnRow = new HBox();
        btnRow.setPadding(new Insets(16, 10, 0, 10));
        Region btnSpacer = new Region();
        HBox.setHgrow(btnSpacer, Priority.ALWAYS);
        btnRow.getChildren().addAll(mainMenuBtn, btnSpacer, showRecapBtn);
        bp.setBottom(btnRow);

        VBox wrapper = new VBox(bp);
        VBox.setVgrow(bp, Priority.ALWAYS);
        wrapper.setStyle("-fx-background-color: #5A4A2A; -fx-border-color: #2E1F0A; -fx-border-width: 0 4 0 0;");        return wrapper;
    }

    // ── RIGHT PANEL ───────────────────────────────────────────────────────────
    private StackPane buildRightPanel(List<Player> ranked) {
        StackPane panel = new StackPane();
        panel.setStyle("-fx-background-color: transparent;");

        Rectangle overlay = new Rectangle();
        overlay.setFill(Color.rgb(0, 0, 0, 0.5));
        overlay.widthProperty().bind(panel.widthProperty());
        overlay.heightProperty().bind(panel.heightProperty());
        panel.getChildren().add(overlay);

        canvas = new FireworkCanvas(640, 720);
        canvas.widthProperty().bind(panel.widthProperty());
        canvas.heightProperty().bind(panel.heightProperty());
        panel.getChildren().add(canvas);

        leaderboardContent = buildLeaderboardContent(ranked);
        leaderboardContent.setOpacity(0);
        leaderboardContent.setTranslateX(300);
        leaderboardContent.setMouseTransparent(true);
        panel.getChildren().add(leaderboardContent);
        StackPane.setAlignment(leaderboardContent, Pos.TOP_CENTER);

        return panel;
    }

    // ── LEADERBOARD ───────────────────────────────────────────────────────────
    private VBox buildLeaderboardContent(List<Player> ranked) {
        VBox content = new VBox(12);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(20, 24, 20, 24));
        content.setMaxWidth(600);

        Label leaderLabel = new Label("LEADERBOARD");
        leaderLabel.setFont(FontLoader.pixelBold(18));
        leaderLabel.setTextFill(Color.web("#FFD966"));
        leaderLabel.setStyle("-fx-effect: dropshadow(three-pass-box,#8B6914,0,0,2,3);");

        content.getChildren().addAll(leaderLabel, buildPodium(ranked), buildScoreTable(ranked));
        return content;
    }

    private void animateLeaderboardIn() {
        if (leaderboardContent == null || leaderboardContent.getOpacity() > 0.5) return;
        leaderboardContent.setMouseTransparent(false);

        TranslateTransition slide = new TranslateTransition(Duration.millis(800), leaderboardContent);
        slide.setFromX(300); slide.setToX(0);
        slide.setInterpolator(Interpolator.EASE_OUT);

        FadeTransition fade = new FadeTransition(Duration.millis(600), leaderboardContent);
        fade.setFromValue(0); fade.setToValue(1);

        new ParallelTransition(slide, fade).play();
    }

    // ── PODIUM ────────────────────────────────────────────────────────────────
    private HBox buildPodium(List<Player> ranked) {
        HBox row = new HBox(6);
        row.setAlignment(Pos.BOTTOM_CENTER);

        int[]    order   = {1, 0, 2};
        double[] heights = {110, 150, 80};
        double[] widths  = {160, 180, 160};

        for (int vi = 0; vi < order.length; vi++) {
            int idx = order[vi];
            if (idx >= ranked.size()) continue;
            Player p  = ranked.get(idx);
            int rank  = idx + 1;
            Color col = playerColor(p);
            double bh = heights[vi];
            double bw = widths[vi];

            VBox slot = new VBox(0);
            slot.setAlignment(Pos.BOTTOM_CENTER);
            slot.setPrefWidth(bw);

            ImageView sprite = loadMinionSprite(p);
            if (sprite != null) {
                sprite.setFitHeight(rank == 1 ? 100 : 75);
                sprite.setPreserveRatio(true);
                slot.getChildren().add(sprite);
            }

            Label name = new Label(p.getName());
            name.setFont(FontLoader.pixelBold(11));
            name.setTextFill(Color.WHITE);
            name.setMaxWidth(bw - 8);
            name.setAlignment(Pos.CENTER);
            slot.getChildren().add(name);

            Rectangle block = new Rectangle(bw, bh, col);
            block.setArcWidth(6); block.setArcHeight(6);
            block.setStroke(col.darker().darker()); block.setStrokeWidth(2.5);

            Label rankLbl = new Label(String.valueOf(rank));
            rankLbl.setFont(FontLoader.pixelBold(36));
            rankLbl.setTextFill(Color.WHITE);

            StackPane bs = new StackPane(block, rankLbl);
            bs.setMaxWidth(bw);
            bs.setAlignment(Pos.CENTER);
            slot.getChildren().add(bs);
            row.getChildren().add(slot);
        }
        return row;
    }

    // ── SCORE TABLE ───────────────────────────────────────────────────────────
    private VBox buildScoreTable(List<Player> ranked) {
        VBox box = new VBox(0);
        box.setMaxWidth(Double.MAX_VALUE);
        box.setStyle("-fx-background-color: rgba(245,235,200,0.95); -fx-border-color: #C8A83A; -fx-border-width: 2; -fx-border-radius: 8; -fx-background-radius: 8;");

        box.getChildren().add(buildRow("Player","Rank","Watch Tower","Laboratory","Cards","SecretVP","Total", null, true));

        for (int i = 0; i < ranked.size(); i++) {
            Player p     = ranked.get(i);
            Color  color = playerColor(p);
            int    watch = getWatchtowerVP(p);
            int    lab   = getLaboratoryVP(p);
            int    spec  = (p.hasLongestRoad() ? 2 : 0) + (p.hasLargestArmy() ? 2 : 0);
            int    sec   = p.getSecretVictoryPoints();
            int    total = watch + lab + spec + sec;

            HBox tableRow = buildRow(p.getName(), String.valueOf(i + 1),
                String.valueOf(watch), String.valueOf(lab),
                String.valueOf(spec), String.valueOf(sec), String.valueOf(total),
                color, false);
            if (i % 2 == 0) tableRow.setStyle("-fx-background-color: rgba(200,168,58,0.15);");
            box.getChildren().add(tableRow);
        }
        return box;
    }

    private HBox buildRow(String player, String pos, String pantau, String lab,
                          String special, String rahasia, String total,
                          Color dotColor, boolean isHeader) {
        HBox row = new HBox();
        row.setPadding(new Insets(6, 12, 6, 12));
        row.setAlignment(Pos.CENTER_LEFT);

        HBox nameCell = new HBox(6);
        nameCell.setAlignment(Pos.CENTER_LEFT);
        nameCell.setPrefWidth(130);
        if (dotColor != null) {
            Rectangle dot = new Rectangle(10, 10, dotColor);
            dot.setArcWidth(2); dot.setArcHeight(2);
            nameCell.getChildren().add(dot);
        }
        nameCell.getChildren().add(cell(player, isHeader, 112, true));

        row.getChildren().addAll(nameCell,
            cell(pos,     isHeader, 38,  false),
            cell(pantau,  isHeader, 90,  false),
            cell(lab,     isHeader, 90,  false),
            cell(special, isHeader, 55,  false),
            cell(rahasia, isHeader, 72,  false),
            cell(total,   isHeader, 46,  false));

        if (isHeader)
            row.setStyle("-fx-background-color: rgba(90,60,0,0.92); -fx-border-color: #8B6914; -fx-border-width: 0 0 2 0; -fx-background-radius: 6 6 0 0;");
        return row;
    }

    private Label cell(String text, boolean isHeader, double width, boolean left) {
        Label l = new Label(text);
        l.setFont(isHeader ? FontLoader.pixelBold(10) : FontLoader.inter(14));
        l.setTextFill(isHeader ? Color.web("#FFD966") : Color.web("#3b2200"));
        l.setPrefWidth(width);
        l.setAlignment(left ? Pos.CENTER_LEFT : Pos.CENTER);
        return l;
    }

    // ── Audio ─────────────────────────────────────────────────────────────────
    private void initAudio() {
        try {
            URL waveUrl = getClass().getResource("/assets/sounds/Sand_Between_Toes.mp3");
            if (waveUrl != null) {
                oceanPlayer = new MediaPlayer(new Media(waveUrl.toExternalForm()));
                oceanPlayer.setCycleCount(MediaPlayer.INDEFINITE);
                oceanPlayer.setVolume(0.35);
                oceanPlayer.play();
            }
        } catch (Exception e) { System.err.println("[EndingScreen] BGM: " + e.getMessage()); }

        try {
            URL fwUrl = getClass().getResource("/assets/sounds/Firework.wav");
            if (fwUrl != null) { fireworkClip = new AudioClip(fwUrl.toExternalForm()); fireworkClip.setVolume(0.6); }
        } catch (Exception e) { System.err.println("[EndingScreen] SFX: " + e.getMessage()); }
    }

    public void stopAudio() {
        if (oceanPlayer != null) { oceanPlayer.stop(); oceanPlayer.dispose(); oceanPlayer = null; }
    }

    @Override
    protected void tick(long now) {
        if (canvas != null) canvas.tick(now);
        if (fireworkClip != null && now - lastFireworkSound > 1_500_000_000L) {
            fireworkClip.play();
            lastFireworkSound = now;
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private List<Player> sorted() {
        List<Player> s = new ArrayList<>(players != null ? players : FakePlayerFactory.build());
        s.sort((a, b) -> Integer.compare(calcVP(b), calcVP(a)));
        return s;
    }

    private int calcVP(Player p) {
        return p.getBuildingVP() + p.getSecretVictoryPoints()
             + (p.hasLongestRoad() ? 2 : 0) + (p.hasLargestArmy() ? 2 : 0);
    }

    private ImageView loadMinionSprite(Player p) {
        if (p == null) return null;
        try {
            String colorName = capitalize(p.getPlayerColor().name().toLowerCase());
            String path = "/assets/minions/" + colorName + "Minion.png";
            URL url = getClass().getResource(path);
            if (url != null) return new ImageView(new Image(url.toExternalForm()));
            else System.err.println("[EndingScreen] NOT FOUND: " + path);
        } catch (Exception e) { System.err.println("[EndingScreen] sprite error: " + e.getMessage()); }
        return null;
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private Color playerColor(Player p) {
        try {
            return switch (p.getPlayerColor()) {
                case RED    -> Color.web("#E85D4A");
                case BLUE   -> Color.web("#4A90E2");
                case GREEN  -> Color.web("#4CAF50");
                case YELLOW -> Color.web("#FFD966");
                case PURPLE -> Color.web("#9B59B6");
                case ORANGE -> Color.web("#F5A623");
                default     -> Color.SLATEGRAY;
            };
        } catch (Exception e) { return Color.SLATEGRAY; }
    }

    private int getWatchtowerVP(Player p) { try { return p.getWatchtowerVP(); } catch (Exception ignored) {} return 0; }
    private int getLaboratoryVP(Player p) { try { return p.getLaboratoryVP(); } catch (Exception ignored) {} return p.getBuildingVP(); }

    private void wiggle(javafx.scene.Node node, int delayMs) {
        RotateTransition rt = new RotateTransition(Duration.millis(900), node);
        rt.setFromAngle(-12); rt.setToAngle(12);
        rt.setCycleCount(Animation.INDEFINITE); rt.setAutoReverse(true);
        rt.setInterpolator(Interpolator.EASE_BOTH);
        if (delayMs > 0) {
            PauseTransition pt = new PauseTransition(Duration.millis(delayMs));
            pt.setOnFinished(e -> rt.play());
            pt.play();
        } else rt.play();
    }
}