package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.LoadedMissile;
import td.ui.render.MissileRingDraw;
import td.ui.render.NestDraw;
import td.ui.render.NestEgg;
import td.ui.render.TowerLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/**
 * The nest of an Aerie: one clutch of crystal eggs heaped in one bowl at the front right of its foot, the bowl in its
 * design's material. Each egg is its missile's kind; an empty place is a dark hollow; the sending egg splits and its
 * missile climbs out of it on a short wake of light. While a Release waits every egg is haloed, and while a Hatching
 * runs a crack of light crosses each. The bowl is kept as two pictures per look, tier and count, its back under the
 * eggs and its front rim over them; each egg is a stamp per kind, state and size.
 */
final class NestArt {

    /** A missile on the near side of the ring is drawn up to this much longer than one on the far side. */
    private static final double NEST_NEAR_GROWTH = 0.18;
    private static final double LIFT = BeingPainter.LIFT;
    private static final long SEED = 11;

    private static final Color FROST_EGG = new Color(0xa6dcf6);
    private static final Color RUBY_EGG = new Color(0xe24a62);
    private static final Color SHADE_EGG = new Color(0x86c4ac);
    private static final Color SPENT = new Color(0x080a10);
    private static final Color SEAM = new Color(0x07080c);
    private static final Color UNDERSIDE = new Color(0x10141c);
    private static final Color TWIG_DARK = new Color(0x10202c);

    /** Which way each place's egg leans, in degrees: no two alike side by side. */
    private static final double[] LEAN = {200, 20, 120, 250, 60, 160, 330, 100, 10, 230, 80};
    /** How far each piece of the rim stands out past the eggs, in egg radii: the bowl's uneven edge. */
    private static final double[] RIM_OUT = {1.3, 1.6, 1.2, 1.5, 1.75, 1.25, 1.45, 1.15, 1.6, 1.35, 1.5, 1.2, 1.7, 1.3,
        1.4, 1.55, 1.25, 1.45};
    /** The rim holds this many pieces more than the clutch holds eggs. */
    private static final int RIM_MORE = 8;
    private static final double RIM_TURN = 0.3;
    /** An egg's size is kept in this many steps to a cell. */
    private static final double SIZE_STEPS = 400;
    /** A ruby point stands out of the rubble's rim at every this many pieces. */
    private static final int RUBBLE_POINT = 4;

    private static final Cradle TWIGS = new Cradle(AerieWorks.HOLLOW,
            BeingPainter.mix(AerieWorks.AERIE, TWIG_DARK, 0.62), (w, x0, y0, x1, y1, _, i) -> {
                Color twig = i % 2 == 0 ? BeingPainter.mix(AerieWorks.AERIE, Color.WHITE, 0.15)
                        : BeingPainter.mix(AerieWorks.AERIE, TWIG_DARK, 0.35);
                double dx = (x1 - x0) * 0.3;
                double dy = (y1 - y0) * 0.3;
                w.limb(x0 - dx, y0 - dy, 0.014 + 0.01 * (i % 2), 0.017, x1 + dx, y1 + dy, 0.024 - 0.01 * (i % 2), 0.013,
                        twig);
            });
    private static final Cradle RUBBLE = new Cradle(AerieWorks.RUBY_CUP, AerieWorks.RUBY_ROCK,
            (w, x0, y0, x1, y1, e, i) -> {
                w.stone(x0, y0, 0.015, e * (0.62 + 0.12 * (i % 3)),
                        BeingPainter.mix(AerieWorks.RUBY_ROCK, Color.WHITE, 0.05 * (i % 3)));
                if (i % RUBBLE_POINT == 1) {
                    w.shard((x0 + x1) / 2, (y0 + y1) / 2, 0.01, 0.075, 0.017, 0.3, Math.atan2(y0 - y1, x1 - x0),
                            BeingPainter.mix(AerieWorks.RUBY, AerieWorks.RUBY_ROSE, 0.2), 1);
                }
            });
    private static final Cradle IRON = new Cradle(AerieWorks.SHADE_DARKER,
            BeingPainter.mix(AerieWorks.SHADE_DARK, AerieWorks.SHADE_LIGHT, 0.3), (w, x0, y0, x1, y1, e, i) -> {
                w.limb(x0, y0, 0.016, e * 0.42, x1, y1, 0.016, e * 0.42, i % 2 == 0 ? AerieWorks.SHADE_DARK
                        : BeingPainter.mix(AerieWorks.SHADE_DARK, AerieWorks.SHADE_DARKER, 0.4));
                w.flow(x0, y0, 0.016 + e * 0.4, 0.007, x1, y1, 0.016 + e * 0.4, 0.007,
                        BeingPainter.mix(AerieWorks.SHADE_DARK, AerieWorks.SHADE_LIGHT, 0.55));
            });
    private static final Color MARBLE_SHADOW = BeingPainter.mix(AerieWorks.MARBLE, AerieWorks.MARBLE_SHADOW, 0.35);
    private static final Color MARBLE_BAND = BeingPainter.mix(MARBLE_SHADOW, BurstWorks.IRON_DARK, 0.3);
    private static final Cradle MARBLE_BAND_BOWL = new Cradle(BeingPainter.mix(MARBLE_SHADOW, BurstWorks.IRON_DARK, 0.55),
            WorkFooting.GOLD, (w, x0, y0, x1, y1, e, i) -> w.limb(x0, y0, 0.02, e * 0.5, x1, y1, 0.02, e * 0.5,
                    i % 2 == 0 ? MARBLE_BAND : BeingPainter.mix(MARBLE_BAND, AerieWorks.MARBLE, 0.2)));

    private NestArt() {
    }

    /** A piece of a bowl's rim from ({@code x0}, {@code y0}) to ({@code x1}, {@code y1}), the {@code i}th round it. */
    @FunctionalInterface
    private interface Rim {
        void lay(BeingSketch w, double x0, double y0, double x1, double y1, double e, int i);
    }

    /** What a design lays its clutch in: the bowl's floor {@code lining} inside a {@code lip}, its rim laid round. */
    private record Cradle(Color lining, Color lip, Rim rim) {
    }

    /** One kept half of a bowl: its look, tier and count, which half, and the scale and light it is painted in. */
    private record BowlLook(TowerLook look, int shape, int scale, SceneLight light) {

        static BowlLook of(TowerLook look, int tier, int places, boolean front, int scale, SceneLight light) {
            return new BowlLook(look, tier | places << 4 | (front ? 1 : 0) << 8, scale, light);
        }
    }

    /** One kept egg: its kind, and in {@code shape} its state, size step and place, and the scale and light. */
    private record EggLook(LoadedMissile kind, int shape, int scale, SceneLight light) {
    }

    /** What an egg shows: held plain, held while a Release waits or a Hatching runs, empty, or sending its missile. */
    private enum Shown {
        HELD,
        READY,
        HATCHING,
        READY_HATCHING,
        EMPTY,
        SENDING
    }

    /** The nest at an Aerie's foot: its bowl, every place back to front, and the bowl's front rim over them. */
    static void paint(Graphics2D g2, NestDraw nest, int scale, SceneLight light) {
        int places = nest.places().size();
        if (places == 0) {
            return;
        }
        NestClutch clutch = NestClutch.of(nest.look(), nest.tier(), places);
        float x = nest.centerX();
        float y = (float) (nest.centerY() - LIFT * clutch.z() * scale);
        bowl(g2, nest, clutch, false, x, y, scale, light);
        for (int rank = clutch.places() - 1; rank >= 0; rank--) {
            NestClutch.Egg egg = clutch.eggs().get(rank);
            egg(g2, nest.places().get(rank), shown(nest, nest.places().get(rank)), egg,
                    (float) (x + egg.x() * scale), (float) (y + egg.y() * scale), scale, light);
        }
        bowl(g2, nest, clutch, true, x, y, scale, light);
    }

    private static Shown shown(NestDraw nest, NestEgg place) {
        return switch (place.state()) {
            case EMPTY -> Shown.EMPTY;
            case SENDING -> Shown.SENDING;
            case HELD -> {
                boolean hatching = nest.hatching() > 0f;
                if (nest.releaseReady()) {
                    yield hatching ? Shown.READY_HATCHING : Shown.READY;
                }
                yield hatching ? Shown.HATCHING : Shown.HELD;
            }
        };
    }

    /** The bowl's back (its floor, lip, the seams between the eggs and the rim behind them) or its front rim. */
    private static void bowl(Graphics2D g2, NestDraw nest, NestClutch clutch, boolean front, float x, float y, int scale,
                             SceneLight light) {
        double reach = (clutch.reach() + clutch.unit() + 0.05) * scale;
        float cx = (float) (x + clutch.centerX() * scale);
        float cy = (float) (y + clutch.centerY() * scale);
        Stamps.paint(g2, BowlLook.of(nest.look(), nest.tier(), clutch.places(), front, scale, light), cx, cy, -reach,
                -reach - LIFT * 0.1 * scale, reach, reach,
                g -> BeingPainter.paint(g, BurstWorks.done(bowlBuilt(clutch, cradleOf(nest.look()), front)), 0, scale,
                        light, SEED));
    }

    private static Cradle cradleOf(TowerLook look) {
        return switch (look) {
            case RUBY, BLOODSTONE -> RUBBLE;
            case SHADE -> IRON;
            case WHITE -> MARBLE_BAND_BOWL;
            case AERIE, SNIPER, BURST, STORMCALLER, HEXER, OBELISK, BURDEN, GRAVITY, UMBRA, BEACON, MORTAR, SCORCHER,
                 SOULFIRE -> TWIGS;
        };
    }

    /**
     * Half the bowl under a clutch, round the clutch's middle, its floor at height 0. The back: a flat lining under every
     * egg and its lip, sunk in the depth order so it lies under the eggs behind it too; each egg's shadow down and right
     * of it, the dark seam that keeps touching eggs apart; and the rim's pieces behind the clutch. The front: the rest
     * of the rim.
     */
    private static BeingSketch bowlBuilt(NestClutch clutch, Cradle cradle, boolean front) {
        BeingSketch w = new BeingSketch();
        double e = clutch.unit();
        double cx = clutch.centerX();
        double cy = clutch.centerY();
        if (!front) {
            double nearest = Double.MAX_VALUE;
            for (NestClutch.Egg egg : clutch.eggs()) {
                nearest = Math.min(nearest, egg.y() - cy);
            }
            double floor = nearest - 1.9 * e;
            for (NestClutch.Egg egg : clutch.eggs()) {
                sunk(w, egg.x() - cx, egg.y() - cy, 0.004, floor - 0.004, egg.size() + e * 0.75, cradle.lip());
            }
            for (NestClutch.Egg egg : clutch.eggs()) {
                sunk(w, egg.x() - cx, egg.y() - cy, 0.006, floor, egg.size() + e * 0.45, cradle.lining());
            }
            for (NestClutch.Egg egg : clutch.eggs()) {
                double s = egg.size();
                sunk(w, egg.x() - cx + s * 0.3, egg.y() - cy + s * 0.35, 0.008, floor + 0.002, s * 1.08, SEAM);
            }
        }
        int pieces = Math.min(RIM_OUT.length, RIM_MORE + clutch.places());
        double[] rx = new double[pieces];
        double[] ry = new double[pieces];
        for (int j = 0; j < pieces; j++) {
            double a = 2 * Math.PI * j / pieces + RIM_TURN;
            double ux = Math.cos(a);
            double uy = Math.sin(a);
            double out = -Double.MAX_VALUE;
            for (NestClutch.Egg egg : clutch.eggs()) {
                out = Math.max(out, (egg.x() - cx) * ux + (egg.y() - cy) * uy + egg.size());
            }
            out += (RIM_OUT[j] - 1) * e;
            rx[j] = out * ux;
            ry[j] = out * uy;
        }
        for (int j = 0; j < pieces; j++) {
            int next = (j + 1) % pieces;
            boolean before = Math.sin(2 * Math.PI * (j + 0.5) / pieces + RIM_TURN) > 0;
            if (before == front) {
                cradle.rim().lay(w, rx[j], ry[j], rx[next], ry[next], e, j);
            }
        }
        return w;
    }

    /** A flat disc that shows at ({@code x}, {@code y}, {@code z}) but is painted at {@code depth} in the depth order. */
    private static void sunk(BeingSketch w, double x, double y, double z, double depth, double r, Color c) {
        double back = (y + z - depth) / (1 + 1 / LIFT);
        w.lamp(x, y - back, z - back / LIFT, r, c);
    }

    /** One place's egg, as it stands, on its ground point {@code x, y} in board pixels. */
    private static void egg(Graphics2D g2, NestEgg place, Shown shown, NestClutch.Egg egg, float x, float y, int scale,
                            SceneLight light) {
        int sizeStep = Math.max(1, (int) Math.round(egg.size() * SIZE_STEPS));
        double s = sizeStep / SIZE_STEPS;
        double reach = 3.2 * s * scale;
        double high = (shown == Shown.SENDING ? NestClutch.CLIMB + 3 * s : 1.6 * s) * LIFT * scale + reach;
        Stamps.paint(g2, new EggLook(place.kind(), shown.ordinal() | sizeStep << 4 | egg.place() << 16, scale, light), x,
                y, -reach, -high, reach, reach,
                g -> BeingPainter.paint(g, BurstWorks.done(eggBuilt(colourOf(place.kind()), shown, s, egg.place())), 0,
                        scale, light, SEED));
    }

    private static Color colourOf(LoadedMissile kind) {
        return switch (kind) {
            case FROST -> FROST_EGG;
            case RUBY -> RUBY_EGG;
            case SHADE -> SHADE_EGG;
        };
    }

    /**
     * An egg of {@code kind}'s colour, {@code s} round, on its ground point. Held, its underside turned from the light
     * is a darker plane and its light is painted with it; empty, a dark hollow; sending, two halves of its shell either
     * side of a hollow and a wake of light climbing out of it.
     */
    private static BeingSketch eggBuilt(Color kind, Shown shown, double s, int place) {
        BeingSketch w = new BeingSketch();
        switch (shown) {
            case EMPTY -> w.lamp(0, 0, 0.008, s * 0.85, SPENT);
            case SENDING -> {
                w.lamp(0, 0, 0.008, s * 0.8, SPENT);
                for (int side = -1; side <= 1; side += 2) {
                    w.limb(side * s * 0.6, 0, s * 0.5, s * 0.66, side * s * 1.2, s * 0.2, s * 1.05, s * 0.4,
                            BeingPainter.mix(kind, Color.BLACK, 0.1));
                }
                w.flow(0, 0, s, 0.014, 0, 0, NestClutch.CLIMB + 0.04, 0.05, BeingPainter.mix(kind, Color.WHITE, 0.55));
                w.halo(0, 0, NestClutch.CLIMB - 0.04, s * 2.6, kind, 0.55);
            }
            case HELD, READY, HATCHING, READY_HATCHING -> held(w, kind, shown, s, place);
        }
        return w;
    }

    private static void held(BeingSketch w, Color kind, Shown shown, double s, int place) {
        boolean ready = shown == Shown.READY || shown == Shown.READY_HATCHING;
        Color shell = ready ? BeingPainter.mix(kind, Color.WHITE, 0.35) : kind;
        double lean = Math.toRadians(LEAN[place % LEAN.length]);
        double lx = Math.cos(lean) * s * 0.4;
        double ly = Math.sin(lean) * s * 0.4;
        w.ball(s * 0.18, s * 0.22, s * 0.62, s * 0.98, BeingPainter.mix(shell, UNDERSIDE, 0.55));
        w.limb(-lx * 0.3, -ly * 0.3, s * 0.68, s * 0.9, lx, ly, s * 1.45, s * 0.6, shell);
        sunk(w, lx - s * 0.3, ly - s * 0.12, s * 1.5, s * 1.02, s * 0.24, BeingPainter.mix(shell, Color.WHITE, 0.8));
        if (shown == Shown.HATCHING || shown == Shown.READY_HATCHING) {
            double[] up = {0, 0.25, 1};
            double t = s * 1.58;
            w.mark(Color.WHITE, s * 0.42, up, lx - s * 0.6, ly + s * 0.05, t, lx - s * 0.2, ly - s * 0.25, t,
                    lx + s * 0.15, ly + s * 0.2, t, lx + s * 0.6, ly - s * 0.08, t);
            w.halo(0, 0, s * 1.2, s * 2.2, Color.WHITE, 0.45);
        }
        if (ready) {
            w.halo(0, 0, s * 1.1, s * 2.8, kind, 0.75);
        }
    }

    /**
     * The nest's missiles spread evenly on a flattened level ring round the tower's top, the first at the draw's phase,
     * each turned along the ring and drawn a little longer on its near side.
     */
    static void missileRing(Graphics2D g2, MissileRingDraw nest) {
        AffineTransform save = g2.getTransform();
        float r = nest.ringRadius();
        int count = nest.missiles().size();
        for (int i = 0; i < count; i++) {
            double a = nest.phaseRadians() + Math.PI * 2 * i / count;
            g2.translate(nest.centerX() + Math.cos(a) * r, nest.centerY() + Math.sin(a) * r * TowerLifeArt.ORBIT_SQUASH);
            g2.rotate(Math.atan2(Math.cos(a) * TowerLifeArt.ORBIT_SQUASH, -Math.sin(a)));
            MissileArt.paint(g2, nest.missiles().get(i),
                    (float) (nest.missileLength() * (1 - NEST_NEAR_GROWTH + NEST_NEAR_GROWTH * Math.sin(a))),
                    nest.releaseReady());
            g2.setTransform(save);
        }
    }
}
