package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobAppearance;
import td.path.Vec2;
import td.ui.paint.Noise;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a boss has walked, marked to both sides of its path at even steps: each mark lies where it was made, whatever
 * the boss does after.
 *
 * @param past how far on from the mark the boss is, in steps
 * @param seed the mark's own number, the same for as long as it lies
 */
record BossWake(Vec2 at, float past, int seed) {

    /** The marks of a boss's last {@code steps} steps, {@code apart} pixels each and {@code aside} of its path; the oldest first. */
    static List<BossWake> of(BossFight fight, int steps, double apart, double aside) {
        DefinedEnemyMob mob = fight.mob();
        MobAppearance seen = mob.appearance();
        double walked = seen.walked(1.0);
        double stands = seen.walked(fight.into()) / apart;
        int first = (int) Math.floor(stands);
        List<BossWake> marks = new ArrayList<>();
        for (int number = Math.max(0, first - steps); number <= first; number++) {
            Vec2 here = seen.stoodBack(walked - number * apart);
            Vec2 ahead = seen.stoodBack(walked - number * apart - 1);
            for (int side = -1; side <= 1; side += 2) {
                int seed = number * 2 + (side + 1) / 2;
                double out = side * aside * (0.8 + 0.5 * Noise.of(seed));
                marks.add(new BossWake(new Vec2(here.x() - (ahead.y() - here.y()) * out, here.y() + (ahead.x() - here.x()) * out),
                        (float) (stands - number), seed));
            }
        }
        return marks;
    }

    /** How far on to the last of {@code steps} steps it is: 0 as it is made, 1 as it goes. */
    float gone(int steps) {
        return Math.min(1f, this.past / steps);
    }
}
