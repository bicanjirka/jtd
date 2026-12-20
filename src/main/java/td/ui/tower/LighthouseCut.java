package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.paint.MarkerLooks;
import td.ui.paint.TowerLooks;
import td.ui.render.LanternPane;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;

import java.awt.Color;
import java.util.List;

/**
 * A Beacon's lighthouse cut in flat faces, and the measures it is built on, in cells: how high its footing stands, how
 * thick Tier IV makes its masses, where its gallery stands, how wide and tall its lantern room is and where its roof
 * ends. A tapering stone tower with a red band carries a dark iron gallery and a lantern room of the tower's own warm
 * light under a brass roof. Each tier changes one part: a ring of panes in the gallery's floor, shutters round its rim, a
 * bell hung from it, a bigger lantern room.
 */
record LighthouseCut(int tier, double z, double k, double gallery, double room, double glassTop, double roofTop) {

    static final Color IRON = MortarWorks.GUN;
    private static final Color BEACON = TowerLooks.color(TowerLook.BEACON);
    private static final Color STONE = BeingPainter.mix(new Color(0xeee6d4), BEACON, 0.18);
    private static final Color RED = new Color(0xb4483c);
    private static final Color ROOF = new Color(0xa8443a);
    /** The lantern's glass: lit in the tower's own warm light, dull asleep, white in Daylight, dark behind Glare's slits. */
    private static final Color LIT = BeingPainter.mix(BEACON, new Color(0xffd060), 0.35);
    private static final Color UNLIT = BeingPainter.mix(BEACON, Color.BLACK, 0.55);
    private static final Color DAY = new Color(0xf4f8ff);
    private static final Color HELD = BeingPainter.mix(BEACON, Color.BLACK, 0.6);
    private static final Color HELD_DAY = BeingPainter.mix(new Color(0xf4f8ff), Color.BLACK, 0.3);
    private static final Color SHADED = new Color(0x3c3a40);
    private static final Color SLIT = new Color(0xfffbe8);
    private static final Color SLIT_ASLEEP = BeingPainter.mix(SLIT, Color.BLACK, 0.45);
    private static final Color CLEAR = BeingPainter.mix(new Color(0xf2f6ff), TowerLooks.color(TowerLook.AERIE), 0.55);
    private static final Color EMPTY_PANE = BeingPainter.mix(IRON, Color.WHITE, 0.22);
    private static final Color SHUTTER = STONE;
    private static final Color BELL = WorkFooting.BRASS;
    private static final Color BELL_MOUTH = new Color(0x2a2420);

    private static final int PANES_TIER = 1;
    private static final int SHUTTERS_TIER = 2;
    private static final int BELL_TIER = 3;
    /** The gallery's floor holds this many panes, the first toward the viewer, then out to each side in turn. */
    private static final int[] PANE_ORDER = {2, 1, 3, 0, 4, 5, 7, 6};
    private static final int SIDES = WorkCut.GREAT_SIDES;
    /** Glare's slits run round the glass from these shares of the way up it, each this share of it high. */
    private static final double[] SLITS = {0.28, 0.6};
    private static final double SLIT_HIGH = 0.12;

    /** The tower's foot and top, and its band, as shares of the way up to the gallery. */
    private static final double FOOT = 0.15;
    private static final double TOP = 0.098;
    private static final double BAND_FROM = 0.42;
    private static final double BAND_TO = 0.62;
    /** Its call stands this high over the footing. */
    private static final double DOOR = 0.08;
    /** The corbel that carries the gallery, from this far under it. */
    private static final double CORBEL = 0.07;
    private static final double DECK = 0.03;
    private static final double GALLERY = 0.165;
    /** From the tier that lays panes in it, the gallery is wider, so that they show round the lantern room. */
    private static final double PANED_GALLERY = 0.19;
    /** Steady Light's shutters stand on a wider gallery, clear of the panes inside them. */
    private static final double SHUTTERED_GALLERY = 0.22;
    private static final double PANES_OUT = 0.175;
    /** The lantern room stands on a low iron wall. */
    private static final double SILL = 0.025;
    private static final double SHUTTER_HIGH = 0.08;
    private static final double EAVE = 1.14;
    /** The roof is a low dome: it breaks this share of the way up, narrowed to this share of the room, and ends this wide. */
    private static final double DOME_SHOULDER = 0.55;
    private static final double DOME_TOP = 0.78;
    private static final double DOME_CROWN = 0.3;
    private static final double GREAT_ROOM = 1.3;

    static LighthouseCut of(int tier) {
        int tall = Math.min(tier, WorkPose.TIERS - 2);
        double z = WorkFooting.top(tier);
        double k = WorkFooting.thick(tier);
        double gallery = z + 0.5 + 0.09 * tall;
        double great = tier == WorkPose.TIERS - 1 ? GREAT_ROOM : 1;
        double room = 0.098 * k * great;
        double glassTop = gallery + DECK + SILL + 0.24 * great;
        return new LighthouseCut(tier, z, k, gallery, room, glassTop, glassTop + 0.045 * k * great);
    }

    /** Where the lantern's light burns. */
    double lantern() {
        return (glassFoot() + this.glassTop) / 2;
    }

    /** How far out the gallery's rim is. */
    double rim() {
        return (this.tier >= SHUTTERS_TIER ? SHUTTERED_GALLERY : this.tier >= PANES_TIER ? PANED_GALLERY : GALLERY) * this.k;
    }

    /** The lighthouse on its footing, laid from the ground up. */
    void cut(BeingSketch b, WorkPose pose) {
        double k = this.k;
        double up = this.gallery - this.z;
        double band0 = this.z + up * BAND_FROM;
        double band1 = this.z + up * BAND_TO;
        double corbel = this.gallery - CORBEL;
        WorkCut.post(b, 0, 0, this.z, wall(this.z), band0, wall(band0), SIDES, STONE);
        WorkCut.post(b, 0, 0, band0, wall(band0), band1, wall(band1), SIDES, RED);
        WorkCut.post(b, 0, 0, band1, wall(band1), corbel, wall(corbel), SIDES, STONE);
        WorkCut.post(b, 0, 0, corbel, wall(corbel), this.gallery, GALLERY * k * 0.9, SIDES, STONE);
        double deck = this.gallery + DECK;
        WorkCut.post(b, 0, 0, this.gallery, rim(), deck, rim(), SIDES, IRON);
        if (this.tier >= PANES_TIER) {
            panes(b, pose.panes(), deck);
        }
        if (this.tier >= SHUTTERS_TIER) {
            shutters(b, deck);
        }
        double sill = deck + SILL;
        WorkCut.post(b, 0, 0, deck, this.room, sill, this.room, SIDES, IRON);
        glass(b, pose, sill);
        if (this.tier >= BELL_TIER) {
            bell(b, deck, BeaconWorks.swingOf(pose.step()));
        }
        boolean prism = pose.has(TowerCue.PRISM);
        double shoulder = this.glassTop + (this.roofTop - this.glassTop) * DOME_SHOULDER;
        Color roof = prism ? CLEAR : ROOF;
        WorkCut.post(b, 0, 0, this.glassTop, this.room * EAVE, shoulder, this.room * DOME_TOP, SIDES, roof);
        WorkCut.post(b, 0, 0, shoulder, this.room * DOME_TOP, this.roofTop, this.room * DOME_CROWN, SIDES, roof);
        WorkCut.post(b, 0, 0, this.roofTop - 0.005, 0.012 * k, this.roofTop + 0.02, 0.012 * k, WorkCut.SMALL_SIDES, IRON);
        WorkCut.post(b, 0, 0, this.roofTop + 0.02, 0.026 * k, this.roofTop + 0.05, 0.022 * k, SIDES, IRON);
    }

    /** Whether a Spotlight pick holds the lantern's light to one side, which leaves the rest of its glass dim. */
    static boolean spotlit(WorkPose pose) {
        return pose.has(TowerCue.SEARCHLIGHT) || pose.has(TowerCue.LAST_LIGHT) || pose.has(TowerCue.RINGLEADER);
    }

    /** Where it calls for a tier that waits: low on the stone, on the side toward the viewer. */
    BeingPoint call() {
        double z = this.z + DOOR;
        return new BeingPoint(0, wall(z), z);
    }

    /** Where the lantern's glass starts, over the sill it stands on. */
    double glassFoot() {
        return this.gallery + DECK + SILL;
    }

    private double wall(double height) {
        double share = (height - this.z) / (this.gallery - this.z);
        return (FOOT + (TOP - FOOT) * share) * this.k;
    }

    /** The lantern room's glass, one face a side, in its light. */
    private void glass(BeingSketch b, WorkPose pose, double sill) {
        boolean awake = pose.stance() == WorkPose.Stance.AWAKE;
        boolean glare = pose.has(TowerCue.GLARE);
        boolean day = pose.has(TowerCue.DAYLIGHT);
        Color glass = glare ? SHADED : spotlit(pose) ? day ? HELD_DAY : HELD : day ? DAY : awake ? LIT : UNLIT;
        BeingPoint middle = new BeingPoint(0, 0, (sill + this.glassTop) / 2);
        for (int i = 0; i < SIDES; i++) {
            double a = corner(i);
            double c = corner(i + 1);
            b.facet(glass, true, 0, 0, middle.z(), List.of(at(this.room, a, sill), at(this.room, c, sill),
                    at(this.room, c, this.glassTop), at(this.room, a, this.glassTop)));
            if (glare) {
                double out = this.room * 1.01;
                for (double at : SLITS) {
                    double z0 = sill + (this.glassTop - sill) * at;
                    double z1 = z0 + (this.glassTop - sill) * SLIT_HIGH;
                    b.facet(awake ? SLIT : SLIT_ASLEEP, true, 0, 0, middle.z(), List.of(at(out, a, z0), at(out, c, z0),
                            at(out, c, z1), at(out, a, z1)));
                }
            }
        }
    }

    /** Kinship's ring of panes in the gallery's floor: one lit for each pane the light holds, the rest dark. */
    private void panes(BeingSketch b, List<LanternPane> lit, double deck) {
        double in = this.room * 1.18;
        double out = PANES_OUT * this.k;
        double gap = 0.1;
        for (int n = 0; n < PANE_ORDER.length; n++) {
            int j = PANE_ORDER[n];
            double m = 2 * Math.PI * j / SIDES;
            double half = Math.PI / SIDES * (1 - gap);
            Color colour = n < lit.size() ? BeingPainter.mix(colourOf(lit.get(n)), Color.WHITE, 0.15) : EMPTY_PANE;
            double top = deck + 0.002;
            b.facet(colour, true, 0, 0, deck - 0.05, List.of(at(in, m - half * 0.9, top), at(out, m - half, top),
                    at(out, m + half, top), at(in, m + half * 0.9, top)));
        }
    }

    private static Color colourOf(LanternPane pane) {
        return switch (pane) {
            case LanternPane.Kind kind -> TowerLooks.color(kind.look());
            case LanternPane.Mark mark -> MarkerLooks.color(mark.look());
        };
    }

    /** Steady Light's shutters: a low wall of leaves round the gallery's rim. */
    private void shutters(BeingSketch b, double deck) {
        double r = rim();
        for (int i = 0; i < SIDES; i++) {
            double a = corner(i) + 0.05;
            double c = corner(i + 1) - 0.05;
            BeingPoint middle = new BeingPoint(0, 0, deck);
            b.flatFacet(SHUTTER, middle, List.of(at(r, a, deck), at(r, c, deck), at(r * 1.03, c, deck + SHUTTER_HIGH),
                    at(r * 1.03, a, deck + SHUTTER_HIGH)));
        }
    }

    /**
     * Head Start's bell, hung from a bracket over the gallery's rim at the viewer's right, where the pulse rings from:
     * swung {@code swing} radians out from hanging straight, toward the viewer's right.
     */
    private void bell(BeingSketch b, double deck, double swing) {
        double k = this.k;
        double x = rim() + 0.04 * k;
        double top = deck + SHUTTER_HIGH + 0.08;
        BeingPoint hook = new BeingPoint(x, 0, top + 0.02);
        WorkCut.post(b, this.room * 0.95, 0, deck, 0.008 * k, top + 0.02, 0.008 * k, WorkCut.SMALL_SIDES, IRON);
        WorkCut.bar(b, new BeingPoint(this.room * 0.95, 0, top + 0.02), 0.008 * k, hook, 0.008 * k, WorkCut.SMALL_SIDES,
                IRON);
        BeingPoint crown = down(hook, swing, 0.01);
        BeingPoint waist = down(hook, swing, 0.06);
        BeingPoint lip = down(hook, swing, 0.095);
        WorkCut.bar(b, crown, 0.022 * k, waist, 0.03 * k, SIDES, BELL);
        WorkCut.bar(b, waist, 0.03 * k, lip, 0.056 * k, SIDES, BELL);
        WorkCut.bar(b, lip, 0.056 * k, down(hook, swing, 0.1), 0.05 * k, SIDES, BELL_MOUTH);
    }

    /** The point {@code far} down a bell hung from {@code hook} and swung {@code swing} radians. */
    private static BeingPoint down(BeingPoint hook, double swing, double far) {
        return new BeingPoint(hook.x() + far * Math.sin(swing), hook.y(), hook.z() - far * Math.cos(swing));
    }

    private static double[] at(double r, double angle, double z) {
        return new double[] {r * Math.cos(angle), r * Math.sin(angle), z};
    }

    private static double corner(int i) {
        return 2 * Math.PI * (i + 0.5) / SIDES;
    }
}
