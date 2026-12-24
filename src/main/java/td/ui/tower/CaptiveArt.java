package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPictures;
import td.ui.being.Coat;
import td.ui.being.Placement;
import td.ui.being.Skin;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.KeptPictures;
import td.ui.paint.SceneLight;
import td.ui.render.CaptiveDraw;
import td.ui.render.EffectLook;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * A captive broken loose, the creature it is under the gun ({@link LooseCut}), its eyes lit as they were before it broke
 * free: the Daemon standing over its prey, the Yeti roaring over the ground its storm reaches, the Dragon flying with
 * its wings spread over the swath it burns, as wide as it burns; or a tongue of Soulfire passing on.
 * Each creature is one kept picture, so it comes, grows and goes whole ({@link CaptivePassArt}).
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CaptiveArt {

    private static final KeptPictures.Part<Kept> KEPT = KeptPictures.Part.of(Kept::new);
    private static final long PIXEL_BUDGET = 4_000_000L;
    private static final long SEED = 11;

    private static final float GROUND_ALPHA = 0.16f;
    private static final float RIM_ALPHA = 0.55f;
    private static final float RIM_CELLS = 0.04f;
    /** How large a creature is drawn as it starts, as a share of the size it is cut in. */
    private static final float DAEMON_SHARE = 0.92f;
    private static final float YETI_SHARE = 0.85f;
    private static final float DRAGON_SHARE = 0.95f;
    /** How far under the middle of its cut a creature's lowest point lies, and how far over its spot that is kept, however big it is: what it is on stays in sight. */
    private static final float FOOT_CELLS = 0.08f;
    private static final float CLEAR_CELLS = 0.05f;
    /** How high a standing creature's middle is over its spot, in cells of its size. */
    private static final float MIDDLE_CELLS = 0.42f;
    /** The Dragon turns in this many steps. */
    private static final int DRAGON_FACINGS = 64;
    /** The Dragon's back lies this far up the screen from where it is cut: what it burns lies under its middle. */
    private static final float DRAGON_BACK_CELLS = 0.15f;
    /**
     * The swath burning behind a dragon: so long in cells, its edges ragged in so many tongues, as narrow at its end as
     * this share of where it starts, this opaque.
     */
    private static final float SWATH_CELLS = 1.8f;
    private static final int SWATH_TONGUES = 4;
    private static final float SWATH_END = 0.35f;
    private static final float TONGUE_DEPTH = 0.4f;
    private static final float SWATH_ALPHA = 0.3f;
    /** A leaping tongue of Soulfire's head, in cells; its tail is this many heads long. */
    private static final float FLAME_HEAD_CELLS = 0.13f;
    private static final float FLAME_TAIL_HEADS = 3.2f;

    private static final Being DAEMON = LooseCut.daemon();
    private static final Being YETI = LooseCut.yeti();
    private static final Being DRAGON = LooseCut.dragon();

    private CaptiveArt() {
    }

    /** What a painter keeps of loose captives: their pictures, and the art of each by identity, since a creature is slow to hash. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Kept {

        private final BeingPictures pictures;
        private final Map<Being, Integer> arts = new IdentityHashMap<>();
        private int idsForgotten;

        Kept(KeptPictures in) {
            // A captive wears no coat.
            this.pictures = BeingPictures.keptIn(in, PIXEL_BUDGET, 0L);
        }

        private int artOf(Being being) {
            if (this.idsForgotten != this.pictures.idsForgotten()) {
                this.idsForgotten = this.pictures.idsForgotten();
                this.arts.clear();
            }
            return this.arts.computeIfAbsent(being, each -> this.pictures.art(each, SEED));
        }

        /**
         * Places {@code being}, its picture kept at the step of growth at or over its size and squashed to it, so that one
         * that shrinks shrinks smoothly from one picture.
         */
        void place(Graphics2D g2, Being being, Placement at, float size, Coat coat, SceneLight light, float alpha) {
            float kept = CaptiveDraw.stepOver(size);
            Placement whole = Placement.at(at.x(), at.y(), at.scale() * kept, at.facing(), at.facings());
            float share = size / kept;
            this.pictures.paint(g2, this.artOf(being), whole.squashed(share * at.scaleX(), share * at.scaleY())
                    .slid(at.slideX(), at.slideY()), coat, light, alpha);
        }
    }

    static void paint(Graphics2D g2, CaptiveDraw captive, SceneLight light) {
        if (captive.creature() == CaptiveDraw.Creature.SOUL_FLAME) {
            soulFlame(g2, captive);
            return;
        }
        ground(g2, captive);
        body(g2, captive, 1f, 1f, Skin.SOLID, light, 1f);
    }

    /** What a creature reaches on the ground: a yeti's storm, the swath the Dragon burns. */
    static void ground(Graphics2D g2, CaptiveDraw captive) {
        if (captive.reach() <= 0f) {
            return;
        }
        if (captive.creature() == CaptiveDraw.Creature.DRAGON) {
            burning(g2, captive);
        } else {
            storm(g2, captive, EffectLooks.color(EffectLook.COLD_BREATH));
        }
    }

    /**
     * The creature itself in {@code coat}, {@code alpha} opaque: {@code wide} of its width and {@code high} of its height
     * round its middle.
     */
    static void body(Graphics2D g2, CaptiveDraw captive, float wide, float high, Coat coat, SceneLight light, float alpha) {
        if (captive.size() <= 0f || wide <= 0f || high <= 0f) {
            return;
        }
        float unit = captive.unit();
        float up = middle(captive);
        Kept kept = KeptPictures.current().part(KEPT);
        if (captive.creature() == CaptiveDraw.Creature.DRAGON) {
            int facing = Math.floorMod(Math.round(captive.heading() * DRAGON_FACINGS / (float) (2 * Math.PI)), DRAGON_FACINGS);
            float back = DRAGON_BACK_CELLS * DRAGON_SHARE * captive.size() * unit;
            kept.place(g2, DRAGON, Placement.at(captive.x(), captive.y() + back, unit * DRAGON_SHARE, facing, DRAGON_FACINGS)
                    .squashed(wide, high).slid(0, -back * (1 - high)), captive.size(), coat, light, alpha);
            return;
        }
        boolean daemon = captive.creature() == CaptiveDraw.Creature.DAEMON;
        float share = daemon ? DAEMON_SHARE : YETI_SHARE;
        float y = captive.y() - (CLEAR_CELLS + FOOT_CELLS * share * captive.size()) * unit;
        kept.place(g2, daemon ? DAEMON : YETI, Placement.at(captive.x(), y, unit * share, 0, 1)
                .squashed(wide, high).slid(0, -up * (1 - high)), captive.size(), coat, light, alpha);
    }

    /** How far up the screen from its spot a creature's middle is, in pixels. */
    static float middle(CaptiveDraw captive) {
        return captive.creature() == CaptiveDraw.Creature.DRAGON ? 0f : MIDDLE_CELLS * captive.size() * captive.unit();
    }

    /** The ground its storm reaches. */
    private static void storm(Graphics2D g2, CaptiveDraw captive, Color tone) {
        Ellipse2D ground = new Ellipse2D.Float(captive.x() - captive.reach(), captive.y() - captive.reach(),
                captive.reach() * 2, captive.reach() * 2);
        g2.setColor(faded(tone, GROUND_ALPHA * captive.alpha()));
        g2.fill(ground);
        g2.setStroke(new BasicStroke(Math.max(1f, RIM_CELLS * captive.unit())));
        g2.setColor(faded(tone, RIM_ALPHA * captive.alpha()));
        g2.draw(ground);
    }

    /** The fire behind the Dragon along its heading, as wide as it burns. */
    private static void burning(Graphics2D g2, CaptiveDraw captive) {
        AffineTransform before = g2.getTransform();
        g2.translate(captive.x(), captive.y());
        g2.rotate(captive.heading());
        g2.setColor(faded(EffectLooks.color(EffectLook.DRAGON_FIRE), SWATH_ALPHA * captive.alpha()));
        g2.fill(swath(SWATH_CELLS * captive.unit(), captive.reach()));
        g2.setTransform(before);
    }

    /**
     * The fire behind a dragon flying along +x: {@code half} each side where it is, narrowing over {@code length} behind,
     * its two edges ragged in tongues that lick back.
     */
    private static Path2D.Float swath(float length, float half) {
        Path2D.Float shape = new Path2D.Float();
        shape.moveTo(0, -half);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 1; i <= SWATH_TONGUES; i++) {
                int k = side < 0 ? i : SWATH_TONGUES + 1 - i;
                float x = -length * k / SWATH_TONGUES;
                float wide = half * (1 - (1 - SWATH_END) * k / SWATH_TONGUES);
                float back = length / SWATH_TONGUES;
                float notch = x + back * 0.5f;
                float cut = side * wide * (1 - TONGUE_DEPTH);
                // Behind each notch the tongue's tip: met after it along the top, which runs back, and before it along
                // the bottom, which runs forward.
                if (side < 0) {
                    shape.lineTo(notch, cut);
                    shape.lineTo(x, side * wide);
                } else {
                    shape.lineTo(x, side * wide);
                    shape.lineTo(notch, cut);
                }
            }
            if (side < 0) {
                shape.lineTo(-length, 0);
            }
        }
        shape.lineTo(0, half);
        shape.closePath();
        return shape;
    }

    /** A tongue of Soulfire along its heading: a faceted head with a point drawn out behind it, its core paler. */
    private static void soulFlame(Graphics2D g2, CaptiveDraw flame) {
        float r = FLAME_HEAD_CELLS * flame.unit() * flame.size();
        float tail = r * FLAME_TAIL_HEADS;
        AffineTransform before = g2.getTransform();
        g2.translate(flame.x(), flame.y());
        g2.rotate(flame.heading());
        g2.setColor(faded(EffectLooks.color(EffectLook.SOUL_FIRE), flame.alpha()));
        g2.fill(tongue(r, tail));
        g2.setColor(faded(EffectLooks.color(EffectLook.SOUL_FIRE_CORE), flame.alpha()));
        g2.fill(tongue(r * 0.55f, tail * 0.45f));
        g2.setTransform(before);
    }

    /** A tongue along +x: a faceted head of radius {@code r} with a point {@code tail} behind it. */
    private static Path2D.Float tongue(float r, float tail) {
        Path2D.Float shape = new Path2D.Float();
        shape.moveTo(r, 0);
        shape.lineTo(r * 0.5f, -r * 0.87f);
        shape.lineTo(-r * 0.5f, -r * 0.87f);
        shape.lineTo(-r - tail, 0);
        shape.lineTo(-r * 0.5f, r * 0.87f);
        shape.lineTo(r * 0.5f, r * 0.87f);
        shape.closePath();
        return shape;
    }

    private static Color faded(Color color, float alpha) {
        return ColorAlpha.withAlpha(color, Math.round(255 * Math.clamp(alpha, 0f, 1f)));
    }
}
