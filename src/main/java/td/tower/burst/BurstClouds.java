package td.tower.burst;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.TurnClock;
import td.tower.targeting.HighestHealthSelector;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.NearestSelector;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.TargetSelector;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.List;
import java.util.Optional;

/**
 * The Stormcaller's Storm Cloud: it forms where it is cast and follows the enemy it takes there, in range or out of
 * it, striking the healthiest enemy under it at its pace until its time is over; when its enemy dies it moves to the
 * nearest enemy under it, or stays where it is. A tower has one cloud at a time, so the Sparks a cloud's bolts win back
 * never pay for a second one beside it. A cloud cast goes on while its tower is frozen. What is overhead is fight
 * state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BurstClouds {

    private static final TargetSelector BOLT_AIM = PreferringSelector.priority(new HighestHealthSelector());

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final TowerStatPublisher published;
    private final BurstLightning lightning;
    private Optional<Cloud> cloud = Optional.empty();

    BurstClouds(TowerSite site, TurnClock clock, EnemyRegistry enemies, TowerStatPublisher published,
                BurstLightning lightning) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.published = published;
        this.lightning = lightning;
    }

    /** How many board pixels a cell is. */
    float cellPixels() {
        return this.site.cellPixels();
    }

    /** Whether a cloud stands now: while one does, none other forms. */
    boolean standing() {
        return this.cloud.isPresent();
    }

    /**
     * The enemy in {@code inReach} with the most visible others within {@code radiusCells} of it, the first such among
     * equals: where the tower's own aim forms a cloud.
     */
    Optional<EnemyMob> thickest(List<EnemyMob> inReach, float radiusCells) {
        float radius = radiusCells * this.site.cellPixels();
        EnemyMob thickest = null;
        int most = -1;
        for (EnemyMob enemy : inReach) {
            int others = visibleAround(enemy, radius);
            if (others > most) {
                most = others;
                thickest = enemy;
            }
        }
        return Optional.ofNullable(thickest);
    }

    /** The visible enemy nearest {@code at} within {@code snapCells} of it, which a cloud cast there takes. */
    Optional<EnemyMob> takenAt(Vec2 at, float snapCells) {
        return new NearestSelector(at.x(), at.y()).selectFrom(
                InRangeTargetQuery.visible(at, snapCells * this.site.cellPixels()).matching(this.enemies));
    }

    /**
     * A cloud forms at {@code at}, following {@code over} if anyone, as {@code spell} makes it, {@code marks} as a
     * spell; for its time a bolt strikes at its pace, the first one pace after it forms. Tells where it hangs as it
     * forms: none does while one stands.
     */
    Optional<Vec2> formAt(Vec2 at, Optional<EnemyMob> over, BurstSpell.Cloud spell, boolean marks) {
        if (this.cloud.isPresent()) {
            return Optional.empty();
        }
        int now = this.clock.now();
        int pace = Math.max(1, Math.round(spell.paceSeconds() * TickRate.TICKS_PER_SECOND));
        Cloud formed = new Cloud(at, over, spell.radiusCells() * this.site.cellPixels(), spell.boltPoints(),
                pace, marks, now, now + Math.round(spell.seconds() * TickRate.TICKS_PER_SECOND));
        this.cloud = Optional.of(formed);
        return Optional.of(formed.at);
    }

    /** How many enemies other than {@code enemy} stand within {@code radius} of it where a tower may see them. */
    private int visibleAround(EnemyMob enemy, float radius) {
        // A hidden crowd counts for nothing, so where the cloud forms gives none away.
        return (int) InRangeTargetQuery.visible(enemy.position(), radius).matching(this.enemies).stream()
                .filter(other -> other != enemy)
                .count();
    }

    /** The cloud follows its enemy, strikes when its pace comes round and is gone once its time is over. */
    void drift(BurstSpec spec) {
        this.cloud.ifPresent(overhead -> this.drift(overhead, spec));
    }

    private void drift(Cloud overhead, BurstSpec spec) {
        int now = this.clock.now();
        this.follow(overhead);
        if (now >= overhead.nextBolt) {
            overhead.nextBolt += overhead.pace;
            this.strike(overhead, spec);
        }
        if (now >= overhead.endsAt) {
            this.cloud = Optional.empty();
        }
    }

    /** {@code cloud} moves with its enemy; when that enemy is gone it takes the nearest enemy under it, or stays. */
    private void follow(Cloud cloud) {
        if (cloud.over.isEmpty()) {
            return;
        }
        EnemyMob over = cloud.over.get();
        if (!over.isDead()) {
            cloud.at = over.position();
            return;
        }
        cloud.over = new NearestSelector(cloud.at.x(), cloud.at.y()).selectFrom(
                InRangeTargetQuery.visible(cloud.at, cloud.radius).matching(this.enemies));
        cloud.over.ifPresent(next -> cloud.at = next.position());
    }

    /** The healthiest enemy under {@code cloud} it may aim at takes its bolt, if there is one. */
    private void strike(Cloud cloud, BurstSpec spec) {
        BOLT_AIM.selectFrom(InRangeTargetQuery.visible(cloud.at, cloud.radius).matching(this.enemies))
                .ifPresent(enemy -> this.lightning.cloudBolt(enemy, cloud.at, cloud.boltPoints,
                        this.published.stats(), cloud.marks, spec));
    }

    /** The cloud overhead now, if one is: none or one. */
    List<StormCloud> overhead() {
        return this.cloud
                .map(overhead -> List.of(StormCloud.staying(overhead.at, overhead.radius, overhead.formedAt,
                        overhead.endsAt).withOver(overhead.over)))
                .orElse(List.of());
    }

    /** A wave's end: no cloud overhead. */
    void endFight() {
        this.cloud = Optional.empty();
    }

    /** One cloud overhead, where it hangs, whom it follows and when it strikes next. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class Cloud {
        private final float radius;
        private final float boltPoints;
        private final int pace;
        private final boolean marks;
        private final int formedAt;
        private final int endsAt;
        private Optional<EnemyMob> over;
        private Vec2 at;
        private int nextBolt;

        private Cloud(Vec2 at, Optional<EnemyMob> over, float radius, float boltPoints, int pace, boolean marks,
                      int formedAt, int endsAt) {
            this.radius = radius;
            this.boltPoints = boltPoints;
            this.pace = pace;
            this.marks = marks;
            this.formedAt = formedAt;
            this.endsAt = endsAt;
            this.over = over;
            this.at = over.map(EnemyMob::position).orElse(at);
            this.nextBolt = formedAt + pace;
        }
    }
}
