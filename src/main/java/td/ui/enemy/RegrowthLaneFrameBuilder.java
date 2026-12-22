package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.Noise;
import td.ui.render.RegrowthLaneDraw;
import td.ui.render.RegrowthLaneDraw.Sprout;
import td.ui.render.RegrowthLaneDraw.State;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes the small tails that grow along the Regrowth's lane: first only behind it, then all the way back, then
 * ahead of it, at last to the exit. Once the boss falls they wither, from it outward.
 */
final class RegrowthLaneFrameBuilder {

    /** By phase: how far behind it and ahead of it the lane is grown over, in cells. */
    private static final double[] BEHIND = {7, 1000, 1000, 1000};
    private static final double[] AHEAD = {-0.6, -0.6, 5, 1000};
    /** By phase: how tall what grows there is, in cells. */
    private static final double[] TALL = {0.55, 0.65, 0.8, 0.95};
    /** What one of them is to that height: each a third taller than the one before. */
    private static final double[] SIZES = {0.6, 0.8, 1.07, 1.42};
    private static final double APART = 0.46;
    /** The share of their places where none came up. */
    private static final double BARE = 0.16;
    private static final double ASIDE = 0.4;
    private static final double LIT_CELLS = 1.2;
    private static final double WITHERS_OVER_CELLS = 3;
    private static final double WITHERS_AT_CELLS = 45;

    private final BossFight fight;
    private final List<RegrowthCord> cords;
    private final float cell;
    /** Where the boss stands along the lane, and how far from it the withering has come, below 0 for none. */
    private final double stands;
    private final double withered;

    private RegrowthLaneFrameBuilder(BossFight fight, List<RegrowthCord> cords, float gone) {
        this.fight = fight;
        this.cords = cords;
        this.cell = fight.mob().cellSize();
        this.stands = fight.mob().appearance().walked(fight.into());
        this.withered = gone <= 0f ? -1 : gone * WITHERS_AT_CELLS * this.cell;
    }

    /** The lane of the boss, {@code gone} of its way out, 0 to 1. */
    static RegrowthLaneDraw lane(BossFight fight, List<RegrowthCord> cords, float seconds, float gone) {
        RegrowthLaneFrameBuilder lane = new RegrowthLaneFrameBuilder(fight, cords, gone);
        return new RegrowthLaneDraw(lane.sprouts(), seconds);
    }

    private List<Sprout> sprouts() {
        DefinedEnemyMob mob = this.fight.mob();
        double end = mob.appearance().walked(1.0) + mob.distanceToExit();
        double from = this.stands - this.reached(BEHIND, this.stands);
        double to = this.stands + this.reached(AHEAD, end - this.stands);
        List<Sprout> sprouts = new ArrayList<>();
        double apart = APART * this.cell;
        for (int n = (int) Math.ceil(from / apart); n * apart < to; n++) {
            double off = Math.abs(n * apart - this.stands);
            double grown = Math.min(1, Math.min(n * apart - from, to - n * apart) / this.cell);
            double left = this.withered < 0 ? 1 : 1 - (this.withered - off) / (WITHERS_OVER_CELLS * this.cell);
            if (left > 0) {
                this.addPair(sprouts, n, n * apart, grown * Math.min(1, left));
            }
        }
        return sprouts;
    }

    /** How far it has grown over the lane, of {@code most}: surging out as the boss breaks into a phase. */
    private double reached(double[] cells, double most) {
        int phase = this.phase();
        double before = Math.min(most, cells[Math.max(0, phase - 1)] * this.cell);
        return before + (Math.min(most, cells[phase] * this.cell) - before) * (phase == 0 ? 1 : Easing.inOut(this.fight.turned()));
    }

    private void addPair(List<Sprout> sprouts, int n, double distance, double grown) {
        double walked = this.fight.mob().appearance().walked(1.0);
        Vec2 here = this.fight.mob().appearance().stoodBack(walked - distance);
        Vec2 on = this.fight.mob().appearance().stoodBack(walked - distance - 1);
        State state = this.state(distance);
        for (int side = -1; side <= 1; side += 2) {
            int seed = n * 2 + (side + 1) / 2;
            if (Noise.of(seed + 61) < BARE) {
                continue;
            }
            double out = side * this.cell * ASIDE * (0.75 + 0.55 * Noise.of(seed));
            double along = this.cell * APART * 0.7 * (Noise.of(seed + 47) - 0.5);
            double dx = here.y() - on.y();
            double dy = on.x() - here.x();
            boolean right = Math.abs(dx) > 0.3 ? dx * side > 0 : n % 2 == 0;
            sprouts.add(new Sprout((float) (here.x() + dx * out + dy * along), (float) (here.y() + dy * out - dx * along),
                    (float) (grown * TALL[this.phase()] * SIZES[(int) (Noise.of(seed + 9) * SIZES.length)]), right, seed, state));
        }
    }

    private int phase() {
        return Math.min(TALL.length - 1, this.fight.mob().appearance().phase().shown());
    }

    private State state(double distance) {
        double off = Math.abs(distance - this.stands);
        double near = LIT_CELLS * this.cell;
        if (this.withered > off) {
            return State.DRY;
        }
        return off < near || this.withered > off - near || this.anyRunsPast(distance, near) ? State.LIT : State.GROWING;
    }

    private boolean anyRunsPast(double distance, double near) {
        for (RegrowthCord cord : this.cords) {
            if (cord.runsPast(distance, near)) {
                return true;
            }
        }
        return false;
    }
}
