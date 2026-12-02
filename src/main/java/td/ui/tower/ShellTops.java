package td.ui.tower;

import td.ui.paint.Tones;
import td.ui.render.LoadedShell;
import td.ui.tower.TowerFoundations.Build;
import td.ui.tower.TowerFoundations.Part;

import java.awt.Color;
import java.util.List;

import static td.ui.tower.TowerFoundations.alpha;
import static td.ui.tower.TowerFoundations.box;
import static td.ui.tower.TowerFoundations.circ;
import static td.ui.tower.TowerFoundations.ngon;
import static td.ui.tower.TowerFoundations.star;
import static td.ui.tower.TowerFoundations.tones;

/**
 * A shell seen from above, the drawing the magazine's pane and a shell carried into a Mortar's bore share: each kind its
 * own top, and a Normal's band in the payload it carries.
 */
final class ShellTops {

    /** How far round, in cells, the drawing's shell is: the size every placed shell scales from. */
    static final double BORE_SHELL = 0.034;

    private ShellTops() {
    }

    /** A shell of {@code kind} on its own, {@code r} across, lying at the origin. */
    static List<Part> shell(LoadedShell kind, double r) {
        Build b = new Build();
        shell(b, kind, 0, 0, r, 0);
        return b.parts();
    }

    /** A band in {@code payload}'s colour round a standard shell {@code r} round, marking the share of it it carries. */
    static List<Part> carriedBand(LoadedShell payload, double r) {
        Color fill = switch (payload) {
            case NORMAL -> new Color(0xc4cad6);
            case HEAVY -> new Color(0xf2d28a);
            case NUKE -> new Color(0xc8f04a);
            case NAPALM -> new Color(0xff7a2a);
            case TAR -> new Color(0x8a76aa);
            case CRYO -> new Color(0xaae6ff);
            case FLARE -> new Color(0xfff2a8);
        };
        Build b = new Build();
        b.flat(box(0, r * 0.15, r * 1.8, r * 0.6), 0.03, fill);
        return b.parts();
    }

    /** One shell kind: the same drawing in the barrel, on the tray and on its own. */
    private static void shell(Build b, LoadedShell kind, double x, double y, double r, double z) {
        switch (kind) {
            case NORMAL -> {
                b.solid(circ(x, y, r), z, 0.02, tones(0x7b8496));
                b.flat(circ(x - r * 0.3, y - r * 0.3, r * 0.3), z + 0.02, new Color(0xc4cad6));
            }
            case HEAVY -> {
                b.solid(circ(x, y, r * 1.25), z, 0.02, tones(0x7b8496));
                b.flat(box(x, y, r * 2.3, r * 0.5), z + 0.02, new Color(0xf2d28a));
            }
            case NUKE -> {
                b.glow(x, y, r * 3.2, z, alpha(new Color(0xc8f04a), 0.7));
                b.solid(circ(x, y, r * 1.5), z, 0.02, tones(0xe8e8dc));
                b.flat(ngon(x, y, 3, r * 0.9, -90), z + 0.02, new Color(0x2a2a20));
            }
            case NAPALM -> {
                b.solid(circ(x, y, r), z, 0.02, tones(0xff7a2a));
                b.flat(circ(x - r * 0.2, y - r * 0.2, r * 0.4), z + 0.02, new Color(0xffd34d));
            }
            case TAR -> {
                b.solid(circ(x, y, r), z, 0.02, new Tones(new Color(0x4b3c5a), new Color(0x241d2a), new Color(0x6a5a80)));
                b.flat(circ(x - r * 0.3, y - r * 0.35, r * 0.28), z + 0.02, new Color(0xf0eaff));
            }
            case CRYO -> {
                b.solid(circ(x, y, r), z, 0.02, tones(0xaae6ff));
                b.flat(star(x, y, 4, r * 0.7, r * 0.2, 0), z + 0.02, Color.WHITE);
            }
            case FLARE -> {
                b.glow(x, y, r * 2.4, z, alpha(new Color(0xfff2a8), 0.8));
                b.flat(star(x, y, 4, r * 1.2, r * 0.32, 45), z + 0.02, new Color(0xfffbe0));
            }
        }
    }
}
