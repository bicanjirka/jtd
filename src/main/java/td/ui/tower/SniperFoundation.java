package td.ui.tower;

import td.ui.paint.Tones;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.tower.TowerFoundations.Build;
import td.ui.tower.TowerFoundations.Life;

import java.awt.Color;

import static td.ui.tower.TowerFoundations.alpha;
import static td.ui.tower.TowerFoundations.at;
import static td.ui.tower.TowerFoundations.box;
import static td.ui.tower.TowerFoundations.circ;
import static td.ui.tower.TowerFoundations.colour;
import static td.ui.tower.TowerFoundations.ell;
import static td.ui.tower.TowerFoundations.mix;
import static td.ui.tower.TowerFoundations.ngon;
import static td.ui.tower.TowerFoundations.open;
import static td.ui.tower.TowerFoundations.plinth;
import static td.ui.tower.TowerFoundations.star;
import static td.ui.tower.TowerFoundations.tones;

/** The Sniper's foundation: a watchtower of triangles, and its rifle as the head it aims. */
final class SniperFoundation {

    private static final Color GUNMETAL = new Color(0x59626a);
    /** Steady Aim from this many stacks shows as focused. */
    static final int FOCUS_STACKS = 5;
    static final Color FOCUS_GREEN = new Color(0x9dffb0);
    static final Color KEEN_GOLD = new Color(0xffd36a);
    /**
     * Frenzy throws the head about: one of these offsets, in cells (along the barrel, across it), a step of the tick
     * clock while Frenzy runs; the head is drawn at each, so the shake costs four kept pictures a heading.
     */
    static final double[][] FRENZY_SHAKE = {{0, 0.014}, {-0.012, -0.010}, {0.008, -0.016}, {-0.006, 0.012}};
    static final int FRENZY_STEPS = FRENZY_SHAKE.length;
    /** Frenzy's shake moves to its next step this many ticks apart. */
    static final int FRENZY_SHAKE_TICKS = 2;

    private SniperFoundation() {
    }

    static Build sniper(int tier, TowerPose pose) {
        Color green = colour(TowerLook.SNIPER);
        Tones body = Tones.of(green);
        Color deck = mix(green, new Color(0x16241a), 0.66);
        Tones under = Tones.of(mix(green, new Color(0x16241a), 0.38));
        Build b = plinth(tier, green, r -> ngon(0, 0, 6, r, 0));
        double r = b.bodyRadius;
        double z = b.top;
        if (tier >= 2) {
            b.solid(ngon(0, 0, 3, r, 90), z, 0.10, under);
            z += 0.10;
        }
        b.solid(ngon(0, 0, 3, r, -90), z, 0.16, body);
        z += 0.16;
        b.flat(ngon(0, 0.005, 3, r * 0.62, -90), z, deck);
        Tones post = Tones.of(body.highlight());
        if (tier >= 1) {
            int mark = b.mark();
            for (int i = 0; i < 3; i++) {
                b.solid(at(circ(0, 0, 0.04), -90 + 120 * i, r * 0.86), z, 0.10, post);
            }
            b.around(mark);
        }
        if (tier >= 3) {
            int mark = b.mark();
            for (int i = 0; i < 3; i++) {
                b.solid(at(circ(0, 0, 0.036), 90 + 120 * i, r * 0.86), z - 0.16, 0.14, post);
            }
            b.around(mark);
            b.solid(ngon(0, 0, 6, r * 0.40, 0), z, 0.10, body);
            z += 0.10;
            b.flat(ngon(0, 0, 6, r * 0.27, 0), z, deck);
        }
        b.top = z;
        return b.aim(sniperHead(z, pose));
    }

    /**
     * The rifle on its swivel, a scope over it, as the game's, with what it now shows: the lens brightens with each
     * Steady Aim stack up to a star; from {@link #FOCUS_STACKS} the scope is focused (a green halo, sight marks either
     * side, a breathing green light at the muzzle); at full stacks under Keen Eye the lens is a golden eye with long
     * rays and a gold line down the barrel. A loaded Fourth Shot burns red-white at the muzzle. Frenzy shakes the whole
     * head by the pose's beat and throws red sparks off it; the embers rising off it are painted live.
     */
    private static Build sniperHead(double z, TowerPose pose) {
        Color green = colour(TowerLook.SNIPER);
        Tones steel = Tones.of(mix(green, Color.WHITE, 0.55));
        Tones gunmetal = Tones.of(GUNMETAL);
        boolean frenzy = pose.has(TowerCue.FRENZY);
        double sx = frenzy ? FRENZY_SHAKE[Math.floorMod(pose.beat(), FRENZY_SHAKE.length)][0] : 0;
        double sy = frenzy ? FRENZY_SHAKE[Math.floorMod(pose.beat(), FRENZY_SHAKE.length)][1] : 0;
        double len = pose.has(TowerCue.LONG_BARREL) ? 0.37 : 0.30;
        double back = pose.recoil() * 0.05 - sx;
        double lensX = 0.09 - back;
        double lensY = -0.05 + sy;
        int stacks = pose.stacks();
        boolean focused = stacks >= FOCUS_STACKS;
        boolean keen = pose.has(TowerCue.KEEN_FOCUS);
        Build h = new Build();
        h.solid(circ(sx, sy, 0.058), z, 0.03, gunmetal);
        h.solid(box((0.04 + len) / 2 - back, sy, len - 0.04, 0.034), z + 0.03, 0.03, steel);
        if (keen) {
            h.line(open(0.06 - back, sy, len - 0.02 - back, sy), z + 0.06, KEEN_GOLD, 0.008);
        }
        if (pose.has(TowerCue.SILVER_ROUND)) {
            h.solid(box(len - 0.05 - back, sy, 0.10, 0.04), z + 0.03, 0.034, tones(0xaad2ff));
            h.flat(circ(len - 0.03 - back, sy - 0.006, 0.012), z + 0.07, Color.WHITE);
        }
        if (pose.has(TowerCue.HOLLOW_POINT)) {
            h.solid(box(len * 0.55 - back, sy, 0.03, 0.058), z + 0.03, 0.036, tones(0xe69646));
        }
        h.solid(box(-0.015 - back, sy, 0.13, 0.072), z + 0.03, 0.04, Tones.of(green));
        h.solid(box(0.035 - back, lensY, 0.10, 0.028), z + 0.05, 0.03, gunmetal);
        if (focused && !keen) {
            h.glow(lensX, lensY, 0.16, z + 0.08, alpha(FOCUS_GREEN, 0.9));
            h.line(circ(lensX, lensY, 0.055), z + 0.08, FOCUS_GREEN, 0.010);
            h.line(open(lensX - 0.07, lensY - 0.035, lensX - 0.07, lensY + 0.035), z + 0.08, FOCUS_GREEN, 0.008);
            h.line(open(lensX + 0.07, lensY - 0.035, lensX + 0.07, lensY + 0.035), z + 0.08, FOCUS_GREEN, 0.008);
            h.light(Life.BREATH, len - back, sy, z + 0.06, 0.07, FOCUS_GREEN);
        }
        if (keen) {
            h.glow(lensX, lensY, 0.20, z + 0.08, alpha(KEEN_GOLD, 0.95));
            h.line(circ(lensX, lensY, 0.06), z + 0.08, KEEN_GOLD, 0.012);
            h.flat(star(lensX, lensY, 4, 0.085, 0.010, 0), z + 0.08, mix(KEEN_GOLD, Color.WHITE, 0.4));
            h.flat(star(lensX, lensY, 4, 0.05, 0.008, 45), z + 0.08, KEEN_GOLD);
            h.flat(circ(lensX, lensY, 0.022), z + 0.08, KEEN_GOLD);
            h.flat(ell(lensX, lensY, 0.006, 0.016), z + 0.08, new Color(0x2a1a04));
            h.light(Life.BREATH, lensX, lensY, z + 0.08, 0.16, KEEN_GOLD);
        } else {
            int lit = Math.min(4, stacks);
            h.flat(circ(lensX, lensY, 0.017), z + 0.08,
                    mix(new Color(0x2c4030), new Color(0xf2fff0), 0.3 + 0.175 * lit));
            if (stacks >= 3) {
                double size = focused ? 0.06 : 0.042;
                h.glow(lensX, lensY, 0.06, z + 0.08, alpha(new Color(0xf2fff0), 0.8));
                h.flat(star(lensX, lensY, 4, size, 0.008, 0), z + 0.08, Color.WHITE);
            } else {
                h.light(Life.GLINT, lensX, lensY, z + 0.08, 0.075, Color.WHITE);
            }
        }
        if (pose.has(TowerCue.HEADHUNTER)) {
            Color hunt = new Color(0xff7850);
            h.line(circ(lensX, lensY, 0.04), z + 0.08, hunt, 0.014);
            h.line(open(lensX - 0.06, lensY, lensX + 0.06, lensY), z + 0.08, hunt, 0.01);
        }
        if (pose.has(TowerCue.FOURTH_SHOT)) {
            h.glow(len - back, sy, 0.15, z + 0.07, alpha(new Color(0xff5a5a), 0.75));
            h.glow(len - back, sy, 0.075, z + 0.07, alpha(Color.WHITE, 0.95));
            h.flat(ngon(len - back, sy, 4, 0.034, 0), z + 0.07, Color.WHITE);
        }
        if (frenzy) {
            Color spark = new Color(0xff4a3a);
            h.glow(-back, sy, 0.13, z + 0.07, alpha(spark, 0.45));
            h.line(open(-0.07 + sx, -0.05 + sy, -0.13 + sx, -0.10 + sy), z + 0.08, spark, 0.016);
            h.line(open(-0.08 + sx, 0.04 + sy, -0.15 + sx, 0.08 + sy), z + 0.08, spark, 0.016);
            h.line(open(sx, 0.055 + sy, -0.02 + sx, 0.115 + sy), z + 0.08, spark, 0.016);
        }
        if (pose.flash()) {
            h.glow(len + 0.02 - back + 0.05 * pose.recoil(), sy, 0.09, z + 0.07, alpha(new Color(0xf4ffe8), 0.9));
        }
        return h;
    }
}
