package td.ui.tower;

import td.ui.paint.Tones;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.tower.TowerFoundations.Build;
import td.ui.tower.TowerFoundations.Life;

import java.awt.Color;
import java.awt.Shape;

import static td.ui.tower.TowerFoundations.LIFT;
import static td.ui.tower.TowerFoundations.alpha;
import static td.ui.tower.TowerFoundations.at;
import static td.ui.tower.TowerFoundations.box;
import static td.ui.tower.TowerFoundations.circ;
import static td.ui.tower.TowerFoundations.colour;
import static td.ui.tower.TowerFoundations.cos;
import static td.ui.tower.TowerFoundations.mix;
import static td.ui.tower.TowerFoundations.mv;
import static td.ui.tower.TowerFoundations.ngon;
import static td.ui.tower.TowerFoundations.open;
import static td.ui.tower.TowerFoundations.plinth;
import static td.ui.tower.TowerFoundations.poly;
import static td.ui.tower.TowerFoundations.sin;
import static td.ui.tower.TowerFoundations.star;
import static td.ui.tower.TowerFoundations.tones;

/** The Aerie's foundations: the crystal spire, Ruby, Shade and the White tower. */
final class SeekerFoundation {

    private static final Color SHADE_STONE = new Color(0x5a6470);
    private static final Color SHADE_LIGHT = new Color(0xa6e8c8);
    private static final Color WHITE_TOWER = new Color(0xe6eaf2);
    private static final Color WHITE_LIGHT = new Color(0xfff4d6);
    private static final Color WHITE_ROOF = new Color(0x8fa9d6);
    private static final Color WHITE_GOLD = new Color(0xe8cf8a);
    private static final Color RUBY_EMBER = new Color(0xff7a5a);
    /** The plain Aerie's foot: a dark disc round the spire's foot, so the pale crystal never melts into its base. */
    private static final Color AERIE_FOOT = new Color(0x0b1a2c);
    /** The foot's radius, a share of the body's. */
    private static final double AERIE_FOOT_SHARE = 0.64;

    private SeekerFoundation() {
    }

    // ---- Aerie ------------------------------------------------------------------------------------------------------

    /**
     * The plain Aerie: a crystal spire that narrows as it climbs, the tallest thing on the board; nothing rings it. Its
     * tip turns white and glows while a Release is ready, as Ruby's, Shade's and White's do.
     */
    static Build aerie(int tier, TowerPose pose) {
        Color tint = colour(TowerLook.SEEKER);
        Tones crystal = Tones.of(tint);
        Tones pale = Tones.of(crystal.highlight());
        Color lit = crystal.highlight();
        Build b = plinth(tier, tint, r -> ngon(0, 0, 12, r, 15));
        double r = b.bodyRadius;
        double z = b.top;
        boolean release = pose.has(TowerCue.RELEASE_READY);
        b.solid(ngon(0, 0, 6, r * 0.78, 30), z, 0.08, Tones.of(mix(tint, new Color(0x10202c), 0.5)));
        z += 0.08;
        b.flat(circ(0, 0, r * AERIE_FOOT_SHARE), z, AERIE_FOOT);
        if (tier >= 2) {
            int shards = tier == 3 ? 6 : 4;
            int mark = b.mark();
            for (int i = 0; i < shards; i++) {
                double a = (tier == 3 ? 0 : 45) + i * 360.0 / shards;
                b.solid(at(poly(-0.05, 0, 0, -0.026, 0.06, 0, 0, 0.026), a, r * 0.52), z, 0.20, pale);
            }
            b.around(mark);
        }
        double height = 1.00 + 0.40 * tier;
        double wide = 0.105 + 0.010 * tier;
        double[] share = {0.40, 0.30, 0.20, 0.10};
        double[] taper = {1.0, 0.80, 0.58, 0.34};
        for (int i = 0; i < share.length; i++) {
            Shape plan = tier == 3 && i == 0 ? star(0, 0, 6, 0.15, 0.095, 0) : ngon(0, 0, 6, wide * taper[i], 0);
            b.solid(plan, z, height * share[i], i == 3 ? pale : crystal);
            z += height * share[i];
        }
        b.flat(ngon(0, 0, 6, wide * 0.2, 30), z, release ? Color.WHITE : mix(lit, Color.WHITE, 0.55));
        if (release) {
            b.glow(0, 0, 0.26, z, alpha(lit, 0.8));
        }
        b.light(Life.BREATH, 0, 0, z, 0.15, lit);
        b.top = z;
        b.nest = z;
        return b;
    }

    // ---- Aerie: Ruby ------------------------------------------------------------------------------------------------

    /** One crystal of a cluster: a faceted prism that narrows once and leans {@code lean} out along {@code bearing}. */
    private static void crystalShard(Build b, double x, double y, double r, double z, double h, int sides, double turn,
                                     double bearing, double lean, Tones tones) {
        double dx = cos(bearing) * lean;
        double dy = sin(bearing) * lean;
        b.solid(ngon(x, y, sides, r, turn), z, h * 0.62, tones);
        b.solid(ngon(x + dx, y + dy, sides, r * 0.68, turn), z + h * 0.62, h * 0.26, tones);
        b.solid(ngon(x + dx * 1.6, y + dy * 1.6, sides, r * 0.34, turn), z + h * 0.88, h * 0.12,
                Tones.of(tones.highlight()));
    }

    /**
     * A geode broken open: a cluster of ruby crystals leaning out of dark rock round one great shard, an ember in the
     * crack under them. No ring and no spire: the cluster is the silhouette.
     */
    static Build ruby(int tier, TowerPose pose) {
        Color tint = colour(TowerLook.RUBY);
        Tones crystal = Tones.of(tint);
        Tones deep = Tones.of(mix(tint, new Color(0x3a0818), 0.45));
        Tones rose = Tones.of(mix(tint, new Color(0xffc0c8), 0.40));
        Tones rock = tones(0x3a2c34);
        Build b = plinth(tier, tint, r -> ngon(0, 0, 12, r, 15));
        double r = b.bodyRadius;
        double z = b.top;
        boolean release = pose.has(TowerCue.RELEASE_READY);
        b.solid(ngon(0, 0, 7, r * 0.86, 12), z, 0.07, rock);
        b.solid(ngon(0.01, 0, 7, r * 0.66, 40), z + 0.07, 0.05, Tones.of(rock.highlight()));
        z += 0.12;
        b.flat(ngon(0, 0, 7, r * 0.50, 12), z, mix(RUBY_EMBER, new Color(0x40101a), 0.45));
        b.glow(0, 0, r * 0.75, z, alpha(RUBY_EMBER, 0.55));
        double height = 0.80 + 0.34 * tier;
        double[] bearing = {205, 335, 95, 30, 150, 270};
        double[] far = {0.125, 0.135, 0.12, 0.15, 0.15, 0.11};
        double[] tall = {0.56, 0.44, 0.50, 0.30, 0.36, 0.40};
        double[] thick = {0.058, 0.05, 0.054, 0.042, 0.044, 0.046};
        int shards = 3 + tier;
        int mark = b.mark();
        for (int i = 0; i < shards; i++) {
            Tones t = i % 3 == 0 ? rose : i % 3 == 1 ? deep : crystal;
            crystalShard(b, cos(bearing[i]) * far[i], sin(bearing[i]) * far[i], thick[i], z, height * tall[i],
                    4 + i % 2, bearing[i] + 20, bearing[i], 0.022, t);
        }
        b.around(mark);
        double wide = 0.088 + 0.010 * tier;
        b.solid(ngon(0, -0.01, 6, wide, 15), z, height * 0.58, crystal);
        b.solid(ngon(0.008, -0.014, 6, wide * 0.74, 15), z + height * 0.58, height * 0.27, crystal);
        b.solid(ngon(0.014, -0.018, 4, wide * 0.42, 15), z + height * 0.85, height * 0.15, rose);
        z += height;
        b.flat(ngon(0.014, -0.018, 4, wide * 0.18, 15), z, release ? Color.WHITE : rose.highlight());
        if (release) {
            b.glow(0.014, -0.018, 0.26, z, alpha(rose.highlight(), 0.8));
        }
        b.light(Life.BREATH, 0.014, -0.018, z, 0.16, RUBY_EMBER);
        b.light(Life.GLINT, -0.03, -0.03, z - height * 0.3, 0.07, Color.WHITE);
        b.top = z;
        b.nest = z;
        return b;
    }

    // ---- Aerie: Shade -----------------------------------------------------------------------------------------------

    /**
     * A dark tower: four buttress fins at its foot, a shaft that steps in with spikes on every ledge, and two horns
     * at its top with nothing between them. Its only light is pale green: slits down its face, the tips of its spikes.
     */
    static Build shade(int tier, TowerPose pose) {
        Tones dark = new Tones(new Color(0x1c1e27), new Color(0x3d4150), new Color(0x8d98ac));
        Tones darker = new Tones(new Color(0x15161d), new Color(0x2c2f3b), new Color(0x6f7a8e));
        Build b = plinth(tier, SHADE_STONE, r -> ngon(0, 0, 12, r, 15));
        double r = b.bodyRadius;
        double z = b.top;
        boolean release = pose.has(TowerCue.RELEASE_READY);
        b.solid(star(0, 0, 4, r * 0.98, r * 0.50, 45), z, 0.12, darker);
        z += 0.12;
        if (tier >= 1) {
            b.solid(star(0, 0, 4, r * 0.74, r * 0.44, 0), z, 0.12, dark);
            z += 0.12;
        }
        if (tier == 3) {
            int mark = b.mark();
            for (int i = 0; i < 4; i++) {
                b.solid(at(ngon(0, 0, 3, 0.04, 0), 45 + i * 90, r * 0.80), b.top + 0.12, 0.26, darker);
                b.flat(at(circ(0, 0, 0.012), 45 + i * 90, r * 0.80), b.top + 0.38, SHADE_LIGHT);
            }
            b.around(mark);
        }
        double height = 0.68 + 0.30 * tier;
        double[] side = {0.21, 0.165, 0.125};
        double[] share = {0.46, 0.32, 0.22};
        double foot = z;
        for (int i = 0; i < 3; i++) {
            b.solid(box(0, 0, side[i], side[i]), z, height * share[i], dark);
            z += height * share[i];
            if (i < 2 && tier >= 2) {
                for (int k = 0; k < 4; k++) {
                    double a = 45 + k * 90;
                    b.solid(mv(ngon(0, 0, 3, 0.026, a), cos(a) * side[i] * 0.62, sin(a) * side[i] * 0.62), z, 0.09,
                            darker);
                }
            }
            double face = side[i] / 2;
            double from = z - height * share[i];
            b.line(open(0, face - LIFT * (from + height * share[i] * 0.30), 0,
                    face - LIFT * (from + height * share[i] * 0.72)), 0, SHADE_LIGHT, 0.014);
        }
        double horn = 0.20 + 0.04 * tier;
        for (int s = -1; s <= 1; s += 2) {
            b.solid(poly(s * 0.062, -0.036, s * 0.062, 0.036, s * 0.014, 0), z, horn * 0.6, dark);
            b.solid(poly(s * 0.060, -0.020, s * 0.060, 0.020, s * 0.034, 0), z + horn * 0.6, horn * 0.4, dark);
            b.flat(circ(s * 0.05, 0, 0.008), z + horn, SHADE_LIGHT);
        }
        b.flat(box(0, 0, 0.03, 0.05), z, release ? Color.WHITE : SHADE_LIGHT);
        if (release) {
            b.glow(0, 0, 0.26, z, alpha(SHADE_LIGHT, 0.8));
        }
        b.light(Life.BREATH, 0, 0, z, 0.14, SHADE_LIGHT);
        b.top = z + horn;
        b.nest = b.top;
        return b;
    }

    // ---- Aerie: the White tower -------------------------------------------------------------------------------------

    /**
     * A white tower: a round marble shaft over a ring of small turrets, a balcony, a silver-blue roof drawn to a gold
     * needle with a pennant. Pure and plain: no crystal, no spikes, one warm light under its roof.
     */
    static Build white(int tier, TowerPose pose) {
        Tones marble = new Tones(new Color(0x9aa3b6), WHITE_TOWER, Color.WHITE);
        Tones roof = Tones.of(WHITE_ROOF);
        Tones gold = Tones.of(WHITE_GOLD);
        Color window = new Color(0x4a5a80);
        Build b = plinth(tier, WHITE_TOWER, r -> ngon(0, 0, 12, r, 15));
        double r = b.bodyRadius;
        double z = b.top;
        boolean release = pose.has(TowerCue.RELEASE_READY);
        b.solid(circ(0, 0, r * 0.80), z, 0.08, marble);
        z += 0.08;
        if (tier >= 2) {
            int turrets = tier == 3 ? 6 : 3;
            int mark = b.mark();
            for (int i = 0; i < turrets; i++) {
                double a = (tier == 3 ? 0 : 30) + i * 360.0 / turrets;
                double x = cos(a) * r * 0.60;
                double y = sin(a) * r * 0.60;
                b.solid(circ(x, y, 0.042), z, 0.22, marble);
                b.solid(circ(x, y, 0.046), z + 0.22, 0.04, roof);
                b.solid(circ(x, y, 0.024), z + 0.26, 0.04, roof);
            }
            b.around(mark);
        }
        double height = 0.68 + 0.30 * tier;
        double wide = 0.098 + 0.006 * tier;
        double foot = z;
        b.solid(circ(0, 0, wide), z, height * 0.62, marble);
        z += height * 0.62;
        b.solid(circ(0, 0, wide + 0.022), z, 0.03, marble);
        b.line(circ(0, 0, wide + 0.022), z + 0.03, WHITE_GOLD, 0.010);
        z += 0.03;
        b.solid(circ(0, 0, wide * 0.80), z, height * 0.38, marble);
        z += height * 0.38;
        for (int i = 0; i < 3; i++) {
            double v = foot + height * (0.16 + 0.20 * i);
            b.line(open(0, wide - LIFT * v, 0, wide - LIFT * (v + 0.07)), 0, window, 0.016);
        }
        b.line(open(0, wide * 0.80 - LIFT * (z - height * 0.26), 0, wide * 0.80 - LIFT * (z - height * 0.10)), 0,
                release ? Color.WHITE : WHITE_LIGHT, 0.018);
        double eaves = z;
        double[] cone = {1.12, 0.84, 0.56, 0.30};
        for (double c : cone) {
            b.solid(circ(0, 0, wide * 0.80 * c), z, 0.065, roof);
            z += 0.065;
        }
        b.solid(circ(0, 0, 0.011), z, 0.12, gold);
        z += 0.12;
        if (tier >= 1) {
            b.flat(poly(0, -0.012, 0.085, 0.004, 0, 0.02), z - 0.02, tier == 3 ? WHITE_GOLD : WHITE_ROOF);
        }
        if (release) {
            b.glow(0, 0, 0.28, eaves, alpha(WHITE_LIGHT, 0.8));
        }
        b.light(Life.BREATH, 0, wide * 0.80, eaves - height * 0.18, 0.13, WHITE_LIGHT);
        b.light(Life.GLINT, 0, 0, z, 0.07, Color.WHITE);
        b.top = z;
        b.nest = z;
        return b;
    }
}
