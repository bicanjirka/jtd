package td.tower.scorcher;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.tower.TowerStats;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Yeti's Whiteout: a storm that grows over the spot it broke out on, its gusts cold pulses on everyone inside, and
 * at its end a roar that freezes everyone still in it, the longer the more gusts each took. Its gusts count toward no
 * Cold Snap, whose freeze would shorten the roar's; a tower that has it roars for longer instead.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class Whiteout implements LooseCaptive {

    static final float STORM_SECONDS = 3f;
    static final float FIRST_REACH_CELLS = 1f;
    static final float LAST_REACH_CELLS = 2f;
    /** What a gust deals, in the tower's Flames. */
    static final float GUST_FLAMES = 1f;
    static final float FREEZE_SECONDS_PER_GUST = 0.5f;
    static final float MOST_FREEZE_SECONDS = 2.5f;
    /** How much longer the roar freezes with Cold Snap. */
    static final float SNAP_MORE_SECONDS = 1f;

    private static final int STORM_TICKS = Math.round(STORM_SECONDS * TickRate.TICKS_PER_SECOND);

    private final FlameTouch touch;
    private final EnemyRegistry enemies;
    private final ScorcherSpec spec;
    private final TowerStats stats;
    private final int cellPixels;
    private final Vec2 at;
    /** How many gusts each enemy took; only looked up. */
    private final Map<EnemyMob, Integer> gusts = new IdentityHashMap<>();
    private int ticks;

    /** A storm over {@code at}, blowing with {@code spec} and {@code stats}. */
    Whiteout(FlameTouch touch, EnemyRegistry enemies, ScorcherSpec spec, TowerStats stats, int cellPixels, Vec2 at) {
        this.touch = touch;
        this.enemies = enemies;
        this.spec = spec;
        this.stats = stats;
        this.cellPixels = cellPixels;
        this.at = at;
    }

    @Override
    public boolean act() {
        this.ticks++;
        boolean over = this.ticks >= STORM_TICKS;
        boolean blows = FlameTouch.pulsesOn(this.ticks, over);
        List<EnemyMob> inside = InRangeTargetQuery.everyone(this.at, this.reachAfter(this.ticks)).matching(this.enemies);
        for (EnemyMob enemy : inside) {
            this.touch.singe(enemy, this.spec);
            if (blows) {
                this.touch.gust(enemy, GUST_FLAMES * this.stats.damage());
                this.gusts.merge(enemy, 1, Integer::sum);
            }
        }
        if (over) {
            this.roar(inside);
        }
        return over;
    }

    /** Freezes everyone in {@code inside} its gusts left alive. */
    private void roar(List<EnemyMob> inside) {
        float more = this.spec.followUp().snap().freezes() ? SNAP_MORE_SECONDS : 0f;
        for (EnemyMob enemy : inside) {
            if (enemy.validTarget()) {
                float seconds = Math.min(MOST_FREEZE_SECONDS, FREEZE_SECONDS_PER_GUST * this.gusts.get(enemy)) + more;
                this.touch.freeze(enemy, Math.round(seconds * TickRate.TICKS_PER_SECOND), this.spec, this.stats);
            }
        }
    }

    /** How far the storm reaches once it has blown {@code blown} ticks, in pixels. */
    private float reachAfter(int blown) {
        float grown = blown / (float) STORM_TICKS;
        return (FIRST_REACH_CELLS + (LAST_REACH_CELLS - FIRST_REACH_CELLS) * grown) * this.cellPixels;
    }

    @Override
    public LooseMark mark() {
        return new LooseMark.Storm(this.at, this.reachAfter(Math.max(0, this.ticks - 1)), this.reachAfter(this.ticks),
                this.ticks);
    }
}
