package bananarep.gui.animation;

import java.util.ArrayList;
import java.util.List;

import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;

/**
 * Loads a horizontal spritesheet and cuts it into individual frames.
 *
 * Asumsi spritesheet:
 *   - Horizontal strip (semua frame dalam 1 baris)
 *   - Frame size: 64 x 64 px (adjust FRAME_W / FRAME_H jika beda)
 *   - Total frames = imageWidth / FRAME_W
 *
 * Contoh asset:
 *   /assets/fireworks/Explosion_Default_Blue-sheet.png  (4096 x 71 → 64 frame @ 64px)
 *   /assets/fireworks/Rocket_Blue_png-sheet.png
 *   /assets/fireworks/Explosion_Crystals_Green-sheet.png
 */
public class SpriteSheet {

    private final Image sourceImage;
    private final List<WritableImage> frames = new ArrayList<>();
    private final int frameCount;
    private final int frameW;
    private final int frameH;

    /**
     * Loads a horizontal spritesheet. Assumes frames are square (frameW = frameH = imageHeight).
     */
    public SpriteSheet(String resourcePath) {
        this(resourcePath, -1, -1);
    }

    /**
     * @param resourcePath path to resource
     * @param customFrameW width of a single frame
     * @param customFrameH height of a single frame
     */
    public SpriteSheet(String resourcePath, int customFrameW, int customFrameH) {
        var stream = getClass().getResourceAsStream(resourcePath);
        if (stream == null) {
            throw new IllegalArgumentException("[SpriteSheet] File not found: " + resourcePath);
        }

        this.sourceImage = new Image(stream);
        
        // Use image height as default for both if not specified
        this.frameH = (customFrameH > 0) ? customFrameH : (int) sourceImage.getHeight();
        this.frameW = (customFrameW > 0) ? customFrameW : (int) sourceImage.getHeight();
        this.frameCount = (int) (sourceImage.getWidth() / frameW);

        cutFrames();
        System.out.printf("[SpriteSheet] Loaded %s → %d frames (%dx%d)%n",
            resourcePath, frameCount, frameW, frameH);
    }

    private void cutFrames() {
        var reader = sourceImage.getPixelReader();
        int imgH = (int) sourceImage.getHeight();
        
        // Vertically center if image height is larger than frame height
        int yOffset = Math.max(0, (imgH - frameH) / 2);

        for (int i = 0; i < frameCount; i++) {
            WritableImage frame = new WritableImage(reader,
                i * frameW,  // x
                yOffset,     // y
                frameW,
                frameH);
            frames.add(frame);
        }
    }

    public int getFrameW() { return frameW; }
    public int getFrameH() { return frameH; }

    public WritableImage getFrame(int index) {
        if (index < 0 || index >= frames.size()) return null;
        return frames.get(index);
    }

    public int getFrameCount() { return frameCount; }

    public List<WritableImage> getFrames() { return frames; }
}