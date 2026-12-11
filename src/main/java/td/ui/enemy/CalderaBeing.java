package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Bone;
import td.ui.enemy.CalderaPoses.Crust;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A volcano on four legs, plates of black rock over a molten core that shows in the seams
 * between them and in the crater. Chill dulls the seams and greys the rock; a freeze parts the plates over a core that
 * blazes. Once it has erupted half the plates are gone.
 */
final class CalderaBeing {

    private static final int SIDES = 7;
    /** The corners of its plates are cut unevenly: how far each is turned, as a share of a side. */
    private static final double[] UNEVEN = {0, 0.14, -0.1, 0.06, -0.16, 0.12, -0.05};
    /** A level of the mound: how high it is, and how wide. */
    private record Ring(double high, double wide) {
    }

    /** The mound's foot, waist and lip. */
    private static final Ring[] MOUND = {new Ring(0.22, 1.08), new Ring(0.95, 0.9), new Ring(1.5, 0.5)};
    /** How wide its core is beside the mound. */
    private static final double CORE = 0.9;
    private static final double BACK = -0.12;
    private static final Color ASH = new Color(58, 46, 46);

    /** The plates the eruption leaves it, in the lower ring and in the upper. */
    private static final Set<Integer> LEFT_LOW = Set.of(0, 1, 3, 4, 6);
    private static final Set<Integer> LEFT_HIGH = Set.of(0, 4);

    /** Its core as a state of the crust shows it: in the seams, in the crater, and how far it lights the air. */
    private record Molten(Color seam, Color crater, double halo) {
    }

    /** How a state of the crust looks: its rock, its core, and how far apart its plates are. */
    private record Shell(Color rock, Color lit, Molten molten, double gap) {
    }

    private static final Map<Crust, Shell> SHELLS = Map.of(
            Crust.WARM, new Shell(new Color(52, 42, 46), new Color(40, 32, 36),
                    new Molten(new Color(255, 118, 34), new Color(255, 190, 84), 0.4), 0.07),
            Crust.CHILLED, new Shell(new Color(104, 124, 146), new Color(84, 102, 126),
                    new Molten(new Color(150, 48, 38), new Color(196, 82, 52), 0.12), 0.045),
            Crust.FROZEN, new Shell(new Color(150, 184, 214), new Color(120, 154, 190),
                    new Molten(new Color(255, 140, 20), new Color(255, 214, 120), 0.7), 0.2));

    private CalderaBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.CALDERA, CalderaBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        CalderaPoses worn = CalderaPoses.numbered(pose.body());
        Shell shell = SHELLS.get(worn.crust());
        double step = pose.step();
        double gone = pose.death();
        BeingSketch b = new BeingSketch();
        for (int side = -1; side <= 1; side += 2) {
            b.crag(0.62 + 0.16 * step * side, side * 0.78, 0, 0.3, 0.56, 0.2, 5, shell.lit())
                    .crag(-0.8 - 0.16 * step * side, side * 0.72, 0, 0.3, 0.56, 0.2, 5, shell.lit());
        }
        b.crag(1.02, 0, 0.26, 0.4, 0.86, 0.26, 5, shell.rock());
        Color eye = BeingPainter.mix(shell.molten().crater(), ASH, gone);
        for (int side = -1; side <= 1; side += 2) {
            b.lamp(1.28, side * 0.17, 0.72, 0.09, eye);
        }
        core(b, shell, worn.erupted(), gone);
        for (int i = 0; i < SIDES; i++) {
            if (!worn.erupted() || LEFT_LOW.contains(i)) {
                plate(b, shell, i, 0, shell.rock());
            }
            if (!worn.erupted() || LEFT_HIGH.contains(i)) {
                plate(b, shell, i, 1, i % 2 == 0 ? shell.lit() : shell.rock());
            }
        }
        if (gone == 0) {
            double blaze = shell.molten().halo() + (worn.erupted() ? 0.3 : 0);
            b.halo(BACK, 0, 1.3, worn.erupted() ? 1.5 : 1.1, shell.molten().seam(), Math.min(0.8, blaze));
        }
        return b.bones(tortoise(step)).shadow(1.15).sinking(gone);
    }

    /** The great tortoise whose shell the mountain is: ribs down from the ring of its crater. */
    private static List<Bone> tortoise(double step) {
        BoneSketch bones = new BoneSketch().ring(BACK, 0, MOUND[2].high(), 0.36, 0.12);
        for (int i = 0; i < SIDES + 1; i++) {
            double angle = 2 * Math.PI * (i + 0.5) / (SIDES + 1);
            double x = Math.cos(angle);
            double y = Math.sin(angle);
            bones.shaft(0.12, 0.07, BACK + x * 0.36, y * 0.36, MOUND[2].high(), BACK + x * 0.74, y * 0.74, 1.05, BACK + x * 0.92, y * 0.92, 0.45);
        }
        bones.bone(0.13, BACK + 0.36, 0, MOUND[2].high(), 0.72, 0, 1).skull(1.08, 0, 0.76, 0.32)
                .shaft(0.12, 0.05, BACK - 0.5, 0, 1.2, BACK - 1.05, 0, 0.3);
        for (int side = -1; side <= 1; side += 2) {
            double ahead = 0.62 + 0.16 * step * side;
            bones.bone(0.13, 0.4, side * 0.5, 0.8, ahead, side * 0.84, 0.15).hand(ahead, side * 0.84, 0.15, 0.22, side * 0.4)
                    .bone(0.13, -0.55, side * 0.5, 0.8, -0.8 - 0.16 * step * side, side * 0.78, 0.15);
        }
        return bones.done();
    }

    /** The molten core under the plates: what shows of it between them is the seams. */
    private static void core(BeingSketch b, Shell shell, boolean bare, double gone) {
        Color seam = BeingPainter.mix(shell.molten().seam(), ASH, gone);
        Color crater = BeingPainter.mix(shell.molten().crater(), ASH, gone);
        double[][] lip = new double[SIDES][];
        for (int i = 0; i < SIDES; i++) {
            lip[i] = corner(i, MOUND[2], CORE, 0);
            for (int level = 0; level < 2; level++) {
                Color tone = bare && level == 1 ? BeingPainter.mix(seam, crater, i % 2 == 0 ? 0.35 : 0.6) : seam;
                b.facet(tone, true, BACK, 0, MOUND[0].high(), List.of(corner(i, MOUND[level], CORE, 0),
                        corner(i + 1, MOUND[level], CORE, 0), corner(i + 1, MOUND[level + 1], CORE, 0),
                        corner(i, MOUND[level + 1], CORE, 0)));
            }
        }
        b.facet(crater, true, BACK, 0, 0, List.of(lip));
    }

    /** The plate on side {@code i} of the mound, the lower ring of them ({@code level} 0) or the upper. */
    private static void plate(BeingSketch b, Shell shell, int i, int level, Color rock) {
        double out = 1 + shell.gap() / 2;
        double gap = shell.gap();
        Ring low = between(MOUND[level], MOUND[level + 1], level == 0 ? 0 : gap * 0.6);
        Ring high = between(MOUND[level], MOUND[level + 1], level == 0 ? 1 - gap * 0.6 : 1);
        b.facet(rock, false, BACK, 0, MOUND[0].high(), List.of(corner(i, low, out, gap), corner(i + 1, low, out, -gap),
                corner(i + 1, high, out, -gap), corner(i, high, out, gap)));
    }

    private static Ring between(Ring low, Ring high, double share) {
        return new Ring(low.high() + (high.high() - low.high()) * share, low.wide() + (high.wide() - low.wide()) * share);
    }

    /** The {@code i}th corner of {@code ring}, grown {@code by}, set in by {@code gap} sides. */
    private static double[] corner(int i, Ring ring, double by, double gap) {
        double angle = 2 * Math.PI * (i + UNEVEN[i % SIDES] + gap) / SIDES;
        double r = ring.wide() * by;
        return new double[] {BACK + r * Math.cos(angle), r * Math.sin(angle), ring.high() * by};
    }
}
