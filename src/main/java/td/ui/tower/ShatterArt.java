package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.EffectLooks;
import td.ui.render.ShatterDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/**
 * A Shatter: the ice round a frozen enemy breaks into flat shards, lit on top and dark beneath, that are thrown up out of
 * it, turn as they fly and land at the burst's reach, so how far it hurt is where they lie, and fade there.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ShatterArt {

    private static final int SHARDS = 9;
    /** A shard's length, in cells, and how much longer one may be; its width as a share of its length. */
    private static final float SHARD_CELLS = 0.13f;
    private static final float SHARD_MORE_CELLS = 0.08f;
    private static final float SHARD_WIDTH = 0.42f;
    /** Shards leave from this high on the frozen body and hop this much higher on the way, in cells. */
    private static final float START_CELLS = 0.22f;
    private static final float HOP_CELLS = 0.18f;
    /** By this share of the burst every shard has landed; past this one they fade. */
    private static final float LANDED = 0.6f;
    private static final float FADES_FROM = 0.7f;
    /** A shard lands this share of the reach out at least: the nearest lie well inside it, the farthest on its edge. */
    private static final float NEAREST = 0.4f;
    /** How many turns a shard makes in flight, at most. */
    private static final float SPIN = 0.6f;
    private static final double LIT_FACE = 0.45;
    private static final double SHADED_FACE = 0.3;

    private ShatterArt() {
    }

    static void paint(Graphics2D g2, ShatterDraw burst) {
        float p = burst.progress();
        float flight = Math.min(1f, p / LANDED);
        float out = 1 - (1 - flight) * (1 - flight);
        float fade = p < FADES_FROM ? 1f : (1 - p) / (1 - FADES_FROM);
        Color ice = EffectLooks.color(burst.ice());
        Color lit = BeingPainter.mix(ice, Color.WHITE, LIT_FACE);
        Color shaded = BeingPainter.mix(ice, Color.BLACK, SHADED_FACE);
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(fade, 0f, 1f)));
        AffineTransform before = g2.getTransform();
        for (int i = 0; i < SHARDS; i++) {
            // Each anywhere in its own share of the round: ice breaks unevenly, and evenly spaced shards lie like a dial,
            // while angles drawn freely can leave half the round empty, a blow from one side.
            double angle = (i + TowerLifeArt.hash(burst.seed(), i)) / SHARDS * 2 * Math.PI;
            float reach = burst.radius() * (NEAREST + (1 - NEAREST) * (float) Math.sqrt(TowerLifeArt.hash(burst.seed(), i + SHARDS)));
            float length = (SHARD_CELLS + SHARD_MORE_CELLS * (float) TowerLifeArt.hash(burst.seed(), i + 2 * SHARDS))
                    * burst.unit();
            float height = burst.unit() * (START_CELLS * (1 - flight) + HOP_CELLS * 4 * flight * (1 - flight));
            float x = burst.x() + (float) Math.cos(angle) * reach * out;
            float y = burst.y() + (float) Math.sin(angle) * reach * out - height;
            double turn = (TowerLifeArt.hash(burst.seed(), i + 3 * SHARDS) - 0.5) * 2 * Math.PI * SPIN * flight;
            g2.setTransform(before);
            g2.translate(x, y);
            g2.rotate(angle + turn);
            g2.setColor(lit);
            g2.fill(face(length, length * SHARD_WIDTH, -1));
            g2.setColor(shaded);
            g2.fill(face(length, length * SHARD_WIDTH, 1));
        }
        g2.setTransform(before);
        g2.setComposite(composite);
    }

    /** One half of a shard along +x, a sliver pointed at both ends: the upper face for {@code side} -1, the lower for 1. */
    private static Path2D.Float face(float length, float width, int side) {
        Path2D.Float face = new Path2D.Float();
        face.moveTo(length * 0.55f, 0);
        face.lineTo(-length * 0.1f, side * width / 2);
        face.lineTo(-length * 0.45f, 0);
        face.closePath();
        return face;
    }
}
