package td.ui.board;

import td.ui.enemy.EnemyExtents;
import td.ui.enemy.EnemySprites;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.KeptPictures;
import td.ui.paint.Noise;
import td.ui.paint.SceneLight;
import td.ui.paint.SpellLooks;
import td.ui.paint.StillPictures;
import td.ui.paint.Tones;
import td.ui.render.BreachDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.SpellLook;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Paints a breach: the floor shatters like a shell under a weight, over all of the true radius at once, the rift's light
 * in every crack; its shards drop from the middle out, and what it took is dragged down the middle, turning and shrinking.
 * Behind them new crust grows from the rim inward, white-hot at its points, until the hole is shut; then it cools and
 * sinks back into the floor.
 */
final class BreachArt {

    private static final Color RIFT = SpellLooks.color(SpellLook.BREACH);
    private static final Color DEEP = Tones.toward(RIFT, Color.BLACK, 0.92f);
    private static final Color SLAB = Tones.toward(RIFT, Color.BLACK, 0.8f);
    private static final Color WALL_LIT = Tones.toward(RIFT, Color.BLACK, 0.25f);
    private static final Color WALL = Tones.toward(RIFT, Color.BLACK, 0.55f);
    private static final Color HOT = Tones.toward(RIFT, Color.WHITE, 0.62f);
    private static final Color[] CRUST = {Tones.toward(RIFT, Color.BLACK, 0.58f), Tones.toward(RIFT, Color.BLACK, 0.63f),
            Tones.toward(RIFT, Color.BLACK, 0.68f)};
    /** How much darker than new crust the old floor's shards are: all but the floor they broke out of. */
    private static final float OLD = 0.35f;
    /** The share of the crack's time its front takes from the middle to the rim. */
    private static final double RUN = 0.6;
    /** How much of its size a cracked shard keeps, and how far a shard's face lies in from its bright edge. */
    private static final double PARTED = 0.93;
    private static final double FACE = 0.86;
    /** The shares of the fall: the middle drops from, the last shard's later by, each takes, and a shard's own luck. */
    private static final double DROP_FROM = 0.1;
    private static final double DROP_LATER = 0.14;
    private static final double DROPS = 0.24;
    private static final double DROP_LUCK = 0.05;
    /** The shares of the growth: the shards at the middle start by, each takes, and each then cools for. */
    private static final double GROWS_BY = 0.64;
    private static final double GROWS = 0.24;
    private static final double GROW_LUCK = 0.12;
    private static final double COOLS = 0.3;
    /** How white a new shard is, and how much darker the side of it turned from the light. */
    private static final float HEAT = 0.62f;
    private static final float FACET = 0.24f;
    /** How far out the outermost shards that drop lie. */
    private static final double RIM = 0.75;
    /** Shares of the radius: how thick the crust is, and how low the deep's middle lies. */
    private static final double THICK = 0.1;
    private static final double SUNK = 0.12;
    /** The taken: the last sets out at, how far each is swung round, how often it turns over, and its size at the end. */
    private static final double PULL_LATER = 0.12;
    private static final double SWING = 2.4;
    private static final double TURNS = 1.4;
    private static final double SMALL = 0.1;
    /** The steps of heat and of dark a shard walks, so shards filled as one are many. */
    private static final int STEPS = 14;
    private static final int FLAMES = 11;
    private static final double FLAME_LASTS = 0.42;
    private static final double FLAME_HIGH = 0.5;
    /** How far out of the radius a flame or a glow may reach. */
    private static final double ROOM = 1.6;

    private static final KeptPictures.Part<Map<CrustKey, BreachCrust>> CRUSTS = KeptPictures.Part.of(_ -> new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<CrustKey, BreachCrust> eldest) {
            return this.size() > 4;
        }
    });

    private BreachArt() {
    }

    static void paint(Graphics2D g2, BreachDraw b, SceneLight light) {
        BreachCrust crust = KeptPictures.current().part(CRUSTS).computeIfAbsent(new CrustKey(b.seed(), b.radius()),
                key -> BreachCrust.of(key.seed(), key.radius()));
        if (b.fade() < 1) {
            // Shut, the crust stands still, so it fades as the one picture it is by then.
            Composite solid = g2.getComposite();
            if (b.fade() > 0) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - Easing.inOut(b.fade()))));
            }
            still(g2, b, false, g -> floor(g, b, crust));
            if (b.fall() < 1) {
                b.falling().forEach(body -> dragged(g2, b, body, light));
            }
            still(g2, b, true, g -> grown(g, b, crust));
            g2.setComposite(solid);
        }
        BreachReturnArt.paint(g2, b, light);
    }

    private static void still(Graphics2D g2, BreachDraw b, boolean fresh, Consumer<Graphics2D> painting) {
        double out = ROOM * b.radius();
        StillPictures.paint(g2, Layer.of(b, fresh), () -> new Rectangle2D.Double(b.x() - out, b.y() - out, 2 * out, 2 * out), g -> {
            AffineTransform was = g.getTransform();
            g.translate(b.x(), b.y());
            painting.accept(g);
            g.setTransform(was);
        });
    }

    /** The pit, and the shards of the old floor: standing, dropping, and the rim's. */
    private static void floor(Graphics2D g2, BreachDraw b, BreachCrust crust) {
        double r = b.radius();
        double front = b.crack() / RUN;
        if (b.fall() > DROP_FROM && b.grow() < 1) {
            pit(g2, b, crust, r);
        }
        Fills fills = new Fills();
        for (BreachCrust.Shard shard : crust.shards()) {
            double drop = shard.rim() ? 0 : Easing.clamp01((b.fall() - DROP_FROM - DROP_LATER * shard.out() / RIM - DROP_LUCK * shard.luck()) / DROPS);
            if (shard.out() <= front && drop < 1) {
                double sag = drop * drop;
                AffineTransform at = new AffineTransform();
                at.translate(-0.45 * sag * shard.x(), -0.45 * sag * shard.y() + SUNK * r * sag);
                at.rotate((shard.luck() - 0.5) * 2.4 * sag, shard.x(), shard.y());
                double left = 1 - 0.7 * sag;
                double heat = 0.22 * (1 - Easing.inOut(b.crack()));
                fills.add(new Tone(toneOf(shard), true, step(heat), step(sag)), corners(shard, at, left));
            }
        }
        fills.paint(g2, seam(b));
        double burst = Math.sin(Math.PI * Easing.clamp01((b.crack() + b.fall() * 2) / 2));
        Glows.paint(g2, 0, 0, 0.45 * r, HOT, 0.8 * burst);
    }

    /** The light in the cracks: hot as they run, low once the hole is open, out as the crust has shut. */
    private static double seam(BreachDraw b) {
        return (1 - 0.45 * Easing.inOut(b.fall())) * (1 - Easing.inOut(0.75, 1, b.grow()));
    }

    /** The hole: its far wall lit from below, slabs hanging down it, the dark, and the rift's light deep in it. */
    private static void pit(Graphics2D g2, BreachDraw b, BreachCrust crust, double r) {
        g2.setColor(WALL_LIT);
        g2.fill(crust.hole());
        g2.setColor(WALL);
        g2.fill(crust.wall());
        g2.setColor(DEEP);
        g2.fill(crust.deep());
        g2.setColor(SLAB);
        g2.fill(crust.teeth());
        double glow = 0.55 + 0.45 * Math.sin(Math.PI * b.fall());
        Glows.paint(g2, 0, SUNK * r, 0.78 * r, RIFT, 0.8 * glow);
        Glows.paint(g2, 0, SUNK * r, 0.34 * r, HOT, 0.45 * glow);
    }

    /** The new crust, each shard shot inward from its root at the rim's side, over what went down; and the flames. */
    private static void grown(Graphics2D g2, BreachDraw b, BreachCrust crust) {
        double r = b.radius();
        if (b.grow() > 0) {
            Path2D.Double sides = new Path2D.Double();
            for (BreachCrust.Shard shard : crust.shards()) {
                double grown = grown(b, shard);
                if (grown > 0 && b.grow() < starts(shard) + 0.5 * GROWS + COOLS) {
                    double[][] corners = shot(shard, grown);
                    for (int k = 1; k <= 2; k++) {
                        sides.append(BreachCrust.outline(moved(corners, THICK * r * grown * k / 2)), false);
                    }
                }
            }
            Shape clip = g2.getClip();
            g2.clip(crust.hole());
            sides.setWindingRule(Path2D.WIND_NON_ZERO);
            g2.setColor(SLAB);
            g2.fill(sides);
            g2.setClip(clip);
            Fills fills = new Fills();
            for (BreachCrust.Shard shard : crust.shards()) {
                double grown = grown(b, shard);
                if (grown > 0) {
                    double cooled = Easing.inOut((b.grow() - starts(shard) - 0.5 * GROWS) / COOLS);
                    double[][] corners = shot(shard, grown);
                    Tone tone = new Tone(toneOf(shard), false, step(1 - cooled), 0);
                    fills.add(tone, corners);
                    fills.addFacet(tone, facet(shard, shrunk(corners, PARTED * FACE, 0.02)));
                }
            }
            fills.paint(g2, seam(b));
        }
        flames(g2, b, crust, r);
    }

    private static int toneOf(BreachCrust.Shard shard) {
        return (int) (shard.luck() * CRUST.length) % CRUST.length;
    }

    private static int step(double share) {
        return (int) Math.round(share * STEPS);
    }

    private static double starts(BreachCrust.Shard shard) {
        return GROWS_BY * Math.max(0, 1 - shard.out() / RIM) + GROW_LUCK * shard.luck();
    }

    private static double grown(BreachDraw b, BreachCrust.Shard shard) {
        return shard.rim() ? 0 : Easing.out((b.grow() - starts(shard)) / GROWS);
    }

    /** The shard's corners at {@code size} of it, moved as {@code at} says. */
    private static double[][] corners(BreachCrust.Shard shard, AffineTransform at, double size) {
        double[][] corners = shrunk(shard.corners(), size, 0);
        for (double[] corner : corners) {
            at.transform(corner, 0, corner, 0, 1);
        }
        return corners;
    }

    /** The shard {@code grown} of the way out of its root: a needle first, which then fills. */
    private static double[][] shot(BreachCrust.Shard shard, double grown) {
        double[] root = shard.corners()[shard.root()];
        double far = 0;
        for (double[] corner : shard.corners()) {
            far = Math.max(far, Math.hypot(corner[0] - root[0], corner[1] - root[1]));
        }
        double[][] shot = new double[shard.corners().length][];
        for (int i = 0; i < shot.length; i++) {
            double[] corner = shard.corners()[i];
            double share = Math.hypot(corner[0] - root[0], corner[1] - root[1]) / far;
            double here = Math.pow(grown, 1 + 3.5 * (1 - share));
            shot[i] = new double[] {root[0] + (corner[0] - root[0]) * here, root[1] + (corner[1] - root[1]) * here};
        }
        return shot;
    }

    /** The side of a shard, its corners now at {@code corners}, past the ridge from its root over its middle to its tip. */
    private static double[][] facet(BreachCrust.Shard shard, double[][] corners) {
        int count = Math.floorMod(shard.tip() - shard.root(), corners.length) + 1;
        double[][] facet = new double[count + 1][];
        for (int i = 0; i < count; i++) {
            facet[i] = corners[(shard.root() + i) % corners.length];
        }
        double x = 0;
        double y = 0;
        for (double[] corner : corners) {
            x += corner[0] / corners.length;
            y += corner[1] / corners.length;
        }
        facet[count] = new double[] {x, y};
        return facet;
    }

    /** {@code corners} at {@code size} round their middle, that lifted by {@code up} of its height. */
    private static double[][] shrunk(double[][] corners, double size, double up) {
        double x = 0;
        double y = 0;
        for (double[] corner : corners) {
            x += corner[0] / corners.length;
            y += corner[1] / corners.length;
        }
        double[][] shrunk = new double[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            shrunk[i] = new double[] {x + (corners[i][0] - x) * size, y + (corners[i][1] - y) * (size + up)};
        }
        return shrunk;
    }

    private static double[][] moved(double[][] corners, double down) {
        double[][] moved = new double[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            moved[i] = new double[] {corners[i][0], corners[i][1] + down};
        }
        return moved;
    }

    /** Tongues of the rift's light out of the cracks as the floor breaks: each up, and gone. */
    private static void flames(Graphics2D g2, BreachDraw b, BreachCrust crust, double r) {
        for (int i = 0; i < FLAMES; i++) {
            BreachCrust.Shard shard = crust.shards().get((int) (Noise.of(b.seed(), i + 330) * crust.shards().size()));
            double[] at = shard.corners()[0];
            // Never before the crack it comes out of is there.
            double t = (b.fall() - 0.12 - 0.32 * Noise.of(b.seed(), i + 300)) / FLAME_LASTS;
            if (t <= 0 || t >= 1) {
                continue;
            }
            double high = r * FLAME_HIGH * (0.5 + 0.5 * Noise.of(b.seed(), i + 390)) * Math.sin(Math.PI * Math.sqrt(t));
            double x = at[0];
            double y = at[1] - 0.25 * high * t;
            tongue(g2, x, y, high, 0.14 * high, i, ColorAlpha.faded(RIFT, 0.7 * (1 - t * t)));
            tongue(g2, x, y, 0.6 * high, 0.07 * high, i, ColorAlpha.faded(HOT, 0.9 * (1 - t * t)));
        }
    }

    private static void tongue(Graphics2D g2, double x, double y, double high, double wide, int i, Color color) {
        double lean = (i % 2 == 0 ? 0.5 : -0.5) * wide;
        Path2D.Double tongue = new Path2D.Double();
        tongue.moveTo(x, y);
        tongue.curveTo(x - 1.4 * wide, y - 0.25 * high, x - 0.3 * wide + lean, y - 0.55 * high, x + lean, y - high);
        tongue.curveTo(x + 0.5 * wide - lean, y - 0.5 * high, x + 1.4 * wide, y - 0.2 * high, x, y);
        g2.setColor(color);
        g2.fill(tongue);
    }

    /** {@code body} on its way from where it stood down the middle: swung round it, turning over, smaller and darker. */
    private static void dragged(Graphics2D g2, BreachDraw b, EnemyBodyDraw body, SceneLight light) {
        double fromX = body.x() - b.x();
        double fromY = body.y() - b.y();
        double far = Math.hypot(fromX, fromY);
        double later = DROP_FROM + PULL_LATER * Math.min(1, far / b.radius());
        double t = Easing.clamp01((b.fall() - later) / (1 - later));
        if (t <= 0) {
            EnemySprites.paint(g2, body, light);
            return;
        }
        double pull = Math.pow(t, 1.6);
        double left = 1 - pull;
        double angle = Math.atan2(fromY, fromX) + SWING * pull;
        double turn = 2 * Math.PI * TURNS * pull;
        double lift = EnemyExtents.of(body.look(), body.rank()).centre() * body.scale();
        double size = SMALL + (1 - SMALL) * Math.pow(1 - t, 0.8);
        // It turns round its own middle, which stands above the point it is placed by.
        double x = b.x() + far * left * Math.cos(angle) - lift * size * Math.sin(turn);
        double y = b.y() + far * left * Math.sin(angle) + SUNK * b.radius() * pull - lift * left + lift * size * Math.cos(turn);
        EnemyBodyDraw there = new EnemyBodyDraw(body.look(), (float) x, (float) y, body.headingRadians(), body.scale(),
                body.cloakProgress(), body.rank(), body.walked(), body.cast(), body.body());
        EnemySprites.paintTumbling(g2, there, turn, size, light, DEEP, 0.92 * t * t);
    }

    /**
     * What colours a shard: which of the crust's tones it is, whether it is of the old floor, and in {@link #STEPS} how hot
     * a crack or its growth leaves it and how deep in the dark it is.
     */
    private record Tone(int crust, boolean old, int heat, int dark) {

        Color face() {
            Color cold = this.old ? Tones.toward(CRUST[this.crust], Color.BLACK, OLD) : CRUST[this.crust];
            return Tones.toward(Tones.toward(cold, HOT, this.whiteness()), DEEP, (float) this.dark / STEPS);
        }

        Color edge() {
            return Tones.toward(this.face(), HOT, (0.16f + 0.5f * this.whiteness()) * (1 - (float) this.dark / STEPS));
        }

        Color light(double seam) {
            return Tones.toward(SLAB, HOT, (float) (this.old ? seam : Math.max(seam, (double) this.heat / STEPS)));
        }

        private float whiteness() {
            return (this.old ? 1f : HEAT) * this.heat / STEPS;
        }
    }

    /** The shards of one paint, those of a tone filled as one: the light in the cracks round them, their edges, their faces. */
    private static final class Fills {

        private final Map<Tone, Parts> parts = new LinkedHashMap<>();

        void add(Tone tone, double[][] corners) {
            Parts of = this.parts.computeIfAbsent(tone, _ -> new Parts());
            of.whole().append(BreachCrust.outline(corners), false);
            of.edge().append(BreachCrust.outline(shrunk(corners, PARTED, 0)), false);
            of.face().append(BreachCrust.outline(shrunk(corners, PARTED * FACE, 0.02)), false);
        }

        void addFacet(Tone tone, double[][] corners) {
            this.parts.get(tone).facet().append(BreachCrust.outline(corners), false);
        }

        void paint(Graphics2D g2, double seam) {
            this.parts.forEach((tone, of) -> {
                if (tone.dark() == 0) {
                    g2.setColor(tone.light(seam));
                    g2.fill(of.whole());
                }
            });
            this.parts.forEach((tone, of) -> {
                g2.setColor(tone.edge());
                g2.fill(of.edge());
                g2.setColor(tone.face());
                g2.fill(of.face());
                g2.setColor(Tones.toward(tone.face(), Color.BLACK, FACET));
                g2.fill(of.facet());
            });
        }

        private record Parts(Path2D.Double whole, Path2D.Double edge, Path2D.Double face, Path2D.Double facet) {

            Parts() {
                this(new Path2D.Double(), new Path2D.Double(), new Path2D.Double(), new Path2D.Double());
            }
        }
    }

    private record CrustKey(int seed, float radius) {
    }

    /** One of a breach's two layers, the new crust or what lies under it, by all its painting reads. */
    private record Layer(int seed, float x, float y, float radius, float crack, float fall, float grow, boolean fresh) {

        static Layer of(BreachDraw b, boolean fresh) {
            return new Layer(b.seed(), b.x(), b.y(), b.radius(), b.crack(), b.fall(), b.grow(), fresh);
        }
    }
}
