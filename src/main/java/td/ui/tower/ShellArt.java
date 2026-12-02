package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.LoadedShell;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.EnumMap;
import java.util.Map;

/**
 * A Mortar's shell in flight: fins at its tail, an iron body, a nose, and its kind's colour band round the body, a
 * Nuke's and a Flare's in their own glow, pointing the way it flies. Kept as a stamp per kind, size, heading step and
 * light, and placed whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ShellArt {

    /** A shell points in this many steps round. */
    private static final int HEADINGS = 16;
    /** Kept sizes come in steps of a quarter pixel. */
    private static final float SIZE_STEPS = 4f;
    /** The drawing's shell is this round and half this long, in cells. */
    private static final double ROUND = 0.06;
    private static final double LENGTH = 0.16;
    /** A shell's radius as a share of the cell it is drawn on: the size its drawing was made at. */
    private static final double SHARE_OF_CELL = 0.16;
    /** How high it is drawn over its own middle, in cells: its picture is turned round that middle. */
    private static final double HIGH = 0.1;
    /** How far its picture reaches from its middle, in its radii: its fins, its nose and a glow. */
    private static final double REACH = 1.8;
    private static final long SEED = 23;
    /** A Tar shell's band is paler than its rack's colour, so it reads on its near-black body. */
    private static final Color TAR_BAND = new Color(0xc4b4dc);
    private static final Map<LoadedShell, Being> SHELLS = shells();

    private ShellArt() {
    }

    /** One kept shell: its kind, its radius in quarter pixels, the step it points in, and the light it is seen in. */
    private record Look(LoadedShell kind, int quarters, int heading, SceneLight light) {
    }

    /**
     * A shell of {@code kind} {@code radius} pixels round, its middle at {@code x, y} in board pixels, pointing along
     * {@code headingRadians} on screen (0 east, down the screen positive).
     */
    static void paint(Graphics2D g2, LoadedShell kind, float x, float y, float radius, double headingRadians,
                      SceneLight light) {
        int quarters = Math.max(1, Math.round(radius * SIZE_STEPS));
        int heading = Math.floorMod((int) Math.round(headingRadians / (2 * Math.PI) * HEADINGS), HEADINGS);
        double pixels = quarters / SIZE_STEPS / SHARE_OF_CELL;
        Stamps.paint(g2, new Look(kind, quarters, heading, light), x, y, quarters / SIZE_STEPS * REACH, g -> {
            g.rotate(heading * 2 * Math.PI / HEADINGS);
            g.translate(0, BeingPainter.LIFT * HIGH * pixels);
            BeingPainter.paint(g, SHELLS.get(kind), 0, pixels, light, SEED);
        });
    }

    private static Map<LoadedShell, Being> shells() {
        Map<LoadedShell, Being> shells = new EnumMap<>(LoadedShell.class);
        for (LoadedShell kind : LoadedShell.values()) {
            shells.put(kind, shell(kind));
        }
        return shells;
    }

    /** A shell lying along {@code +x}, its middle {@link #HIGH} up: fins, body, nose, and its band facing the eye. */
    private static Being shell(LoadedShell kind) {
        Color body = bodyOf(kind);
        Color band = kind == LoadedShell.TAR ? TAR_BAND : MortarWorks.shellColour(kind);
        double r = ROUND;
        double len = LENGTH;
        double z = HIGH;
        BeingSketch s = new BeingSketch();
        s.plate(-len * 1.05, 0, z, new double[] {r * 0.9, 0, 0}, new double[] {0, 0, r * 1.25}, 1.6,
                BeingPainter.mix(body, Color.BLACK, 0.2), BeingPainter.mix(body, Color.BLACK, 0.35));
        s.limb(-len, 0, z, r * 0.78, len * 0.25, 0, z, r, body);
        s.limb(len * 0.25, 0, z, r, len * 1.05, 0, z, r * 0.18, BeingPainter.mix(body, Color.WHITE, 0.15));
        s.mark(band, r * 0.55, new double[] {0, 1, 0.42}, -len * 0.1, -r * 0.5, z + r * 0.85, -len * 0.1, r * 0.5,
                z - r * 0.85);
        if (kind == LoadedShell.NUKE || kind == LoadedShell.FLARE) {
            s.halo(0, 0, z, 0.24, band, kind == LoadedShell.NUKE ? 0.45 : 0.7);
        }
        return s.shadow(WorkFooting.UNSHADOWED).done();
    }

    /** The iron a shell of {@code kind} is cast in, tinted toward what it carries. */
    private static Color bodyOf(LoadedShell kind) {
        return switch (kind) {
            case NORMAL -> new Color(0x4a4e58);
            case HEAVY -> new Color(0x3e4048);
            case NUKE -> new Color(0x3a4030);
            case NAPALM -> new Color(0x5a3a2a);
            case TAR -> new Color(0x2a2230);
            case CRYO -> new Color(0x4a6070);
            case FLARE -> new Color(0x6a6050);
        };
    }
}
