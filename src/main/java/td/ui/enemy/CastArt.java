package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.Noise;
import td.ui.render.ArrivalDraw;
import td.ui.render.AuraBreathDraw;
import td.ui.render.CastGatherDraw;
import td.ui.render.CastLook;
import td.ui.render.CastReleaseDraw;
import td.ui.render.ShovedDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;

/**
 * An enemy's casts, told by their family's piece ({@link CastPieces}): pieces close in round a caster that winds one up
 * and fly out to the ability's reach as it releases it. A summons runs the other way: its darts draw back and then shoot
 * in, and fly out again round whoever arrives.
 */
final class CastArt {

    private static final int PIECES = 5;
    /** A summons works on nobody near it and a whole swarm may burst at once, so it has fewer pieces and a fainter ring. */
    private static final int SUMMONS_PIECES = 3;
    private static final double SUMMONS_RING_ALPHA = 0.35;
    /** How far a piece strays from its even place round the caster, in shares of the way to the next, and from its siblings' size. */
    private static final double STRAYS = 0.5;
    private static final double SIZE_SPREAD = 0.3;
    /** Where the pieces start and end as they gather, in cells from the caster's middle. */
    private static final double GATHER_FAR = 0.74;
    private static final double GATHER_NEAR = 0.42;
    private static final double GATHER_TURN = 1.6;
    private static final double GATHERED_SIZE = 0.17;
    /** Over which share of a wind-up the pieces grow. */
    private static final double GATHER_GROWS = 0.35;
    /** A thrown piece is this large, in cells, and larger with its reach, to this. */
    private static final double THROWN_SIZE = 0.2;
    private static final double THROWN_GROWTH = 0.03;
    private static final double THROWN_LARGEST = 0.3;
    /** The share of its time a release takes to reach its reach. */
    private static final double REACHED_BY = 0.5;
    private static final double REWIND_TURN = 1.5;
    /** Thrown pieces stop this share of the way to the reach, so the ring that shows it runs clear of them. */
    private static final double THROWN_SHORT = 0.8;
    /** Where a summons' tears are gone, in cells from the caster's middle. */
    private static final double SHOT_IN = 0.3;
    /** The share of its time a summons' ring stays at its reach before it is drawn in. */
    private static final double DRAWN_IN_FROM = 0.35;
    private static final double RING_ALPHA = 0.7;
    /** The share of a release over which its ring comes up. */
    private static final double RING_SHOWS = 0.2;
    private static final double HAIRLINE_PALE = 0.3;
    private static final double HALO_WIDTH = 0.06;
    private static final double HALO_ALPHA = 0.16;
    private static final double HAIRLINE_WIDTH = 0.02;
    /** Well under a release ring's, so a lane of auras stays quiet. */
    private static final double BREATH_RING_ALPHA = 0.3;
    /** The tear a new enemy comes out of, in body radii, and the shares of its time by which it is open and from which it closes. */
    private static final double TEAR_HIGH = 2.1;
    private static final double TEAR_WIDE = 1.1;
    private static final double TEAR_OPEN = 0.25;
    private static final double TEAR_CLOSES = 0.35;
    private static final double TEAR_DARK = 0.72;
    /** The wind behind a shoved enemy, in body radii. */
    private static final int GUSTS = 3;
    private static final double GUST_APART = 0.8;
    private static final double GUST_FROM = 1.3;
    private static final double GUST_DRIFT = 1.1;
    private static final double GUST_SIZE = 1.3;
    private static final double GUST_GROWS = 0.15;

    private CastArt() {
    }

    /** A caster gathering its cast: the family's pieces closing in round it, a summons' drawing back. */
    static void paintGather(Graphics2D g2, CastGatherDraw gather, int scale) {
        double woundUp = Easing.clamp01(gather.progress());
        if (woundUp <= 0 || gather.alpha() <= 0f) {
            return;
        }
        double in = Easing.inOut(woundUp);
        double out = gather.look() == CastLook.SUMMON ? GATHER_NEAR + (GATHER_FAR - GATHER_NEAR) * in
                : GATHER_FAR + (GATHER_NEAR - GATHER_FAR) * in;
        int count = piecesOf(gather.look());
        double size = GATHERED_SIZE * Easing.out(woundUp / GATHER_GROWS);
        // A rewind's arrows run back the way they point.
        double turn = (gather.look() == CastLook.REWIND ? GATHER_TURN : -GATHER_TURN) * (1 - in);
        faded(g2, gather.alpha(), () -> {
            for (int i = 0; i < count; i++) {
                piece(g2, gather.look(), EnemyLooks.castColor(gather.look(), gather.color()), gather.centerX(), gather.centerY(),
                        wayOf(i, count, gather.seed()) + turn, out * scale, size * scale * sizeOf(i, gather.seed()));
            }
        });
    }

    /**
     * A release: the pieces it gathered thrown out to its reach in the colour of what it gave, with a ring that shows how far
     * that is, all gone by its end, so nothing lingers over what the cast did. A summons' tears are drawn in to the caster.
     */
    static void paintRelease(Graphics2D g2, CastReleaseDraw release, int scale) {
        double progress = Easing.clamp01(release.progress());
        if (progress >= 1 || release.alpha() <= 0f) {
            return;
        }
        boolean isIn = release.look() == CastLook.SUMMON;
        int count = piecesOf(release.look());
        Color color = EnemyLooks.castColor(release.look(), release.color());
        double reach = release.radius();
        double run = Easing.out(progress / REACHED_BY);
        double dies = 1 - Easing.inOut(REACHED_BY, 1, progress);
        double grown = GATHERED_SIZE + (Math.min(THROWN_LARGEST, THROWN_SIZE + THROWN_GROWTH * reach / scale) - GATHERED_SIZE) * run;
        double near = Math.min(reach * 0.5, GATHER_NEAR * scale);
        double far = Math.max(GATHER_FAR * scale, reach);
        double in = Easing.inOut(progress);
        double at = isIn ? scale * (GATHER_FAR + (SHOT_IN - GATHER_FAR) * in) : near + (reach * THROWN_SHORT - near) * run;
        double size = scale * (isIn ? GATHERED_SIZE * Math.sqrt(1 - in) : grown * dies);
        double ring = isIn ? far + (near - far) * Easing.inOut(DRAWN_IN_FROM, 1, progress) : near + (reach - near) * run;
        double shows = Math.min(1, progress / RING_SHOWS) * dies;
        double turn = release.look() == CastLook.REWIND ? -REWIND_TURN * run : 0;
        faded(g2, release.alpha(), () -> {
            ring(g2, release.centerX(), release.centerY(), ring, scale, color, (isIn ? SUMMONS_RING_ALPHA : RING_ALPHA) * shows);
            for (int i = 0; i < count; i++) {
                piece(g2, release.look(), color, release.centerX(), release.centerY(), wayOf(i, count, release.seed()) + turn, at,
                        size * sizeOf(i, release.seed()));
            }
        });
    }

    /**
     * An aura swelling from its caster to its reach: a hairline going out, quiet beside a release. No field under it: a
     * lane of auras would fill the board with it.
     */
    static void paintBreath(Graphics2D g2, AuraBreathDraw breath, int scale) {
        double swell = Easing.clamp01(breath.progress());
        ring(g2, breath.centerX(), breath.centerY(), breath.radius() * swell, scale, EnemyLooks.givenColor(breath.color()),
                BREATH_RING_ALPHA * Math.sin(swell * Math.PI) * breath.alpha());
    }

    /** An enemy that did not come by the gate: the tear it steps out of, closing behind it. */
    static void paintArrival(Graphics2D g2, ArrivalDraw arrival) {
        double progress = Easing.clamp01(arrival.progress());
        double open = Easing.out(progress / TEAR_OPEN) * (1 - Easing.inOut(TEAR_CLOSES, 1, progress));
        if (open <= 0) {
            return;
        }
        double high = arrival.scale() * TEAR_HIGH * (0.5 + 0.5 * Math.sqrt(open));
        double wide = arrival.scale() * TEAR_WIDE * open;
        Color color = EnemyLooks.castColor(CastLook.SUMMON);
        AffineTransform upright = AffineTransform.getTranslateInstance(arrival.x(), arrival.y());
        upright.rotate(-Math.PI / 2);
        g2.setColor(BeingPainter.mix(color, Color.WHITE, HAIRLINE_PALE));
        g2.fill(upright.createTransformedShape(CastPieces.tear(high, wide)));
        g2.setColor(BeingPainter.mix(color, Color.BLACK, TEAR_DARK));
        g2.fill(upright.createTransformedShape(CastPieces.tear(high * 0.8, wide * CastPieces.TEAR_INNER)));
    }

    /** Wind behind an enemy a gust carried: gusts up its body, left behind as they thin away. */
    static void paintShoved(Graphics2D g2, ShovedDraw shoved) {
        double progress = Easing.clamp01(shoved.progress());
        double left = 1 - Easing.inOut(progress);
        if (left <= 0) {
            return;
        }
        double r = shoved.scale();
        double backX = -Math.cos(shoved.heading());
        double backY = -Math.sin(shoved.heading());
        Color color = EnemyLooks.castColor(CastLook.SHOVE);
        for (int i = 0; i < GUSTS; i++) {
            double aside = r * GUST_APART * (i - (GUSTS - 1) / 2.0);
            // The middle one trails furthest, as wind closes behind a body.
            double behind = r * (GUST_FROM + GUST_DRIFT * Easing.out(progress) + (i == 1 ? 0.6 : 0));
            CastPieces.paint(g2, CastLook.SHOVE, color, shoved.x() + backX * behind - backY * aside,
                    shoved.y() + backY * behind + backX * aside, r * GUST_SIZE * left * Math.min(1, progress / GUST_GROWS) * (i == 1 ? 1 : 0.75), shoved.heading());
        }
    }

    private static void piece(Graphics2D g2, CastLook look, Color color, double x, double y, double way, double out, double size) {
        CastPieces.paint(g2, look, color, x + Math.cos(way) * out, y + Math.sin(way) * out, size, way);
    }

    private static int piecesOf(CastLook look) {
        return look == CastLook.SUMMON ? SUMMONS_PIECES : PIECES;
    }

    /** The way to piece {@code i} of {@code count} round the caster {@code seed} tells apart, so no two casters' pieces stand alike. */
    private static double wayOf(int i, int count, float seed) {
        int caster = Float.floatToIntBits(seed);
        return (i + Noise.of(caster, PIECES) + STRAYS * (Noise.of(caster, i) - 0.5)) * Math.TAU / count;
    }

    /** How large piece {@code i} is beside its siblings. */
    private static double sizeOf(int i, float seed) {
        return 1 + SIZE_SPREAD * (Noise.of(Float.floatToIntBits(seed), i + PIECES + 1) - 0.5);
    }

    /** A hairline over a faint halo, at its true radius and filled anew each frame, so it widens without a step. */
    private static void ring(Graphics2D g2, double x, double y, double radius, int scale, Color color, double alpha) {
        if (alpha <= 0.01 || radius <= 0) {
            return;
        }
        double device = Math.max(1e-6, g2.getTransform().getScaleX());
        Color line = BeingPainter.mix(color, Color.WHITE, HAIRLINE_PALE);
        Stroke saved = g2.getStroke();
        Ellipse2D.Double circle = circle(x, y, radius);
        g2.setStroke(new BasicStroke((float) Math.max(2.5 / device, scale * HALO_WIDTH)));
        g2.setColor(ColorAlpha.faded(line, alpha * HALO_ALPHA));
        g2.draw(circle);
        g2.setStroke(new BasicStroke((float) Math.max(1 / device, scale * HAIRLINE_WIDTH)));
        g2.setColor(ColorAlpha.faded(line, alpha));
        g2.draw(circle);
        g2.setStroke(saved);
    }

    private static Ellipse2D.Double circle(double x, double y, double radius) {
        return new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2);
    }

    private static void faded(Graphics2D g2, float alpha, Runnable painting) {
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        painting.run();
        g2.setComposite(composite);
    }
}
