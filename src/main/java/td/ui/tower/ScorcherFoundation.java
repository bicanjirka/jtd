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
import static td.ui.tower.TowerFoundations.cos;
import static td.ui.tower.TowerFoundations.ell;
import static td.ui.tower.TowerFoundations.minus;
import static td.ui.tower.TowerFoundations.mix;
import static td.ui.tower.TowerFoundations.mv;
import static td.ui.tower.TowerFoundations.ngon;
import static td.ui.tower.TowerFoundations.open;
import static td.ui.tower.TowerFoundations.plinth;
import static td.ui.tower.TowerFoundations.poly;
import static td.ui.tower.TowerFoundations.sin;
import static td.ui.tower.TowerFoundations.tones;

/** The Scorcher's foundations: its fuel tank and furnace, the plain nozzle, the dragon's head and Soulfire's. */
final class ScorcherFoundation {

    private static final Color SOUL_STONE = new Color(0x7a54d8);
    private static final Color SOUL_FLAME = new Color(0xb9a0ff);

    private ScorcherFoundation() {
    }

    // ---- Scorcher ----------------------------------------------------------------------------------------------------

    /**
     * A fuel tank, then a tank and its reserve, then a grated firebox, then an armoured furnace whose vents glow while
     * it pours. {@code soul} is the dark metal that burns violet.
     */
    static Build scorcher(int tier, TowerPose pose, boolean soul) {
        Tones metal = soul ? new Tones(new Color(0x1f1b2a), new Color(0x3d3650), new Color(0x8a78c0))
                : Tones.of(colour(TowerLook.SCORCHER));
        Tones iron = tones(soul ? 0x3a3648 : 0x565a66);
        Color hot = soul ? SOUL_FLAME : new Color(0xffb347);
        Build b = plinth(tier, soul ? SOUL_STONE : colour(TowerLook.SCORCHER), r -> ngon(0, 0, 16, r, 0));
        double r = b.bodyRadius;
        double z = b.top;
        boolean streaming = pose.has(TowerCue.STREAMING);
        if (tier == 0) {
            b.solid(circ(0, 0, r * 0.74), z, 0.16, metal);
            b.line(circ(0, 0, r * 0.5), z + 0.16, metal.shade(), 0.016);
            z += 0.16;
        } else if (tier == 1) {
            b.solid(circ(-0.15, 0.13, 0.085), z, 0.12, metal);
            b.line(circ(-0.15, 0.13, 0.05), z + 0.12, metal.shade(), 0.014);
            b.solid(circ(0.02, -0.02, r * 0.62), z, 0.16, metal);
            b.line(circ(0.02, -0.02, r * 0.42), z + 0.16, metal.shade(), 0.016);
            b.line(open(-0.15, 0.13, -0.16, 0.0, -0.06, -0.04), z + 0.16, new Color(0x2c2c32), 0.03);
            z += 0.16;
        } else if (tier == 2) {
            double g = r * 0.80;
            b.flat(box(0, 0, g * 2, g * 2), z, soul ? new Color(0x2a1c4a) : new Color(0x5a1e10));
            for (int i = 0; i < 5; i++) {
                b.flat(circ(-g * 0.7 + i * g * 0.35, (i % 2 == 0 ? -1 : 1) * g * 0.72, 0.022), z, hot);
            }
            b.solid(minus(box(0, 0, g * 2.1, g * 2.1), box(0, 0, g * 1.74, g * 1.74)), z, 0.07, iron);
            for (int i = -1; i <= 1; i++) {
                b.line(open(i * g * 0.5, -g * 0.9, i * g * 0.5, g * 0.9), z + 0.07, iron.body(), 0.022);
            }
            b.solid(circ(-g * 0.62, g * 0.62, 0.075), z + 0.07, 0.11, metal);
            b.solid(circ(g * 0.62, g * 0.62, 0.075), z + 0.07, 0.11, metal);
            b.solid(circ(0, -0.02, 0.135), z + 0.07, 0.15, metal);
            b.line(circ(0, -0.02, 0.09), z + 0.22, metal.shade(), 0.016);
            z += 0.22;
        } else {
            b.solid(ngon(0, 0, 8, r, 22.5), z, 0.22, iron);
            z += 0.22;
            b.line(ngon(0, 0, 8, r * 0.86, 22.5), z, metal.body(), 0.028);
            Color lit = soul ? new Color(0xd9c8ff) : new Color(0xffd34d);
            Color cold = soul ? new Color(0x4a3a80) : new Color(0x8a3418);
            for (int i = 0; i < 4; i++) {
                b.flat(at(box(0, 0, 0.045, 0.12), 45 + i * 90, r * 0.60), z, streaming ? lit : cold);
                if (streaming) {
                    b.glow(cos(45 + i * 90) * r * 0.60, sin(45 + i * 90) * r * 0.60, 0.09, z, alpha(hot, 0.7));
                }
            }
            b.solid(circ(-0.105, 0.12, 0.08), z, 0.10, metal);
            b.solid(circ(0.105, 0.12, 0.08), z, 0.10, metal);
            b.solid(circ(0, 0, 0.11), z, 0.05, metal);
            z += 0.05;
        }
        b.top = z;
        if (soul) {
            return b.aim(soulHead(z, pose));
        }
        if (pose.has(TowerCue.DRAGONS_BREATH)) {
            return b.aim(dragonHead(z, pose));
        }
        return b.aim(nozzle(z, pose, metal, iron));
    }

    /** The plain nozzle: a pipe to a flared tip that cools as it reloads, a pilot flame while it waits. */
    private static Build nozzle(double z, TowerPose pose, Tones metal, Tones iron) {
        boolean streaming = pose.has(TowerCue.STREAMING);
        double len = pose.has(TowerCue.LONG_BARREL) ? 0.31 : 0.25;
        Color pilot = new Color(0xffd34d);
        Color tip = streaming ? new Color(0xfff2c0) : mix(new Color(0xff5a2a), iron.body(), pose.reload());
        Build h = new Build();
        h.solid(circ(0, 0, 0.066), z, 0.03, iron);
        h.solid(box(len / 2, 0, len, 0.05), z + 0.03, 0.03, Tones.of(metal.highlight()));
        h.solid(poly(len - 0.01, -0.028, len + 0.065, -0.055, len + 0.065, 0.055, len - 0.01, 0.028), z + 0.03, 0.035,
                Tones.of(tip));
        if (!streaming) {
            h.flat(poly(len + 0.065, -0.014, len + 0.105, 0, len + 0.065, 0.014), z + 0.065, pilot);
            h.light(Life.FLICKER, len + 0.085, 0, z + 0.065, 0.06, pilot);
        }
        return h;
    }

    // ---- Scorcher: the dragon's head --------------------------------------------------------------------------------

    /**
     * A dragon's head for a Scorcher that breathes: neck, crest, a lower jaw that drops while it streams, skull, brow,
     * horns swept back. Built along +X from prisms at their own heights, so turning it in plan turns it in space.
     */
    static Build dragonHead(double z, TowerPose pose) {
        Tones iron = tones(0x565a66);
        Tones scale = tones(0xb4452c);
        Tones crest = tones(0x8a2f22);
        Tones belly = tones(0xe2a04a);
        Tones bone = tones(0xe6dcc4);
        boolean streaming = pose.has(TowerCue.STREAMING);
        double x = pose.has(TowerCue.LONG_BARREL) ? 0.06 : 0;
        Color maw = streaming ? new Color(0xfff2c0) : mix(new Color(0xff5a2a), new Color(0x3a1410), pose.reload());
        Color eye = streaming ? Color.WHITE : new Color(0xffe066);
        double gape = streaming ? 0.04 : 0.012;
        Build h = new Build();
        h.solid(circ(0, 0, 0.075), z, 0.03, iron);
        h.solid(ell(-0.015 + x / 2, 0, 0.07 + x / 2, 0.062), z + 0.03, 0.10, scale);
        h.solid(poly(-0.17, 0, -0.07, -0.026, -0.07, 0.026), z + 0.05, 0.05, crest);
        h.solid(mv(ell(0.02, 0, 0.062, 0.056), x, 0), z + 0.13, 0.04, scale);
        h.solid(poly(-0.13 + x, 0, -0.04 + x, -0.024, -0.04 + x, 0.024), z + 0.13, 0.06, crest);
        double jaw = z + 0.125;
        h.solid(mv(poly(0.0, -0.066, 0.22, -0.042, 0.295, 0, 0.22, 0.042, 0.0, 0.066), x, 0), jaw - gape, 0.035,
                belly);
        h.flat(mv(poly(0.07, -0.034, 0.275, 0, 0.07, 0.034), x, 0), jaw + 0.035 - gape, maw);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 3; i++) {
                h.flat(mv(poly(0.12 + i * 0.045, side * 0.044, 0.142 + i * 0.045, side * 0.020, 0.164 + i * 0.045,
                        side * 0.040), x, 0), jaw + 0.035 - gape, bone.highlight());
            }
        }
        double skull = jaw + 0.05;
        for (int side = -1; side <= 1; side += 2) {
            h.solid(mv(poly(-0.02, side * 0.088, -0.16, side * 0.158, -0.08, side * 0.080), x, 0), skull + 0.005,
                    0.025, bone);
        }
        h.solid(mv(poly(-0.125, 0, -0.095, -0.092, 0.04, -0.086, 0.135, -0.054, 0.30, -0.038, 0.35, 0, 0.30, 0.038,
                0.135, 0.054, 0.04, 0.086, -0.095, 0.092), x, 0), skull, 0.065, scale);
        h.flat(mv(ell(0.318, -0.013, 0.010, 0.006), x, 0), skull + 0.065, new Color(0x2a0e0a));
        h.flat(mv(ell(0.318, 0.013, 0.010, 0.006), x, 0), skull + 0.065, new Color(0x2a0e0a));
        h.solid(mv(poly(0.09, 0, 0.13, -0.012, 0.27, 0, 0.13, 0.012), x, 0), skull + 0.065, 0.012, crest);
        h.solid(mv(poly(-0.13, 0, -0.105, -0.072, 0.03, -0.066, 0.095, 0, 0.03, 0.066, -0.105, 0.072), x, 0),
                skull + 0.065, 0.04, scale);
        for (int side = -1; side <= 1; side += 2) {
            h.flat(mv(poly(0.035, side * 0.084, 0.115, side * 0.058, 0.055, side * 0.050), x, 0), skull + 0.065, eye);
            h.flat(mv(circ(0.07, side * 0.064, 0.009), x, 0), skull + 0.065, new Color(0x2a0e0a));
            h.solid(mv(poly(-0.05, side * 0.062, -0.27, side * 0.145, -0.095, side * 0.028), x, 0), skull + 0.105,
                    0.04, bone);
        }
        if (streaming) {
            h.glow(0.30 + x, 0, 0.13, jaw + 0.03, alpha(new Color(0xffd34d), 0.85));
        } else {
            h.flat(mv(poly(0.285, -0.014, 0.325, 0, 0.285, 0.014), x, 0), jaw + 0.035 - gape, new Color(0xffd34d));
            h.light(Life.FLICKER, 0.305 + x, 0, jaw + 0.03, 0.06, new Color(0xffd34d));
        }
        return h;
    }

    // ---- Scorcher: Soulfire's head ----------------------------------------------------------------------------------

    /**
     * A soul cage: a dark barrel banded in pale violet, two blades and a fang holding a pale soul flame at its tip, a
     * small skull for a counterweight. The flame whitens while it streams; the blades cool as the nozzle did.
     */
    static Build soulHead(double z, TowerPose pose) {
        Tones metal = new Tones(new Color(0x1f1b2a), new Color(0x3d3650), new Color(0x8a78c0));
        Tones iron = tones(0x3a3648);
        Tones bone = tones(0xd9d2e6);
        boolean streaming = pose.has(TowerCue.STREAMING);
        double len = pose.has(TowerCue.LONG_BARREL) ? 0.27 : 0.21;
        Color soul = new Color(0xd5e6ff);
        Color tip = streaming ? new Color(0xf2ecff) : mix(SOUL_FLAME, iron.body(), pose.reload());
        Build h = new Build();
        h.solid(circ(0, 0, 0.066), z, 0.03, iron);
        h.solid(box(len / 2, 0, len, 0.058), z + 0.03, 0.036, metal);
        h.flat(box(len * 0.45, 0, 0.022, 0.058), z + 0.066, SOUL_FLAME);
        h.flat(box(len * 0.75, 0, 0.022, 0.058), z + 0.066, SOUL_FLAME);
        h.solid(circ(-0.055, 0, 0.042), z + 0.03, 0.05, bone);
        h.flat(circ(-0.045, -0.016, 0.011), z + 0.08, new Color(0x1f1b2a));
        h.flat(circ(-0.045, 0.016, 0.011), z + 0.08, new Color(0x1f1b2a));
        for (int side = -1; side <= 1; side += 2) {
            h.solid(poly(len - 0.03, side * 0.03, len + 0.02, side * 0.082, len + 0.125, side * 0.06, len + 0.06,
                    side * 0.045), z + 0.03, 0.04, Tones.of(tip));
        }
        double orb = streaming ? 0.04 : 0.03;
        h.glow(len + 0.065, 0, streaming ? 0.13 : 0.085, z + 0.06, alpha(SOUL_FLAME, streaming ? 0.95 : 0.7));
        h.flat(circ(len + 0.065, 0, orb), z + 0.06, streaming ? Color.WHITE : soul);
        h.solid(poly(len - 0.02, -0.014, len + 0.06, 0, len - 0.02, 0.014), z + 0.075, 0.02, metal);
        if (!streaming) {
            h.light(Life.FLICKER, len + 0.065, 0, z + 0.06, 0.075, soul);
        }
        return h;
    }
}
