package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.Map;

/**
 * The natives of the forge, in iron and fire: dark cast iron, furnace orange and a white-hot heart, dark eyes on
 * whatever burns. Its members: {@link EnemyLook#COLOSSUS}, {@link EnemyLook#MOLTEN_CORE}, {@link EnemyLook#EMBER}.
 */
final class ForgeBeings {

    private static final Color IRON = new Color(60, 56, 62);
    private static final Color IRON_DARK = new Color(42, 39, 44);
    private static final Color IRON_HELM = new Color(74, 68, 74);
    /** The fire inside the iron, where it shows through the seam of the shell. */
    private static final Color EMBER_SEAM = new Color(200, 84, 36);
    private static final Color FURNACE = new Color(255, 140, 40);
    private static final Color WHITE_HOT = new Color(255, 240, 160);
    private static final Color SOOT = new Color(58, 34, 26);

    private ForgeBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.COLOSSUS, new WalkingDesign(ForgeBeings::colossus, Gait.of(2.4, 0).fine()),
                EnemyLook.MOLTEN_CORE, new WalkingDesign(ForgeBeings::moltenCore, Gait.of(2.4, 0).fine()),
                EnemyLook.EMBER, new WalkingDesign(ForgeBeings::ember, Gait.of(2.4, 0)));
    }

    /**
     * A giant in a shell of dark cast iron, the fire inside showing at the seam between its halves, under a helm whose
     * face is a furnace slit, heavy fists, heat shimmering off its shoulders. It sways as it strides; as it stands open its
     * fists spread, the door in its chest swings wide and the white-hot core shows. Each stop it spends leaves its seams
     * hotter and sheds embers from them as it walks. Emptied, its slit is dark and its seams split orange, the helm knocked
     * askew. It dies by giving way to its core, which bursts out of it: nothing of it is left to draw.
     */
    private static Being colossus(BeingPose pose) {
        // What the core bursts out of is drawn where it stands, by the core.
        if (pose.death() > 0) {
            return new BeingSketch().shadow(0.05).done();
        }
        double step = pose.step();
        double sway = 0.07 * step;
        double bob = 0.04 * Math.abs(step);
        ColossusPoses worn = ColossusPoses.numbered(pose.body());
        double cast = Math.max(pose.cast(), worn.open());
        boolean emptied = worn.emptied();
        double spent = emptied ? 1 : (double) worn.spent() / ColossusPoses.MOST_SPENT;
        BeingSketch b = new BeingSketch();
        double lift = cast;
        double reach = 0.25 * cast;
        Color seam = emptied ? FURNACE : BeingPainter.mix(EMBER_SEAM, FURNACE, Math.max(cast, spent));
        b.ball(0.2 + 0.24 * step, 0.48, 0.2, 0.3, IRON_DARK)
                .ball(0.2 - 0.24 * step, -0.48, 0.2, 0.3, IRON_DARK)
                .ball(0, 0, 0.72, 0.62, IRON_DARK)
                .lamp(0, sway * 0.5, 0.96 + bob, emptied ? 0.86 : 0.8, seam)
                .limb(0, sway, 1.26 + bob, 0.78, 0, sway, 1.38 + bob, 0.82, IRON);
        for (int side = -1; side <= 1; side += 2) {
            double rise = (pose.gait() + (side + 1) * 0.25) % 1;
            b.halo(0, side * 0.62 + sway, 1.62 + bob + 0.5 * rise, 0.55, FURNACE, (0.1 + 0.12 * spent) * (1 - rise));
            if (spent > 0) {
                // Embers drop from the seam the further it walks: where each is follows the stride, not a clock.
                double fall = (pose.gait() + (side + 1) * 0.37) % 1;
                b.lamp(0.6, side * 0.22 + sway * 0.5, 1.1 + bob - 0.9 * fall, 0.07, WHITE_HOT);
            }
        }
        if (cast > 0) {
            // The door swings out to one side and the core shows in the opening.
            b.lamp(0.5, sway * 0.5, 1.1 + bob, 0.42, WHITE_HOT)
                    .ball(0.42, 0.62 + sway, 1.1 + bob, 0.26, IRON_HELM)
                    .halo(0.6, sway * 0.5, 1.1 + bob, 1.4, FURNACE, 0.7);
        }
        for (int side = -1; side <= 1; side += 2) {
            double swing = -side * 0.24 * step;
            double fx = 0.3 + swing + reach;
            double fy = side * (0.92 + reach) + sway;
            double fz = 0.7 + bob + lift;
            b.limb(0, side * 0.66 + sway, 1.5 + bob, 0.3, fx, fy, fz, 0.24, IRON)
                    .ball(fx, fy, fz, 0.36, IRON_DARK);
        }
        double hx = 0.2;
        double hy = sway * 1.3 + (emptied ? 0.12 : 0);
        double hz = 1.94 + bob - (emptied ? 0.1 : 0);
        double hr = 0.5;
        b.ball(hx, hy, hz, hr, IRON_HELM);
        double[] front = {1, 0, 0.2};
        double sx = hx + hr * 0.84;
        double half = 0.26;
        if (emptied) {
            return b.mark(SOOT, 0.2, front, sx, hy - half, hz - 0.02, sx + 0.02, hy, hz - 0.02, sx, hy + half, hz - 0.02)
                    .halo(0, sway * 0.5, 0.96 + bob, 1.1, FURNACE, 0.35)
                    .shadow(1.05)
                    .done();
        }
        b.mark(FURNACE, 0.2 + 0.06 * cast, front, sx, hy - half, hz - 0.02, sx + 0.02, hy, hz - 0.02, sx, hy + half, hz - 0.02)
                .mark(WHITE_HOT, 0.07 + 0.05 * cast, front, sx + 0.01, hy - half * 0.6, hz - 0.02, sx + 0.03, hy, hz - 0.02, sx + 0.01,
                        hy + half * 0.6, hz - 0.02)
                .halo(sx, hy, hz, 0.7 + 0.8 * cast, FURNACE, 0.45 + 0.35 * cast)
                .shadow(1.05);
        return b.done();
    }

    /**
     * What the Colossus melts into: a round blazing body with tongues of flame flickering up from it, leaning back the
     * faster its hurt drives it, its white-hot heart at the front with two dark eyes in it, pulsing as it goes. It dies by
     * going out: the flames sink and it cools to a dark crust as it settles.
     */
    private static Being moltenCore(BeingPose pose) {
        double gait = pose.gait();
        double gone = pose.death();
        MoltenCorePoses worn = MoltenCorePoses.numbered(pose.body());
        double live = 1 - gone;
        double pulse = 1 + 0.06 * Math.cos(2 * Math.PI * gait);
        double lean = 0.07 + 0.5 * worn.leaning();
        Color blaze = BeingPainter.mix(new Color(235, 126, 74), SOOT, 0.8 * gone);
        Color flame = BeingPainter.mix(new Color(255, 186, 78), SOOT, gone);
        Color heart = BeingPainter.mix(WHITE_HOT, FURNACE, gone);
        BeingSketch b = new BeingSketch();
        double bz = 0.8;
        // Each tongue: where it rises from (x, y, height over the middle), how tall it stands, its phase in the flicker.
        double[][] tongues = {{-0.16, 0, 0.36, 1.6, 0}, {0, 0.44, 0.24, 1.05, 0.33}, {0, -0.44, 0.24, 1.05, 0.66},
            {-0.42, 0.26, 0.16, 0.8, 0.5}, {-0.42, -0.26, 0.16, 0.8, 0.83}};
        for (double[] t : tongues) {
            double flicker = Math.sin(2 * Math.PI * (gait + t[4]));
            double tall = (t[3] + 0.18 * flicker) * live;
            double tx = t[0] - lean * tall - 0.08 * flicker;
            b.limb(t[0], t[1], bz + t[2], 0.34, tx, t[1] * 1.3, bz + t[2] + tall, 0.03, blaze)
                    .limb(t[0] + 0.04, t[1], bz + t[2] + 0.12, 0.17, (t[0] + tx) / 2, t[1] * 1.15, bz + t[2] + tall * 0.6, 0.02, flame);
        }
        b.ball(0, 0, bz, 0.74 * pulse, blaze)
                .head(0.32, 0, bz + 0.02, 0.44 * pulse, heart, Face.bare(Face.Eyes.dark(0.12, 0.45, 0.45, SOOT)))
                .halo(0.2, 0, bz + 0.2, 1.7 * live, FURNACE, 0.45 * live);
        return b.shadow(0.9).sinking(gone);
    }

    /** A tiny flame sprite with two dark eyes, its tip trailing up behind it as it darts; it dies by going out. */
    private static Being ember(BeingPose pose) {
        double gait = pose.gait();
        double gone = pose.death();
        double live = 1 - gone;
        double wave = Math.sin(2 * Math.PI * gait);
        Color body = BeingPainter.mix(new Color(251, 177, 63), new Color(70, 62, 60), gone);
        Color tip = BeingPainter.mix(new Color(234, 128, 72), new Color(60, 54, 52), gone);
        return new BeingSketch()
                .hover((0.42 + 0.08 * wave) * (1 - 0.6 * gone))
                .limb(-0.16, 0, 0.72, 0.38, -0.3, 0.2 * wave, (2.9 + 0.25 * Math.cos(2 * Math.PI * gait)) * (1 - 0.6 * gone), 0.01,
                        tip)
                .head(0.06, 0, 0.55, 0.5 * (1 - 0.3 * gone), body, Face.bare(Face.Eyes.dark(0.15, 0.48, 0.15, SOOT)))
                .halo(0, 0, 0.6, 1.3 * live, FURNACE, 0.5 * live)
                .shadow(0.55)
                .done();
    }
}
