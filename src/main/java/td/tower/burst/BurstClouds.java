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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Stormcaller's Storm Clouds: each forms over the thickest crowd in reach and follows its enemy, in range or out of
 * it, striking the healthiest enemy under it at its pace until its time is over; when its enemy dies it moves to the
 * nearest enemy under it, or stays where it is. A cloud cast goes on while its tower is frozen. What is overhead is
 * fight state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BurstClouds {

    private static final TargetSelector BOLT_AIM = PreferringSelector.priority(new HighestHealthSelector());

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final TowerStatPublisher published;
    private final BurstLightning lightning;
    private List<Cloud> clouds = new ArrayList<>();

    BurstClouds(TowerSite site, TurnClock clock, EnemyRegistry enemies, TowerStatPublisher published,
                BurstLightning lightning) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.published = published;
        this.lightning = lightning;
    }

    /**
     * A cloud forms over the enemy in {@code inReach} with the most visible others within {@code radiusCells} of it, the
     * first such among equals; for {@code seconds} a bolt of {@code boltPoints} strikes every {@code paceSeconds}, its
     * first one pace after it forms; {@code marks} as a spell. Tells whether it found an enemy.
     */
    boolean form(List<EnemyMob> inReach, float boltPoints, float seconds, float paceSeconds, float radiusCells,
                 boolean marks) {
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
        if (thickest == null) {
            return false;
        }
        int now = this.clock.now();
        int pace = Math.max(1, Math.round(paceSeconds * TickRate.TICKS_PER_SECOND));
        this.clouds.add(new Cloud(thickest, radius, boltPoints, pace, marks, now,
                now + Math.round(seconds * TickRate.TICKS_PER_SECOND)));
        return true;
    }

    /** How many enemies other than {@code enemy} stand within {@code radius} of it where a tower may see them. */
    private int visibleAround(EnemyMob enemy, float radius) {
        // A hidden crowd counts for nothing, so where the cloud forms gives none away.
        return (int) InRangeTargetQuery.visible(enemy.position(), radius).matching(this.enemies).stream()
                .filter(other -> other != enemy)
                .count();
    }

    /** Each cloud follows its enemy, strikes when its pace comes round and is gone once its time is over. */
    void drift(BurstSpec spec) {
        if (this.clouds.isEmpty()) {
            return;
        }
        int now = this.clock.now();
        for (Cloud cloud : this.clouds) {
            this.follow(cloud);
            if (now >= cloud.nextBolt) {
                cloud.nextBolt += cloud.pace;
                this.strike(cloud, spec);
            }
        }
        this.clouds.removeIf(cloud -> now >= cloud.endsAt);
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

    /** The clouds overhead now. */
    List<StormCloud> overhead() {
        if (this.clouds.isEmpty()) {
            return List.of();
        }
        return this.clouds.stream()
                .map(cloud -> StormCloud.staying(cloud.at, cloud.radius, cloud.formedAt, cloud.endsAt).withOver(cloud.over))
                .toList();
    }

    /** A wave's end: no cloud overhead. */
    void endFight() {
        this.clouds = new ArrayList<>();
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

        private Cloud(EnemyMob over, float radius, float boltPoints, int pace, boolean marks, int formedAt,
                      int endsAt) {
            this.radius = radius;
            this.boltPoints = boltPoints;
            this.pace = pace;
            this.marks = marks;
            this.formedAt = formedAt;
            this.endsAt = endsAt;
            this.over = Optional.of(over);
            this.at = over.position();
            this.nextBolt = formedAt + pace;
        }
    }
}
