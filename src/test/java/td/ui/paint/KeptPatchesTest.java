package td.ui.paint;

import org.junit.jupiter.api.Test;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class KeptPatchesTest {

    private static final int UNIT = 32;
    private static final KeptPatches.Layer LAYER = KeptPatches.Layer.of(FieldRule.of(new Color(200, 90, 40), 120)
            .withRim(new Color(90, 30, 10), 160).withPool(new Color(255, 220, 120), 0.6, 0.5));

    @Test
    void aPatchFilledAgainWhereDiscsCameAndWentMatchesOneFilledWhole() {
        KeptPatches kept = new KeptPatches();
        ZoneDraw first = disc(100, 100, 40);
        ZoneDraw second = disc(150, 110, 35);
        ZoneDraw third = disc(200, 95, 45);
        ZoneDraw near = disc(160, 120, 25);
        ZoneDraw far = disc(330, 220, 50);
        paint(kept, patch(first, second, third));
        paint(kept, patch(first, third, near));

        int[] inPart = paint(kept, patch(first, near, far));
        int[] whole = paint(new KeptPatches(), patch(first, near, far));

        assertThat(inPart).isEqualTo(whole);
    }

    @Test
    void aKeptPatchFollowsABoardThatMoved() {
        KeptPatches kept = new KeptPatches();
        ZonePatchDraw patch = patch(disc(100, 100, 40));
        paint(kept, patch);

        int[] moved = paint(kept, patch, 129.25, 43.5);
        int[] fresh = paint(new KeptPatches(), patch, 129.25, 43.5);

        assertThat(moved).isEqualTo(fresh);
    }

    private static ZoneDraw disc(float x, float y, float radius) {
        return new ZoneDraw(x, y, radius, 1f, 0f, 0f);
    }

    private static ZonePatchDraw patch(ZoneDraw... discs) {
        return new ZonePatchDraw(ZoneLook.BURNING, List.of(discs));
    }

    /** One frame of {@code patch} at a zoom and a board corner that falls inside a pixel, as its pixels. */
    private static int[] paint(KeptPatches kept, ZonePatchDraw patch) {
        return paint(kept, patch, 5.25, 3.5);
    }

    /** One frame of {@code patch} with the board's corner at {@code (x, y)}, as its pixels. */
    private static int[] paint(KeptPatches kept, ZonePatchDraw patch, double x, double y) {
        BufferedImage image = new BufferedImage(640, 440, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g2 = image.createGraphics();
        g2.translate(x, y);
        g2.scale(1.5, 1.5);
        kept.paint(g2, patch, UNIT, LAYER);
        g2.dispose();
        kept.endFrame();
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }
}
