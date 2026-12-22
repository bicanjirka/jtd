package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPictures;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.being.Placement;
import td.ui.being.Skin;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.KeptPictures;
import td.ui.paint.SceneLight;
import td.ui.render.EffectLook;
import td.ui.render.MenhirDraw;
import td.ui.render.TowerLook;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * A Menhir: the Obelisk's own stone of Tier 0 set straight on the lane, its rune lit, painted as kept pictures. It drops
 * from the sky onto the veil it casts and lands with a jolt and a kick of dust. Its wear is cut into its broad face as
 * cracks, a step at a time, while its rune's light sinks. Worn through, it splits along its cracks and its halves fall
 * apart; at its time it sinks into the ground.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class MenhirArt {

    private static final long SEED = 7;
    private static final long PIXEL_BUDGET = 4_000_000L;
    private static final long COAT_PIXEL_BUDGET = 8_000_000L;
    private static final KeptPictures.Part<Kept> KEPT = KeptPictures.Part.of(Kept::new);

    /** The Obelisk's stone of Tier 0, standing on the ground rather than on a footing. */
    private static final MenhirCut CUT = grounded(MenhirCut.of(0));
    /** Its wear shows in this many steps of cracks; the rune's light left at each step, none worn to all of it. */
    private static final int WEAR_STEPS = 3;
    private static final double[] LIGHT_LEFT = {1, 0.8, 0.62, 0.46};
    /** How far the rune's glow reaches, in cells, and how strong it is unworn. */
    private static final double GLOW_REACH = 0.26;
    private static final double GLOW_STRENGTH = 0.55;
    /** A crack's groove and the lit lip under it, as shares of the rune's stroke: wide enough to read on a small board. */
    private static final double CRACK = 0.7;
    private static final double CRACK_LIP = 0.9;

    /**
     * Each crack, a step of wear each: its points on the broad face as across (-1 left edge, 1 right edge) and up (0
     * foot, 1 crown). A later step runs an earlier crack on, so the cracks spread and meet.
     */
    private static final double[][][] CRACKS = {
        {{1.0, 0.8}, {0.62, 0.74}, {0.7, 0.64}, {0.3, 0.57}},
        {{0.3, 0.57}, {0.36, 0.5}, {0.08, 0.46}},
        {{-1.0, 0.36}, {-0.6, 0.41}, {-0.52, 0.32}, {-0.16, 0.3}},
        {{0.08, 0.46}, {-0.06, 0.4}, {-0.16, 0.3}, {0.0, 0.2}, {-0.12, 0.1}, {-0.04, 0.0}},
        {{-0.7, 0.96}, {-0.5, 0.88}, {-0.62, 0.8}},
    };
    /** How many of {@link #CRACKS} each step of wear shows. */
    private static final int[] CRACKS_SHOWN = {0, 1, 3, 5};
    /**
     * The chips broken off its outline where a crack meets it: the crack's end on the broad face, across and up, and the
     * outline cut away round it, in the stone's size from there, reaching out past its edges. How many each step of wear
     * has lost.
     */
    private static final double[][] CHIP_AT = {{1.0, 0.8}, {-0.7, 0.96}};
    private static final double[][][] CHIPPED = {
        {{0.3, -0.07}, {0.02, -0.035}, {-0.045, 0}, {0.02, 0.03}, {0.3, 0.05}},
        {{-0.3, 0.06}, {-0.12, 0.05}, {-0.02, 0}, {0.03, -0.06}, {0.05, -0.3}, {-0.3, -0.3}},
    };
    private static final int[] CHIPS_LOST = {0, 0, 1, 2};
    /** The stone with each step's chips cut away, in its own size round its foot, cut out of a box past its reach. */
    private static final Shape[] UNCHIPPED = unchipped();
    /** Worn through, the stone splits along its cracks: from this point of the crown to this point of the foot. */
    private static final double[] SPLIT_TOP = {1.0, 0.8};
    private static final double[] SPLIT_FOOT = {-0.04, 0.0};
    /** It stands this much larger than on its Obelisk's footing, so that its crown and rune clear an enemy it holds. */
    private static final float STONE_SCALE = 2f;

    /** How high it falls from, in cells; how far into its fall it is seen whole. */
    private static final double FALLS = 2.4;
    private static final double SEEN_FROM = 0.35;
    /** Landing, it squashes this much and springs back. */
    private static final double LANDING_WIDE = 0.12;
    private static final double LANDING_LOW = 0.16;
    /** The veil under it as it falls: how wide against its foot, and how small from high up. */
    private static final double VEIL_WIDE = 1.6;
    private static final double VEIL_HIGH_SHARE = 0.5;
    /** Once it is down, its veil is gone this many times faster than it settles. */
    private static final double VEIL_GOES = 3;
    /** The dust it kicks up, either side of its foot, in cells: how far out, how wide, how high. */
    private static final double DUST_OUT = 0.14;
    private static final double DUST_SPREAD = 0.16;
    private static final double DUST_WIDE = 0.06;
    /** Where round the foot the dust heaps lie, in radians, and how flat that ring lies on the ground. */
    private static final double[] DUST_BEARINGS = {0.25, 1.57, 2.9, 4.1, 5.3};
    private static final double DUST_FLAT = 0.45;
    private static final double DUST_STRENGTH = 0.8;
    /** Sinking, it widens and lowers by these shares; split, its halves lean apart this far, in radians, and slide. */
    private static final double SINK_WIDE = 0.2;
    private static final double SINK_LOW = 0.85;
    private static final double SPLIT_APART = 0.15;
    private static final double SPLIT_PACE = 1.25;
    private static final double SPLIT_LAG = 0.25;
    /**
     * Its chips: where up the crack each leaves (a share of it), how far across and how high it flies and where below
     * the foot it lands, in cells; how large they are, and over what share of the end they fly.
     */
    private static final double[][] CHIPS = {{0.7, 0.42, 0.22, 0.06}, {0.45, -0.38, 0.18, 0.1}, {0.85, 0.2, 0.28, 0.14},
            {0.3, -0.2, 0.12, 0.16}};
    private static final double CHIP_SIZE = 0.045;
    private static final double CHIPS_LAST = 0.6;

    private static final Being STONE = stone();
    private static final Map<TowerLook, List<Being>> FACES = faces();

    private MenhirArt() {
    }

    /** What the painter keeps of stones: their pictures, and the art of each being it has met, by identity. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Kept {

        private final BeingPictures pictures;
        private final Map<Being, Integer> arts = new IdentityHashMap<>();
        private int idsForgotten;

        Kept(KeptPictures in) {
            this.pictures = BeingPictures.keptIn(in, PIXEL_BUDGET, COAT_PIXEL_BUDGET);
        }

        int artOf(Being being) {
            if (this.idsForgotten != this.pictures.idsForgotten()) {
                this.idsForgotten = this.pictures.idsForgotten();
                this.arts.clear();
            }
            Integer known = this.arts.get(being);
            if (known != null) {
                return known;
            }
            int art = this.pictures.art(being, SEED);
            this.arts.put(being, art);
            return art;
        }

        void paint(Graphics2D g2, Being being, Placement at, SceneLight light, float alpha) {
            this.pictures.paint(g2, this.artOf(being), at, Skin.SOLID, light, alpha);
        }
    }

    static void paint(Graphics2D g2, MenhirDraw stone, SceneLight light) {
        float cell = stone.cell();
        int step = Math.min(WEAR_STEPS, (int) Math.floor(stone.worn() * (WEAR_STEPS + 1)));
        Being face = FACES.get(stone.look()).get(step);
        Kept kept = KeptPictures.current().part(KEPT);
        if (stone.gone() > 0f) {
            if (stone.broken()) {
                split(g2, kept, stone, face, step, light);
            } else {
                sink(g2, kept, stone, face, step, light);
            }
            return;
        }
        double fall = stone.fall();
        double lift = FALLS * cell * (1 - fall * fall);
        double settle = stone.settle();
        float alpha = (float) Math.clamp(fall / SEEN_FROM, 0, 1);
        if (settle < 1) {
            double near = VEIL_HIGH_SHARE + (1 - VEIL_HIGH_SHARE) * fall;
            LobShadow.paint(g2, stone.x(), stone.y(), CUT.wide() * STONE_SCALE * VEIL_WIDE * cell * near,
                    fall * Math.pow(1 - Math.min(1, settle * VEIL_GOES), 2));
        }
        double jolt = fall < 1 ? 0 : Math.pow(1 - settle, 2) * Math.cos(settle * Math.PI * 1.5);
        Placement at = Placement.at(stone.x(), (float) (stone.y() - lift), cell * STONE_SCALE, 0, 1)
                .squashed((float) (1 + LANDING_WIDE * jolt), (float) (1 - LANDING_LOW * jolt));
        boolean kicking = fall >= 1 && settle < 1;
        if (kicking) {
            dust(g2, stone.x(), stone.y(), cell, settle, 1, false);
        }
        placeStone(g2, kept, face, step, at, light, alpha);
        BeingPoint rune = CUT.rune();
        float size = cell * STONE_SCALE;
        Glows.paint(g2, stone.x() + rune.x() * size, stone.y() - lift + (rune.y() - TowerAnchors.LIFT * rune.z()) * size,
                GLOW_REACH * size, ObeliskWorks.GLOW, GLOW_STRENGTH * LIGHT_LEFT[step] * alpha);
        if (kicking) {
            dust(g2, stone.x(), stone.y(), cell, settle, 1, true);
        }
    }

    /** At its time it sinks into the ground, widening, and kicks dust up round its foot. */
    private static void sink(Graphics2D g2, Kept kept, MenhirDraw stone, Being face, int step, SceneLight light) {
        double gone = Easing.inOut(stone.gone());
        float alpha = (float) Math.clamp(2 * (1 - stone.gone()), 0, 1);
        Placement at = Placement.at(stone.x(), stone.y(), stone.cell() * STONE_SCALE, 0, 1)
                .squashed((float) (1 + SINK_WIDE * gone), (float) (1 - SINK_LOW * gone));
        dust(g2, stone.x(), stone.y(), stone.cell(), stone.gone(), 1.3, false);
        placeStone(g2, kept, face, step, at, light, alpha);
        dust(g2, stone.x(), stone.y(), stone.cell(), stone.gone(), 1.3, true);
    }

    /**
     * Worn through, it splits along its cracks: its halves part and sink, the right one first, chips fly off the crack,
     * and dust rises round its foot.
     */
    private static void split(Graphics2D g2, Kept kept, MenhirDraw stone, Being face, int step, SceneLight light) {
        float cell = stone.cell();
        double gone = stone.gone();
        double[] top = onScreen(SPLIT_TOP, stone.x(), stone.y(), cell);
        double[] foot = onScreen(SPLIT_FOOT, stone.x(), stone.y(), cell);
        dust(g2, stone.x(), stone.y(), cell, gone, 1.4, false);
        for (int side = -1; side <= 1; side += 2) {
            double sunk = Easing.inOut(Math.clamp(gone * SPLIT_PACE - (side < 0 ? SPLIT_LAG : 0), 0, 1));
            float alpha = (float) Math.clamp(2.5 * (1 - sunk), 0, 1);
            Shape clip = g2.getClip();
            g2.clip(half(top, foot, side, cell));
            Placement at = Placement.at(stone.x(), stone.y(), cell * STONE_SCALE, 0, 1)
                    .squashed((float) (1 + SINK_WIDE * sunk), (float) (1 - SINK_LOW * sunk))
                    .slid((float) (side * SPLIT_APART * cell * Easing.out(Math.min(1, gone * 3))), 0f);
            placeStone(g2, kept, face, step, at, light, alpha);
            g2.setClip(clip);
        }
        chips(g2, top, foot, cell, gone);
        dust(g2, stone.x(), stone.y(), cell, gone, 1.4, true);
    }

    /** The stone and its broad face at {@code step} of wear, placed {@code at}, without the chips that step has lost. */
    private static void placeStone(Graphics2D g2, Kept kept, Being face, int step, Placement at, SceneLight light,
                                   float alpha) {
        Shape clip = g2.getClip();
        if (CHIPS_LOST[step] > 0) {
            AffineTransform placed = AffineTransform.getTranslateInstance(at.x() + at.slideX(), at.y() + at.slideY());
            placed.scale(at.scale() * at.scaleX(), at.scale() * at.scaleY());
            g2.clip(placed.createTransformedShape(UNCHIPPED[step]));
        }
        kept.paint(g2, STONE, at, light, alpha);
        kept.paint(g2, face, at, light, alpha);
        g2.setClip(clip);
    }

    /** Chips of stone thrown off the crack as it opens, falling to the ground either side of the foot. */
    private static void chips(Graphics2D g2, double[] top, double[] foot, float cell, double gone) {
        double age = gone / CHIPS_LAST;
        if (age >= 1) {
            return;
        }
        for (int i = 0; i < CHIPS.length; i++) {
            double[] chip = CHIPS[i];
            double from = chip[0];
            double x = foot[0] + (top[0] - foot[0]) * from + chip[1] * cell * Easing.out(age);
            double groundY = foot[1] + chip[3] * cell;
            double startY = foot[1] + (top[1] - foot[1]) * from;
            double y = startY + (groundY - startY) * age * age - chip[2] * cell * 4 * age * (1 - age);
            double r = CHIP_SIZE * cell * (1 - 0.4 * age);
            double turn = chip[1] * 6 * age;
            Shape shard = chip(r, turn, i);
            BlastPen.round(g2, x, y, 1, pen -> pen.fill(shard, MenhirCut.STONE, Math.min(1, 3 * (1 - age))));
        }
    }

    /** One chip: a small flat shard, turned as it flies. */
    private static Shape chip(double r, double turn, int kind) {
        Path2D.Double shard = new Path2D.Double();
        for (int c = 0; c < 4; c++) {
            double a = turn + c * Math.PI / 2 + (kind + c) % 3 * 0.35;
            double out = r * (c % 2 == 0 ? 1 : 0.55);
            if (c == 0) {
                shard.moveTo(Math.cos(a) * out, Math.sin(a) * out);
            } else {
                shard.lineTo(Math.cos(a) * out, Math.sin(a) * out);
            }
        }
        shard.closePath();
        return shard;
    }

    /** The side {@code side} (-1 left, 1 right) of the line from {@code top} to {@code foot}, reaching well past the stone. */
    private static Shape half(double[] top, double[] foot, int side, float cell) {
        double dx = top[0] - foot[0];
        double dy = top[1] - foot[1];
        double length = Math.hypot(dx, dy);
        double ux = dx / length;
        double uy = dy / length;
        double far = 3 * cell;
        double outX = -uy * side * far;
        double outY = ux * side * far;
        if (outX * side < 0) {
            outX = -outX;
            outY = -outY;
        }
        Path2D.Double half = new Path2D.Double();
        half.moveTo(foot[0] - ux * far, foot[1] - uy * far);
        half.lineTo(top[0] + ux * far, top[1] + uy * far);
        half.lineTo(top[0] + ux * far + outX, top[1] + uy * far + outY);
        half.lineTo(foot[0] - ux * far + outX, foot[1] - uy * far + outY);
        half.closePath();
        return half;
    }

    /**
     * Dust kicked up round the foot at {@code x, y}, {@code age} 0..1 of the way through, {@code much} as much: small low
     * heaps that spread out along the ground and settle; those {@code front} of it, or those behind.
     */
    private static void dust(Graphics2D g2, float x, float y, float cell, double age, double much, boolean front) {
        if (age >= 1) {
            return;
        }
        double out = (DUST_OUT + DUST_SPREAD * Easing.out(age)) * much;
        double wide = DUST_WIDE * much * (0.6 + 0.4 * Easing.out(age * 2));
        double shown = Math.min(1, 2.5 * (1 - age)) * DUST_STRENGTH;
        for (int i = 0; i < DUST_BEARINGS.length; i++) {
            double a = DUST_BEARINGS[i];
            if (Math.sin(a) >= 0 != front) {
                continue;
            }
            int kind = i;
            double size = wide * (i == 1 ? 1.25 : 1);
            BlastPen.round(g2, x + Math.cos(a) * out * cell, y + Math.sin(a) * out * DUST_FLAT * cell, cell, pen ->
                    pen.fill(BlastShapes.heap(size, size * 0.3, 0.55, 4, age * 2, kind), EffectLook.TOWER_DUST, shown));
        }
    }

    /** A point of the broad face, {@code uv} across and up, on the board in pixels for a stone whose foot is at {@code x, y}. */
    private static double[] onScreen(double[] uv, float x, float y, float cell) {
        double[] p = facePoint(uv[0], uv[1]);
        float size = cell * STONE_SCALE;
        return new double[] {x + p[0] * size, y + (p[1] - TowerAnchors.LIFT * p[2]) * size};
    }

    /** A point of the broad face {@code u} across (-1..1) and {@code h} up (0..1), in cells round the stone's foot. */
    private static double[] facePoint(double u, double h) {
        double z = CUT.z() + CUT.height() * h;
        double forward = CUT.faceY(z);
        double spread = forward / CUT.faceY(CUT.z());
        double across = CUT.wide() * Math.cos(Math.toRadians(MenhirCut.FACE_FROM)) * spread;
        return new double[] {across * u - CUT.lean(z), forward + 0.004, z};
    }

    private static Shape[] unchipped() {
        Shape[] shapes = new Shape[CHIPS_LOST.length];
        for (int step = 0; step < shapes.length; step++) {
            Path2D.Double shape = new Path2D.Double(Path2D.WIND_EVEN_ODD);
            shape.append(new Rectangle2D.Double(-2, -3, 4, 4), false);
            for (int i = 0; i < CHIPS_LOST[step]; i++) {
                double[][] chip = CHIPPED[i];
                double[] at = facePoint(CHIP_AT[i][0], CHIP_AT[i][1]);
                for (int c = 0; c < chip.length; c++) {
                    double x = at[0] + chip[c][0];
                    double y = at[1] - TowerAnchors.LIFT * at[2] + chip[c][1];
                    if (c == 0) {
                        shape.moveTo(x, y);
                    } else {
                        shape.lineTo(x, y);
                    }
                }
                shape.closePath();
            }
            shapes[step] = shape;
        }
        return shapes;
    }

    private static MenhirCut grounded(MenhirCut cut) {
        return new MenhirCut(cut.tier(), 0, cut.k(), cut.height(), cut.wide(), cut.deep());
    }

    private static Being stone() {
        BeingSketch b = new BeingSketch();
        CUT.body(b);
        CUT.stone(b);
        return WorkFooting.finished(b);
    }

    /** Each look's broad face at each step of wear: its rune lit, as much as is left, and the cracks cut so far. */
    private static Map<TowerLook, List<Being>> faces() {
        Map<TowerLook, List<Being>> faces = new EnumMap<>(TowerLook.class);
        for (TowerLook look : List.of(TowerLook.OBELISK, TowerLook.RUNE_OF_STILLNESS, TowerLook.RUNE_OF_AGES,
                TowerLook.RUNE_OF_SHADOW)) {
            List<Being> steps = new ArrayList<>(WEAR_STEPS + 1);
            for (int step = 0; step <= WEAR_STEPS; step++) {
                BeingSketch m = new BeingSketch();
                CUT.litRune(m, look, BeingPainter.mix(MenhirCut.GROOVE, ObeliskWorks.RUNE_LIT, LIGHT_LEFT[step]));
                for (int i = 0; i < CRACKS_SHOWN[step]; i++) {
                    crack(m, CRACKS[i]);
                }
                steps.add(WorkFooting.finished(m));
            }
            faces.put(look, List.copyOf(steps));
        }
        return faces;
    }

    /** One crack cut into the broad face: a dark groove over its lit lip, as the rune is cut. */
    private static void crack(BeingSketch m, double[][] points) {
        double stroke = MenhirCut.STROKE * CUT.k();
        m.mark(MenhirCut.LIP, stroke * CRACK_LIP, new double[] {0, 1, 0.25}, path(points, -stroke * 0.5));
        m.mark(MenhirCut.GROOVE, stroke * CRACK, new double[] {0, 1, 0.25}, path(points, 0));
    }

    private static double[] path(double[][] points, double drop) {
        double[] path = new double[points.length * 3];
        for (int i = 0; i < points.length; i++) {
            double[] p = facePoint(points[i][0], points[i][1]);
            path[3 * i] = p[0];
            path[3 * i + 1] = p[1] + 0.001;
            path[3 * i + 2] = p[2] + drop;
        }
        return path;
    }
}
