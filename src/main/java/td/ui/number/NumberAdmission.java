package td.ui.number;

import td.damage.DamageUnits;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Which hits earn a damage number, decided once, when the number would be born: nothing merges and nothing leaves
 * early, so this is the only place the density rule acts.
 */
final class NumberAdmission {

    private static final int REGION_ROW = 1024;
    // Indexed by crits-always and kills-first, so a frame sorts without building a comparator.
    private static final List<Comparator<Asking>> ORDERS = List.of(
            order(false, false), order(false, true), order(true, false), order(true, true));

    private NumberAdmission() {
    }

    /**
     * One hit asking for a number.
     *
     * @param hit      its place in the frame's batch
     * @param enemy    the id of the enemy it hit
     * @param region   the region it landed in
     * @param weight   how much it counts against the bar
     * @param critical whether it crit
     * @param kill     whether it killed
     * @param zero     whether its number would show 0
     */
    record Asking(int hit, long enemy, int region, float weight, boolean critical, boolean kill, boolean zero) {

        static Asking of(int hit, long enemy, int region, float weight) {
            return new Asking(hit, enemy, region, weight, false, false, false);
        }

        Asking asCritical() {
            return new Asking(this.hit, this.enemy, this.region, this.weight, true, this.kill, this.zero);
        }

        Asking asKill() {
            return new Asking(this.hit, this.enemy, this.region, this.weight, this.critical, true, this.zero);
        }

        Asking asZero() {
            return new Asking(this.hit, this.enemy, this.region, this.weight, this.critical, this.kill, true);
        }
    }

    /** How many numbers are in the air, as the admission counts them. Admitting adds to it. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    static final class Air {

        private long[] enemies = new long[16];
        private int[] onEnemies = new int[16];
        private int enemyCount;
        private int[] regions = new int[16];
        private int[] risingInRegions = new int[16];
        private int[] countersInRegions = new int[16];
        private int regionCount;
        private int rising;
        private int onBoard;

        /** Counts nothing in the air. */
        void clear() {
            this.enemyCount = 0;
            this.regionCount = 0;
            this.rising = 0;
            this.onBoard = 0;
        }

        /** One more rising number, over {@code enemy}, in {@code region}. */
        void rising(long enemy, int region) {
            int e = this.enemyIndex(enemy);
            this.onEnemies[e]++;
            // Found first: a new region may put longer arrays in place of these.
            int r = this.regionIndex(region);
            this.risingInRegions[r]++;
            this.rising++;
            this.onBoard++;
        }

        /** One more shown counter, in {@code region}. */
        void counter(int region) {
            int r = this.regionIndex(region);
            this.countersInRegions[r]++;
            this.onBoard++;
        }

        int onEnemy(long enemy) {
            for (int i = 0; i < this.enemyCount; i++) {
                if (this.enemies[i] == enemy) {
                    return this.onEnemies[i];
                }
            }
            return 0;
        }

        int inRegion(int region) {
            int i = this.findRegion(region);
            return i < 0 ? 0 : this.risingInRegions[i];
        }

        int countersIn(int region) {
            int i = this.findRegion(region);
            return i < 0 ? 0 : this.countersInRegions[i];
        }

        /** Every rising number. */
        int rising() {
            return this.rising;
        }

        /** Every number drawn, counters included. */
        int onBoard() {
            return this.onBoard;
        }

        int regionCount() {
            return this.regionCount;
        }

        int regionAt(int index) {
            return this.regions[index];
        }

        private int findRegion(int region) {
            for (int i = 0; i < this.regionCount; i++) {
                if (this.regions[i] == region) {
                    return i;
                }
            }
            return -1;
        }

        private int regionIndex(int region) {
            int found = this.findRegion(region);
            if (found >= 0) {
                return found;
            }
            if (this.regionCount == this.regions.length) {
                int grown = this.regions.length * 2;
                this.regions = Arrays.copyOf(this.regions, grown);
                this.risingInRegions = Arrays.copyOf(this.risingInRegions, grown);
                this.countersInRegions = Arrays.copyOf(this.countersInRegions, grown);
            }
            this.regions[this.regionCount] = region;
            this.risingInRegions[this.regionCount] = 0;
            this.countersInRegions[this.regionCount] = 0;
            return this.regionCount++;
        }

        private int enemyIndex(long enemy) {
            for (int i = 0; i < this.enemyCount; i++) {
                if (this.enemies[i] == enemy) {
                    return i;
                }
            }
            if (this.enemyCount == this.enemies.length) {
                int grown = this.enemies.length * 2;
                this.enemies = Arrays.copyOf(this.enemies, grown);
                this.onEnemies = Arrays.copyOf(this.onEnemies, grown);
            }
            this.enemies[this.enemyCount] = enemy;
            this.onEnemies[this.enemyCount] = 0;
            return this.enemyCount++;
        }
    }

    /** The region a number at {@code x, y} counts in: squares {@code regionCells} cells a side, one when that is off. */
    static int regionOf(float x, float y, int cellSize, float regionCells) {
        if (Float.isInfinite(regionCells)) {
            return 0;
        }
        float side = regionCells * cellSize;
        return (int) Math.floor(y / side) * REGION_ROW + (int) Math.floor(x / side);
    }

    /** How much a hit counts against the bar: its points, or its share of the target's max health in percent. */
    static float weight(int worthUnits, int absorbedUnits, int maxHealthPoints, boolean inPoints) {
        float points = DamageUnits.inPoints(worthUnits + absorbedUnits);
        return inPoints ? points : points * 100f / Math.max(1, maxHealthPoints);
    }

    /** Whom of {@code asking} Auto shows, in the order it admits them; {@code air} counts them as it goes. */
    static List<Asking> admitted(DamageNumberTuning tuning, List<Asking> asking, Air air, NumberPressure pressure,
            int ceiling) {
        boolean critsAlways = tuning.critsAlways();
        KillRule kills = tuning.kills();
        List<Asking> ordered = new ArrayList<>(asking);
        ordered.sort(ORDERS.get((critsAlways ? 2 : 0) + (kills != KillRule.AS_ANY_HIT ? 1 : 0)));
        float board = tuning.value(DamageNumberKnob.BOARD);
        float perEnemy = tuning.value(DamageNumberKnob.PER_ENEMY);
        float perRegion = tuning.value(DamageNumberKnob.PER_REGION);
        List<Asking> admitted = new ArrayList<>(ordered.size());
        for (Asking one : ordered) {
            if (air.onBoard() >= ceiling) {
                break;
            }
            boolean always = (one.critical() && critsAlways) || (one.kill() && kills == KillRule.ALWAYS);
            if (!always && !passes(one, air, pressure, tuning, board, perEnemy, perRegion, kills)) {
                continue;
            }
            admitted.add(one);
            air.rising(one.enemy(), one.region());
        }
        return admitted;
    }

    private static boolean passes(Asking one, Air air, NumberPressure pressure, DamageNumberTuning tuning, float board,
            float perEnemy, float perRegion, KillRule kills) {
        if (air.rising() >= board || air.onEnemy(one.enemy()) >= perEnemy || air.inRegion(one.region()) >= perRegion) {
            return false;
        }
        float bar = pressure.bar(one.region(), tuning);
        if (one.zero() && bar > 0f) {
            return false;
        }
        return (one.kill() && kills == KillRule.FIRST_UNDER_CAP) || one.weight() >= bar;
    }

    /** Whom All shows: in the order they landed, up to the ceiling. */
    static List<Asking> everyOneUpTo(int ceiling, List<Asking> asking, Air air) {
        List<Asking> admitted = new ArrayList<>(Math.min(asking.size(), ceiling));
        for (Asking one : asking) {
            if (air.onBoard() >= ceiling) {
                break;
            }
            admitted.add(one);
            air.rising(one.enemy(), one.region());
        }
        return admitted;
    }

    private static Comparator<Asking> order(boolean critsFirst, boolean killsFirst) {
        return Comparator.comparingInt((Asking one) -> rank(one, critsFirst, killsFirst))
                .thenComparing(Comparator.comparingDouble(Asking::weight).reversed());
    }

    private static int rank(Asking one, boolean critsFirst, boolean killsFirst) {
        if (one.critical() && critsFirst) {
            return 0;
        }
        if (one.kill() && killsFirst) {
            return 1;
        }
        return one.zero() ? 3 : 2;
    }
}
