package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingArt;
import td.ui.being.BeingPictures;
import td.ui.being.Coat;
import td.ui.being.Edged;
import td.ui.being.Flat;
import td.ui.being.Placement;
import td.ui.being.Skin;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.KeptPictures;
import td.ui.paint.SceneLight;
import td.ui.render.CaptiveDraw;
import td.ui.render.DragonFireDraw;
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
 * its wings spread over the fire it pours ({@link DragonFireArt}); or a tongue of Soulfire passing on.
 * Each creature is one kept picture, so it comes, grows and goes whole ({@link CaptivePassArt}).
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CaptiveArt {

    private static final KeptPictures.Part<Kept> KEPT = KeptPictures.Part.of(Kept::new);
    private static final long PIXEL_BUDGET = 4_000_000L;
    /** The Dragon's edge and shadow show in every frame of its flight, beside whichever captive flashes as it goes. */
    private static final long COAT_PIXEL_BUDGET = 4_000_000L;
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
    /** The dark band that parts the Dragon from its own fire, and its shadow on that fire, as far down the screen as it flies high. */
    private static final Color DRAGON_EDGE = new Color(0x2a0c12);
    private static final Color DRAGON_SHADE = new Color(0x5a0c12);
    private static final Edged DRAGON_BAND = Edged.of(DRAGON_EDGE, DRAGON_EDGE, 0.05f, 0.05f);
    private static final float SHADOW_DOWN_CELLS = 0.4f;
    private static final float SHADOW_ALPHA = 0.4f;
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
        private final Map<Being, BeingArt> arts = new IdentityHashMap<>();

        Kept(KeptPictures in) {
            this.pictures = BeingPictures.keptIn(in, PIXEL_BUDGET, COAT_PIXEL_BUDGET);
        }

        private BeingArt artOf(Being being) {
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

    /** What a creature reaches on the ground: a yeti's storm. */
    static void ground(Graphics2D g2, CaptiveDraw captive) {
        if (captive.reach() <= 0f) {
            return;
        }
        storm(g2, captive, EffectLooks.color(EffectLook.COLD_BREATH));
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
            float back = DRAGON_BACK_CELLS * DRAGON_SHARE * captive.size() * unit;
            Placement at = dragonAt(captive.x(), captive.y() + back, captive.heading(), unit).squashed(wide, high)
                    .slid(0, -back * (1 - high));
            if (coat == Skin.SOLID) {
                kept.place(g2, DRAGON, at, captive.size(), DRAGON_BAND, light, alpha);
            }
            kept.place(g2, DRAGON, at, captive.size(), coat, light, alpha);
            return;
        }
        boolean daemon = captive.creature() == CaptiveDraw.Creature.DAEMON;
        float share = daemon ? DAEMON_SHARE : YETI_SHARE;
        float y = captive.y() - (CLEAR_CELLS + FOOT_CELLS * share * captive.size()) * unit;
        kept.place(g2, daemon ? DAEMON : YETI, Placement.at(captive.x(), y, unit * share, 0, 1)
                .squashed(wide, high).slid(0, -up * (1 - high)), captive.size(), coat, light, alpha);
    }

    private static Placement dragonAt(float x, float y, float heading, float unit) {
        int facing = Math.floorMod(Math.round(heading * DRAGON_FACINGS / (float) (2 * Math.PI)), DRAGON_FACINGS);
        return Placement.at(x, y, unit * DRAGON_SHARE, facing, DRAGON_FACINGS);
    }

    /** The shadow of the Dragon that pours {@code fire}, which goes with it. */
    static void dragonShadow(Graphics2D g2, DragonFireDraw fire, SceneLight light) {
        float down = (DRAGON_BACK_CELLS * DRAGON_SHARE + SHADOW_DOWN_CELLS) * fire.unit();
        KeptPictures.current().part(KEPT).place(g2, DRAGON, dragonAt(fire.x(), fire.y() + down, fire.heading(), fire.unit()), 1f,
                Flat.of(DRAGON_SHADE), light, SHADOW_ALPHA * fire.left());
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
