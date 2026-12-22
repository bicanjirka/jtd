package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.List;
import java.util.Map;

/**
 * A walking keep, eight-sided, four roofed turrets and a banner round it, and over
 * its battlements the helm of what wears it. Hits take its merlons, its roofs and its banner off it, and each phase of
 * its fight lights a fiercer fire in it.
 */
final class CitadelBeing {

    private static final int SIDES = 8;
    private static final double SIDE_RADIANS = 2 * Math.PI / SIDES;
    /** The battlements' merlons in the order they break off. */
    private static final int[] BREAKING = {7, 4, 2, 5, 0, 1, 3, 6};
    /** A turret: where it stands, how tall, and after how much wear, counted over all phases, its roof comes off. */
    private record Turret(double x, double y, double tall, int openAt) {
    }

    /** What a turret is painted in: its wall, its top, and what burns in it once it is open. */
    private record Tones(Color wall, Color top, Color fire) {
    }

    private static final List<Turret> TURRETS = List.of(new Turret(-0.66, -0.7, 1.75, 6), new Turret(-0.66, 0.7, 1.75, 13),
            new Turret(0.6, -0.78, 1.4, 10), new Turret(0.6, 0.78, 1.4, 2));
    private static final double ROOF_HEIGHT = 0.85;
    /** After how much wear, counted over all phases, its banner is down. */
    private static final int BANNER_DOWN = 8;
    private static final int FLAMES = 7;
    private static final Color FLAME = new Color(255, 112, 40);
    private static final Color VISOR = new Color(16, 18, 30);
    private static final Color ROOF = new Color(52, 68, 118);
    private static final Color BANNER = new Color(196, 58, 72);
    private static final Color[] STEEL = {new Color(142, 154, 178), new Color(128, 138, 162), new Color(112, 120, 146),
        new Color(98, 102, 126)};
    private static final Color[] FIRE = {new Color(255, 200, 104), new Color(255, 178, 72), new Color(255, 160, 58),
        new Color(255, 214, 140)};
    /** How much paler than its fire its eyes burn, to be told from the flames beside them. */
    private static final double[] EYES_PALER = {0, 0, 0.6, 0.6};
    private static final double[] FIRELIGHT = {0.06, 0.3, 0.5, 0.65};

    private CitadelBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.CITADEL, CitadelBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        double step = pose.step();
        BossPoses worn = BossPoses.numbered(pose.body());
        int phase = Math.min(worn.phase(), STEEL.length - 1);
        int damage = worn.phase() * BossPoses.WEARS + worn.wear();
        Color steel = STEEL[phase];
        Color dark = BeingPainter.mix(steel, new Color(22, 26, 44), 0.5);
        Color pale = BeingPainter.mix(steel, Color.WHITE, 0.3);
        Color fire = FIRE[phase];
        double sway = 0.03 * step;
        BeingSketch b = new BeingSketch();
        BoneSketch bones = wearer(sway);
        for (int side = -1; side <= 1; side += 2) {
            double ahead = 0.08 + 0.24 * step * side;
            b.block(ahead, side * 0.44, 0, 0.34, 0.27, dark, BeingPainter.mix(steel, dark, 0.4));
            bones.bone(0.13, sway, side * 0.28, 0.1, ahead, side * 0.44, -0.2).hand(ahead + 0.1, side * 0.44, 0, 0.26, 0);
        }
        for (Turret t : TURRETS) {
            turret(b, sway, t, damage, new Tones(steel, pale, BeingPainter.mix(dark, fire, FIRELIGHT[phase] * (1 - pose.death()))));
        }
        if (damage < BANNER_DOWN) {
            b.limb(sway - 0.55, 0, 1.7, 0.05, sway - 0.55, 0, 3.5, 0.03, dark)
                    .limb(sway - 0.6, 0, 3.3, 0.2, sway - 1.3, 0.2 * step, 3.1, 0.02, BANNER);
        }
        wall(b, sway, 0.74, 0.3, 1.5, steel, dark);
        wall(b, sway, 0.88, 1.5, 1.8, pale, dark);
        // The fire burns under its helm: the floor of its battlements glows with it.
        b.lamp(sway, 0, 1.8, 0.84, BeingPainter.mix(dark, fire, FIRELIGHT[phase] * (1 - pose.death())));
        merlons(b, sway, Math.min(BREAKING.length, (damage + 1) / 2), pale, dark);
        seams(b, sway, phase, fire);
        flames(b, pose, phase, fire);
        helm(b, sway + 0.04, BeingPainter.mix(steel, dark, 0.55), BeingPainter.mix(fire, Color.WHITE, EYES_PALER[phase]));
        return b.halo(sway, 0, 1.8, 1.5, fire, 0.4 * FIRELIGHT[phase] * (1 - pose.death()))
                .bones(bones.done()).shadow(1.15).sinking(pose.death());
    }

    /** The helm of what wears it: a drum of eight cut sides under a flat crown, two slits burning in the dark across its front. */
    private static void helm(BeingSketch b, double x, Color steel, Color eyes) {
        b.crag(x, 0, 1.3, 0.58, 2.42, 0.46, SIDES, steel).crag(x, 0, 2.42, 0.46, 2.52, 0.35, SIDES, BeingPainter.mix(steel, Color.WHITE, 0.14));
        new HelmVisor(x, 0, new HelmVisor.Edge(1.94, 0.54), new HelmVisor.Edge(2.32, 0.5)).cut(b, VISOR, eyes);
    }

    /** What wears the keep, but for its legs: its arms up in the towers before it. */
    private static BoneSketch wearer(double x) {
        BoneSketch bones = new BoneSketch().skull(x + 0.04, 0, 2.3, 0.4).cage(0.62, 0.45, x + 0.1, 0, 1.2, x, 0, -0.1)
                .bone(0.12, x, -0.55, 1.35, x, 0.55, 1.35).bone(0.13, x, -0.3, 0.1, x, 0.3, 0.1);
        for (int side = -1; side <= 1; side += 2) {
            bones.bone(0.12, x, side * 0.55, 1.35, x + 0.5, side * 0.76, 0.6).hand(x + 0.55, side * 0.78, 0.7, 0.3, 0)
                    .bone(0.1, x - 0.1, side * 0.5, 1.35, x - 0.62, side * 0.68, 1.5);
        }
        return bones;
    }

    /** The eight walls {@code out} from the middle, from {@code low} to {@code high}, every other one a darker tone. */
    private static void wall(BeingSketch b, double x, double out, double low, double high, Color steel, Color dark) {
        double half = out * Math.tan(SIDE_RADIANS / 2);
        for (int i = 0; i < SIDES; i++) {
            double a = (i + 0.5) * SIDE_RADIANS;
            Color tone = i % 2 == 0 ? steel : BeingPainter.mix(steel, dark, 0.35);
            b.plate(x + Math.cos(a) * out, Math.sin(a) * out, (low + high) / 2, new double[] {-Math.sin(a) * half, Math.cos(a) * half, 0},
                    new double[] {0, 0, (high - low) / 2}, 0.06, tone, dark);
        }
    }

    private static void merlons(BeingSketch b, double x, int broken, Color steel, Color dark) {
        for (int k = broken; k < BREAKING.length; k++) {
            double a = BREAKING[k] * SIDE_RADIANS;
            b.block(x + Math.cos(a) * 0.78, Math.sin(a) * 0.78, 1.8, 2.12, 0.15, steel,
                    BeingPainter.mix(steel, Color.WHITE, 0.25));
        }
        for (int k = 0; k < broken; k++) {
            double a = BREAKING[k] * SIDE_RADIANS;
            b.block(x + Math.cos(a) * 0.78, Math.sin(a) * 0.78, 1.8, 1.88, 0.13, dark, dark);
        }
    }

    /** A turret under its roof, or with that gone broken open. */
    private static void turret(BeingSketch b, double x, Turret t, int damage, Tones tones) {
        boolean open = damage >= t.openAt();
        double high = t.tall() * (open ? 0.82 : 1);
        b.block(x + t.x(), t.y(), 0.5, high, 0.25, tones.wall(), open ? tones.fire() : tones.top());
        if (!open) {
            b.crag(x + t.x(), t.y(), high, 0.4, high + ROOF_HEIGHT, 0.02, 6, ROOF);
        }
    }

    /** The fire over its battlements once its phases have laid it open, its tongues leaping with its step. */
    private static void flames(BeingSketch b, BeingPose pose, int phase, Color fire) {
        double tall = (phase - 1) * 0.75 * (1 - pose.death());
        for (int i = 0; i < FLAMES && tall > 0; i++) {
            double a = (i + 0.5) * 2 * Math.PI / FLAMES;
            double leap = tall * (0.75 + 0.35 * Math.sin(i * 2.3 + pose.step() * 2));
            b.flow(Math.cos(a) * 0.6, Math.sin(a) * 0.6, 1.8, 0.24, Math.cos(a) * 0.72 - 0.15, Math.sin(a) * 0.72, 1.9 + leap, 0.01,
                    BeingPainter.mix(fire, FLAME, i % 2 == 0 ? 0.35 : 0.9));
        }
    }

    /** The cracks its fire shows through, more in each phase. */
    private static void seams(BeingSketch b, double x, int phase, Color fire) {
        double[] front = {0.8, 0, 0.6};
        if (phase > 0) {
            b.mark(fire, 0.07, front, x + 0.8, -0.1, 1.4, x + 0.82, 0.06, 1.05, x + 0.8, -0.04, 0.75);
        }
        if (phase > 1) {
            b.mark(fire, 0.08, front, x + 0.8, -0.3, 1.45, x + 0.82, -0.2, 1.15, x + 0.8, -0.34, 0.8);
        }
        if (phase > 2) {
            b.mark(fire, 0.09, front, x + 0.8, 0.24, 1.45, x + 0.82, 0.3, 1.1, x + 0.8, 0.14, 0.6);
        }
    }
}
