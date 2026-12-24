package td.tower.scorcher;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.tower.TowerStats;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.NearestSelector;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Optional;
import java.util.Set;

/**
 * The Daemon's Soul Hunt: it rides one enemy and pours into it alone. When that prey is killed, whoever killed it,
 * the Daemon eats its soul, burns hotter and leaps to the nearest enemy; where it lands, terror Dazes. It is over once a
 * prey outlives its stay or ends its walk unkilled, nobody is near enough to leap to, or the whole hunt has lasted its
 * longest, which stops a hunt through a swarm.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SoulHunt implements LooseCaptive {

    /** The longest it stays on one prey, and the longest a whole hunt lasts. */
    static final float STAY_SECONDS = 4f;
    static final float LONGEST_SECONDS = 10f;
    /** It pours this many times the tower's Flame, and this much more of that for each soul, up to a most. */
    static final float HEAT = 4f;
    static final float MORE_PER_SOUL = 0.25f;
    static final float MOST_MORE = 1f;
    static final float LEAP_CELLS = 3f;
    static final float TERROR_CELLS = 1f;
    static final float TERROR_SECONDS = 1f;

    private static final int STAY_TICKS = Math.round(STAY_SECONDS * TickRate.TICKS_PER_SECOND);
    private static final int LONGEST_TICKS = Math.round(LONGEST_SECONDS * TickRate.TICKS_PER_SECOND);
    private static final int TERROR_TICKS = Math.round(TERROR_SECONDS * TickRate.TICKS_PER_SECOND);
    private static final int MOST_SOULS = Math.round(MOST_MORE / MORE_PER_SOUL);

    private final FlameTouch touch;
    private final EnemyRegistry enemies;
    private final ScorcherSpec spec;
    private final TowerStats stats;
    private final int cellPixels;
    /** Whom its terror has Dazed: each enemy once a hunt. Membership only. */
    private final Set<EnemyMob> terrified = Collections.newSetFromMap(new IdentityHashMap<>());
    private EnemyMob prey;
    private Vec2 leaptFrom;
    private Vec2 from;
    private Vec2 at;
    private int landedTicks;
    private int ticks;
    private int souls;

    /** The Daemon lands on {@code first}, pouring with {@code spec} and {@code stats} until the hunt is over. */
    SoulHunt(FlameTouch touch, EnemyRegistry enemies, ScorcherSpec spec, TowerStats stats, int cellPixels,
             EnemyMob first) {
        this.touch = touch;
        this.enemies = enemies;
        this.spec = spec;
        this.stats = stats;
        this.cellPixels = cellPixels;
        this.at = first.position();
        this.landOn(first);
    }

    private void landOn(EnemyMob next) {
        this.prey = next;
        this.leaptFrom = this.at;
        this.at = next.position();
        this.from = this.at;
        this.landedTicks = 0;
        for (EnemyMob near : InRangeTargetQuery.everyone(this.at, TERROR_CELLS * this.cellPixels)
                .matching(this.enemies)) {
            if (this.terrified.add(near)) {
                this.touch.daze(near, TERROR_TICKS);
            }
        }
    }

    @Override
    public boolean act() {
        this.ticks++;
        if (this.prey.isDead() && !this.leaps()) {
            return true;
        }
        this.landedTicks++;
        this.from = this.at;
        this.at = this.prey.position();
        // A prey that is away for a moment is ridden on, but nothing reaches it.
        if (this.prey.validTarget()) {
            float heat = HEAT * (1f + MORE_PER_SOUL * this.souls);
            this.touch.on(this.prey, heat * this.stats.damage() / TickRate.TICKS_PER_SECOND, this.spec,
                    FlameTouch.checksHeatOn(this.ticks));
        }
        return this.landedTicks >= STAY_TICKS || this.ticks >= LONGEST_TICKS;
    }

    /** Its prey's walk is over: killed, its soul is eaten and the Daemon lands on the nearest enemy; whether it did. */
    private boolean leaps() {
        if (!this.prey.wasKilled()) {
            return false;
        }
        this.souls = Math.min(MOST_SOULS, this.souls + 1);
        Optional<EnemyMob> next = nearestTo(this.prey.position(), this.enemies, this.cellPixels);
        next.ifPresent(this::landOn);
        return next.isPresent();
    }

    /** The nearest of {@code enemies} a Daemon at {@code spot} is near enough to land on. */
    static Optional<EnemyMob> nearestTo(Vec2 spot, EnemyRegistry enemies, int cellPixels) {
        return new NearestSelector(spot.x(), spot.y()).selectFrom(
                InRangeTargetQuery.everyone(spot, LEAP_CELLS * cellPixels).matching(enemies));
    }

    @Override
    public LooseMark mark() {
        return LooseMark.Hunt.of(this.from, this.at,
                new LooseMark.Landing(this.leaptFrom, this.landedTicks, TERROR_CELLS * this.cellPixels), this.souls).withTicks(this.ticks);
    }
}
