package td.enemy;

import td.damage.DamageType;
import td.damage.Delivery;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every hit that landed since it was last drained, kept only while someone watches it. Periodic damage is summed
 * per enemy rather than kept per landing, since it lands every tick from every source. It has one consumer: the one
 * that watches it drains it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class HitFeed {

    /** The most hits it keeps between drains, and the most enemies it sums periodic damage for. */
    public static final int MOST_HITS = 512;

    private final List<LandedHit> hits = new ArrayList<>();
    private final Map<DefinedEnemyMob, PeriodicSum> periodic = new LinkedHashMap<>();
    private boolean watched;
    private int missed;
    private int generation;

    void landed(DefinedEnemyMob target, HitResult result, Delivery delivery, boolean killed) {
        if (!this.watched) {
            return;
        }
        // A lethal hit is shown as itself, never summed into damage over time.
        if (delivery == Delivery.HIT || result.lethal()) {
            if (this.hits.size() < MOST_HITS) {
                this.hits.add(new LandedHit(target, result, killed));
            } else {
                this.missed++;
            }
            return;
        }
        if (!this.periodic.containsKey(target)) {
            if (this.periodic.size() >= MOST_HITS) {
                this.missed++;
                return;
            }
            this.periodic.put(target, new PeriodicSum());
        }
        this.periodic.get(target).add(result, killed);
    }

    /** Starts keeping what lands. */
    public void watch() {
        this.watched = true;
    }

    /** Stops keeping what lands, and forgets what it kept. */
    public void unwatch() {
        this.watched = false;
        this.empty();
    }

    /** What landed since the last drain, which it then forgets. */
    public LandedDamage drain() {
        if (this.hits.isEmpty() && this.periodic.isEmpty() && this.missed == 0) {
            return LandedDamage.none();
        }
        List<PeriodicLanding> sums = new ArrayList<>(this.periodic.size());
        for (Map.Entry<DefinedEnemyMob, PeriodicSum> entry : this.periodic.entrySet()) {
            PeriodicSum sum = entry.getValue();
            sums.add(new PeriodicLanding(entry.getKey(), sum.physical, sum.magic, sum.killed));
        }
        LandedDamage landed = new LandedDamage(this.hits, sums, this.missed);
        this.empty();
        return landed;
    }

    /** Forgets what it kept, for a level that is gone, and goes on watching if it was; {@link #generation()} moves on. */
    public void clear() {
        this.empty();
        this.generation++;
    }

    /** Which level's hits it holds: it changes whenever it is cleared. */
    public int generation() {
        return this.generation;
    }

    private void empty() {
        this.hits.clear();
        this.periodic.clear();
        this.missed = 0;
    }

    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class PeriodicSum {

        private int physical;
        private int magic;
        private boolean killed;

        void add(HitResult result, boolean killing) {
            if (result.landed().type() == DamageType.PHYSICAL) {
                this.physical += result.worth();
            } else {
                this.magic += result.worth();
            }
            this.killed |= killing;
        }
    }
}
