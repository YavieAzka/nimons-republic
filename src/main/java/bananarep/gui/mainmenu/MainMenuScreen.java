package bananarep.gui.mainmenu;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import bananarep.gui.assets.FontLoader;
import bananarep.gui.base.AnimatedScreen;
import bananarep.gui.components.BananaButton;
import bananarep.gui.theme.BananaTheme;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeType;
import javafx.scene.text.Text;
import javafx.util.Duration;

/**
 * Main Menu Screen — responsive fullscreen.
 */
public class MainMenuScreen extends AnimatedScreen {

    // Dipakai sebagai seed ukuran cloud saja, bukan ukuran layout
    private static final int W = 1920, H = 1080;

    private Canvas cloudCanvas;
    private GraphicsContext cloudGc;
    private List<CloudParticle> clouds;
    private Random rng;
    private MainMenuController controller;

    public MainMenuScreen() {
        super(new StackPane());
    }

    @Override
    protected void buildUI() {
        this.rng        = new Random();
        this.clouds     = new ArrayList<>();
        this.controller = new MainMenuController(this);

        StackPane stack = (StackPane) root;

        // Pastikan StackPane selalu mengisi seluruh ukuran parent/scene
        stack.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // Layer 0 — background image (sudah responsive via binding di IslandBackground)
        IslandBackground islandBg = new IslandBackground(W, H);
        StackPane.setAlignment(islandBg, Pos.CENTER);

        // Layer 1 — cloud canvas (sudah bind ke stack size)
        cloudCanvas = new Canvas();
        cloudCanvas.widthProperty().bind(stack.widthProperty());
        cloudCanvas.heightProperty().bind(stack.heightProperty());
        cloudGc = cloudCanvas.getGraphicsContext2D();
        initClouds();

        // Layer 2 — UI overlay (terpusat)
        VBox uiPanel = buildUIPanel();
        StackPane.setAlignment(uiPanel, Pos.CENTER);

        stack.getChildren().addAll(islandBg, cloudCanvas, uiPanel);
    }

    // ── UI Panel ─────────────────────────────────────────────────────────────

    private VBox buildUIPanel() {
        VBox panel = new VBox(30);
        panel.setAlignment(Pos.TOP_CENTER);
        panel.setPadding(new Insets(50, 0, 0, 0)); 
        panel.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        panel.setPickOnBounds(false);

        HBox titleRow  = buildTitleRow();
        Label subtitle = buildSubtitle();
        VBox titleGroup = new VBox(2, titleRow, subtitle);
        titleGroup.setAlignment(Pos.CENTER);

        BananaButton newGame  = new BananaButton("NEW GAME", 480, 110, 20, 4);
        BananaButton loadGame = new BananaButton("LOAD GAME", 480, 110, 20, 4);
        BananaButton exit     = new BananaButton("EXIT", 480, 110, 20, 4);

        newGame.setFontSize(32);
        loadGame.setFontSize(32);
        exit.setFontSize(32);

        controller.bindNewGame(newGame);
        controller.bindLoadGame(loadGame);
        controller.bindExit(exit);

        VBox buttons = new VBox(20, newGame, loadGame, exit);
        buttons.setAlignment(Pos.CENTER);
        VBox.setMargin(buttons, new Insets(60, 0, 0, 0));

        slideIn(newGame,  300);
        slideIn(loadGame, 450);
        slideIn(exit,     600);

        panel.getChildren().addAll(titleGroup, buttons);

        panel.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(600), panel);
        ft.setFromValue(0); ft.setToValue(1); ft.play();
        TranslateTransition tt = new TranslateTransition(Duration.millis(700), panel);
        tt.setFromY(-40); tt.setToY(0);
        tt.setInterpolator(Interpolator.SPLINE(0.34, 1.0, 0.64, 1.0));
        tt.play();

        return panel;
    }

    private HBox buildTitleRow() {
        Image bananaImg = null;
        try {
            var stream = getClass().getResourceAsStream("/assets/icons/others/BananaTitle.png");
            if (stream != null) bananaImg = new Image(stream);
        } catch (Exception ignored) {}

        javafx.scene.Node bananaL, bananaR;
        if (bananaImg != null) {
            ImageView ivL = new ImageView(bananaImg);
            ivL.setFitWidth(110); ivL.setFitHeight(110); 
            ivL.setScaleX(-1);
            bananaL = ivL;
            ImageView ivR = new ImageView(bananaImg);
            ivR.setFitWidth(110); ivR.setFitHeight(110); 
            bananaR = ivR;
        } else {
            bananaL = emoji("🍌", 80);
            bananaR = emoji("🍌", 80);
        }

        wiggle(bananaL, 0);
        wiggle(bananaR, 400);

        Text title = new Text("BANANA REPUBLIC");
        title.setFont(FontLoader.pixelBold(90));
        title.setFill(Color.web("#FFD966"));
        title.setStroke(Color.web("#D4A017"));
        title.setStrokeWidth(4);
        title.setStrokeType(StrokeType.OUTSIDE);
        title.setEffect(new DropShadow(BlurType.THREE_PASS_BOX, Color.web("#8B6914"), 6, 0, 4, 4));

        HBox row = new HBox(25, bananaL, title, bananaR);
        row.setAlignment(Pos.CENTER);
        return row;
    }

    private Label buildSubtitle() {
        Label sub = new Label("A  N I M O N  S T R A T E G Y  G A M E");
        sub.setFont(FontLoader.inter(BananaTheme.FONT_SUBTITLE));
        sub.setStyle("-fx-text-fill: rgba(255,255,255,0.85); -fx-letter-spacing: 6;");
        return sub;
    }

    private Label emoji(String text, double size) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size:" + size + ";");
        return l;
    }

    // ── Animations ────────────────────────────────────────────────────────────

    private void wiggle(javafx.scene.Node node, int delayMs) {
        RotateTransition r = new RotateTransition(Duration.millis(900), node);
        r.setFromAngle(-12); r.setToAngle(12);
        r.setCycleCount(Animation.INDEFINITE); r.setAutoReverse(true);
        r.setDelay(Duration.millis(delayMs));
        r.play();
    }

    private void slideIn(BananaButton btn, int delayMs) {
        btn.setOpacity(0);
        btn.setTranslateX(-30);
        PauseTransition pause = new PauseTransition(Duration.millis(delayMs));
        pause.setOnFinished(e -> {
            FadeTransition ft = new FadeTransition(Duration.millis(300), btn);
            ft.setToValue(1); ft.play();
            TranslateTransition tt = new TranslateTransition(Duration.millis(300), btn);
            tt.setToX(0); tt.play();
        });
        pause.play();
    }

    // ── Cloud particle system ─────────────────────────────────────────────────

    private void initClouds() {
        for (int i = 0; i < 8; i++) {
            clouds.add(CloudParticle.random(W, H, rng, true));
        }
    }

    // ── AnimationTimer tick ───────────────────────────────────────────────────

    @Override
    protected void tick(long now) {
        drawClouds((int) cloudCanvas.getWidth(), (int) cloudCanvas.getHeight());
    }

    private void drawClouds(int width, int height) {
        cloudGc.clearRect(0, 0, width, height);
        cloudGc.setFill(javafx.scene.paint.Color.rgb(255, 255, 255, 0.82));
        for (CloudParticle c : clouds) {
            c.update(width);
            c.draw(cloudGc);
        }
    }

    MainMenuController getController() { return controller; }
}