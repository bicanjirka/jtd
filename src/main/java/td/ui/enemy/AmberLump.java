package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.ColorAlpha;
import td.ui.paint.QueenAmber;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * The lump of amber the Warden is held in, sealed or for good, in body radii round the middle of its foot. Her being is seen
 * through it, and it closes over her as she is killed.
 */
final class AmberLump {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.WARDEN);
    /** Its three tones, and the dark its outline and its cracks are in. */
    static final Color LIGHT = BeingPainter.mix(LOOK.material().lit(), LOOK.lastLight(), 0.85);
    static final Color BODY = BeingPainter.mix(LOOK.material().lit(), LOOK.material().dark(), 0.12);
    static final Color SHADE = BeingPainter.mix(LOOK.material().lit(), LOOK.material().dark(), 0.8);
    static final Color DARK = BeingPainter.mix(LOOK.material().dark(), LOOK.dark(), 0.55);
    static final int SIDES = QueenAmber.SIDES;
    static final int BANDS = QueenAmber.BANDS;
    /** How much lower a larger one stands, which keeps all of its far side behind the smaller one's. */
    private static final double LOWER = 1.4;
    private static final double LAP = 0.22;
    /** How much of what lies in it its near side hides, and how far that side's tones stand apart so its planes show all the same. */
    private static final double SEEN_THROUGH = 0.22;
    private static final double APART = 1.45;

    private AmberLump() {
    }

    /** The {@code side}th corner round it at {@code level}, 0 its foot, {@link #BANDS} its top, {@code grown} times as far out and as much lower. */
    static double[] corner(int level, int side, double grown) {
        double[] corner = QueenAmber.corner(level, side);
        return new double[] {corner[0] * grown, corner[1] * grown, corner[2] - LOWER * (grown - 1)};
    }

    /** The plane on {@code side} between {@code band}'s level and the next. */
    static List<double[]> plane(int band, int side, double grown) {
        return List.of(corner(band, side, grown), corner(band, side + 1, grown), corner(band + 1, side + 1, grown), corner(band + 1, side, grown));
    }

    /** That plane reaching down over the one below it, so that nothing behind the two shows where they meet. */
    static List<double[]> lapping(int band, int side) {
        List<double[]> plane = plane(band, side, 1);
        double down = band == 0 ? 0 : LAP;
        return List.of(lower(plane.get(0), down), lower(plane.get(1), down), plane.get(2), plane.get(3));
    }

    private static double[] lower(double[] corner, double down) {
        return new double[] {corner[0], corner[1], corner[2] - down};
    }

    /** Its flat top. */
    static List<double[]> top() {
        return ring(BANDS);
    }

    static List<double[]> foot() {
        return ring(0);
    }

    /** What the foot of a lump {@code grown} times as large covers past this one's, on {@code side}. */
    static List<double[]> skirt(int side, double grown) {
        return List.of(corner(0, side, 1), corner(0, side + 1, 1), corner(0, side + 1, grown), corner(0, side, grown));
    }

    private static List<double[]> ring(int level) {
        List<double[]> corners = new ArrayList<>(SIDES);
        for (int i = 0; i < SIDES; i++) {
            corners.add(corner(level, i, 1));
        }
        return corners;
    }

    /** The tone of the plane on {@code side} of {@code band}: darker toward the foot, and no two beside each other alike. */
    static Color tone(int band, int side) {
        boolean lit = Math.floorMod(side, 2) == 0;
        return switch (band) {
            case 0 -> SHADE;
            case 1 -> lit ? BODY : SHADE;
            default -> lit ? LIGHT : BODY;
        };
    }

    /** {@code tone} as a plane before what is held in it: thin, and further from the lump's own than it comes out over it. */
    static Color sheer(Color tone) {
        return ColorAlpha.faded(new Color(apart(tone.getRed(), BODY.getRed()), apart(tone.getGreen(), BODY.getGreen()),
                apart(tone.getBlue(), BODY.getBlue())), SEEN_THROUGH);
    }

    private static int apart(int tone, int body) {
        return (int) Math.clamp(body + APART * (tone - body), 0, 255);
    }
}
