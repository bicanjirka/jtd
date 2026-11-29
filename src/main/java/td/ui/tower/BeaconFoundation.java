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
import static td.ui.tower.TowerFoundations.circ;
import static td.ui.tower.TowerFoundations.colour;
import static td.ui.tower.TowerFoundations.cos;
import static td.ui.tower.TowerFoundations.mix;
import static td.ui.tower.TowerFoundations.ngon;
import static td.ui.tower.TowerFoundations.open;
import static td.ui.tower.TowerFoundations.plinth;
import static td.ui.tower.TowerFoundations.poly;
import static td.ui.tower.TowerFoundations.sin;
import static td.ui.tower.TowerFoundations.stone;

/** The Beacon's foundation: a post with a lantern that rises to a lighthouse. */
final class BeaconFoundation {

    private static final Color LANTERN_LIGHT = new Color(0xffe9a8);
    private static final Color DAYLIGHT = new Color(0xfffdf0);

    private BeaconFoundation() {
    }

    /** A post with a lantern, rising to a lighthouse with eight panes; a pane takes the colour of a look it is lit by. */
    static Build beacon(int tier, TowerPose pose) {
        Color beacon = colour(TowerLook.BEACON);
        Tones gold = Tones.of(beacon);
        Tones stone = stone(beacon);
        boolean day = pose.has(TowerCue.DAYLIGHT);
        Color light = day ? DAYLIGHT : LANTERN_LIGHT;
        Build b = plinth(tier, beacon, r -> ngon(0, 0, 8, r, 22.5));
        double r = b.bodyRadius;
        double z = b.top;
        double post = tier >= 2 ? r * 0.8 : 0.14;
        double height = 0.22 + 0.13 * tier;
        b.solid(circ(0, 0, post), z, height, tier >= 2 ? Tones.of(stone.highlight()) : stone);
        z += height;
        if (tier == 3) {
            b.solid(circ(0, 0, post * 1.12), z, 0.03, stone);
            z += 0.03;
            for (int i = 0; i < 8; i++) {
                b.flat(at(circ(0, 0, 0.014), i * 45, post), z, gold.highlight());
            }
        }
        b.glow(0, 0, tier == 0 ? 0.25 : 0.30, z, alpha(light, day ? 0.75 : 0.5));
        if (tier == 0) {
            b.solid(ngon(0, 0, 4, 0.105, 0), z, 0.08, gold);
            b.flat(ngon(0, 0, 4, 0.06, 0), z + 0.08, light);
            b.light(Life.BREATH, 0, 0, z + 0.08, 0.2, light);
        } else {
            double pane = tier == 1 ? 0.125 : 0.14;
            b.solid(ngon(0, 0, 8, pane + 0.012, 22.5), z, 0.06, gold);
            z += 0.06;
            for (int i = 0; i < 8; i++) {
                double a0 = 22.5 + i * 45;
                double a1 = a0 + 45;
                Color glass = pose.panes().isEmpty() ? (i % 2 == 0 ? light : mix(light, beacon, 0.35))
                        : colour(pose.panes().get(i % pose.panes().size()));
                b.flat(poly(cos(a0) * pane, sin(a0) * pane, cos(a1) * pane, sin(a1) * pane,
                        cos(a1) * 0.05, sin(a1) * 0.05, cos(a0) * 0.05, sin(a0) * 0.05), z, glass);
                b.line(open(cos(a0) * pane, sin(a0) * pane, cos(a0) * 0.05, sin(a0) * 0.05), z, gold.shade(), 0.01);
            }
            b.solid(ngon(0, 0, 4, 0.075, 0), z, 0.05, gold);
            if (tier == 3) {
                b.flat(circ(0, 0, 0.018), z + 0.05, Color.WHITE);
            }
            b.light(Life.SWEEP, 0, 0, z, pane * 3.4, light);
        }
        b.top = z;
        return b;
    }
}
