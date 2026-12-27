package td.ui.number;

import td.damage.DamageType;
import td.enemy.DefinedEnemyMob;
import td.enemy.HitFeed;
import td.enemy.HitResult;
import td.enemy.LandedDamage;
import td.enemy.LandedHit;
import td.enemy.PeriodicLanding;
import td.ui.enemy.EnemyExtents;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.number.NumberAdmission.Asking;
import td.ui.paint.Easing;
import td.ui.render.DamageNumberDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.NumberSize;
import td.ui.render.NumberTint;
import td.ui.render.PlacedDraw;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/**
 * The damage numbers in the air and the counters of damage over time, kept by the frame build from frame to frame on
 * the wall clock (ADR 0040). Each frame it takes what landed since the last, decides at birth which hits earn a
 * number, ages what is in the air and describes it. A hit's number is independent of its enemy once born; a counter
 * follows its enemy until it leaves.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class DamageNumbers {

    /** The most numbers drawn at once, counters included, in every mode: what the signals' paint share holds. */
    public static final int MOST_ON_SCREEN = 80;

    private static final float RISE_CELLS = 0.6f;
    private static final float FADE_FROM = 0.6f;
    private static final double SIDE_SECONDS = 0.3;
    private static final float COUNTER_BELOW_CELLS = 0.3f;
    // A counter grows after it is shown, so it asks for the room it will soon fill.
    private static final int COUNTER_ROOM = 100;
    private static final float COUNTER_GAP_CELLS = 0.06f;

    private final HitFeed feed;
    private final NumberPressure pressure = new NumberPressure();
    private final NumberAdmission.Air air = new NumberAdmission.Air();
    private final List<RisingNumber> rising = new ArrayList<>();
    private final Map<DefinedEnemyMob, Counter> counters = new LinkedHashMap<>();

    private volatile DamageNumberMode mode = DamageNumberMode.OFF;
    private volatile DamageNumberTuning tuning = DamageNumberTuning.defaults();
    private boolean watching;
    private int generation;
    private double last;
    private int onScreen;
    private float[] taken = new float[4 * 16];

    public DamageNumbers(HitFeed feed) {
        this.feed = feed;
    }

    /** Set from the EDT; the next frame built follows it. */
    public void setMode(DamageNumberMode mode) {
        this.mode = mode;
    }

    /** Set from the EDT; the next frame built follows it. */
    public void setTuning(DamageNumberTuning tuning) {
        this.tuning = tuning;
    }

    /** How many numbers the last frame showed, counters included. */
    public int onScreen() {
        return this.onScreen;
    }

    /** {@link #next}'s numbers, each placed in the board's paint order by where it stands. */
    public List<PlacedDraw> placed(int cellSize, double interpolationAlpha, double nowSeconds) {
        List<DamageNumberDraw> numbers = this.next(cellSize, interpolationAlpha, nowSeconds);
        if (numbers.isEmpty()) {
            return List.of();
        }
        List<PlacedDraw> placed = new ArrayList<>(numbers.size());
        for (DamageNumberDraw number : numbers) {
            placed.add(PlacedDraw.of(number, number.y()));
        }
        return placed;
    }

    /**
     * Ages what is in the air to {@code nowSeconds}, takes what landed since the last frame, and describes it.
     *
     * @param cellSize           the board's cell, in board pixels
     * @param interpolationAlpha where the enemies stand between the last two ticks
     * @param nowSeconds         the wall clock
     */
    public List<DamageNumberDraw> next(int cellSize, double interpolationAlpha, double nowSeconds) {
        DamageNumberMode shownMode = this.mode;
        DamageNumberTuning knobs = this.tuning;
        if (shownMode == DamageNumberMode.OFF) {
            if (this.watching) {
                this.feed.unwatch();
                this.watching = false;
                this.forget();
            }
            this.onScreen = 0;
            return List.of();
        }
        if (!this.watching) {
            this.feed.watch();
            this.watching = true;
            this.forget();
            this.generation = this.feed.generation();
        }
        if (this.feed.generation() != this.generation) {
            this.forget();
            this.generation = this.feed.generation();
        }
        // A frame built for an earlier moment than the last ages nothing, so the clock never runs back.
        double elapsed = Math.max(0, nowSeconds - this.last);
        this.last = Math.max(this.last, nowSeconds);

        this.age(elapsed);
        LandedDamage landed = this.feed.drain();
        this.count(landed, knobs, cellSize);
        this.fillAir(knobs, cellSize);
        this.pressure.step(this.air, knobs, elapsed);
        this.showCounters(shownMode, knobs, cellSize, interpolationAlpha);
        this.bear(shownMode, knobs, landed, cellSize, interpolationAlpha);
        List<DamageNumberDraw> draws = this.describe(knobs, cellSize, interpolationAlpha, elapsed);
        this.onScreen = draws.size();
        return draws;
    }

    private void forget() {
        this.rising.clear();
        this.counters.clear();
        this.pressure.clear();
    }

    private void age(double elapsed) {
        Iterator<RisingNumber> numbers = this.rising.iterator();
        while (numbers.hasNext()) {
            RisingNumber number = numbers.next();
            number.age += (float) elapsed;
            if (number.age >= number.life) {
                numbers.remove();
            }
        }
    }

    /** Adds what ticked to each enemy's counter, and lets the counters whose damage stopped leave. */
    private void count(LandedDamage landed, DamageNumberTuning knobs, int cellSize) {
        for (PeriodicLanding periodic : landed.periodic()) {
            Counter counter = this.counters.computeIfAbsent(periodic.target(), Counter::new);
            counter.physical += periodic.physical();
            counter.magic += periodic.magic();
            counter.lastLanded = this.last;
        }
        float gap = knobs.value(DamageNumberKnob.GAP_SECONDS);
        float life = knobs.value(DamageNumberKnob.LIFE_SECONDS);
        Iterator<Counter> all = this.counters.values().iterator();
        while (all.hasNext()) {
            Counter counter = all.next();
            if (counter.mob.isDead() || this.last - counter.lastLanded > gap) {
                if (counter.shown) {
                    this.rising.add(new RisingNumber(counter.value(), false, counter.tint(), NumberSize.REGULAR, counter.x,
                            counter.y, counter.alpha, life, counter.mob.id(),
                            NumberAdmission.regionOf(counter.x, counter.y, cellSize,
                                    knobs.value(DamageNumberKnob.REGION_CELLS))));
                }
                all.remove();
            }
        }
    }

    private void fillAir(DamageNumberTuning knobs, int cellSize) {
        this.air.clear();
        for (RisingNumber number : this.rising) {
            this.air.rising(number.enemy, number.region);
        }
        for (Counter counter : this.counters.values()) {
            if (counter.shown) {
                this.air.counter(counter.regionIn(cellSize, knobs));
            }
        }
    }

    /** Shows the counters not yet shown: All every one, Auto those with room in the region and beside the others, the largest first. */
    private void showCounters(DamageNumberMode shownMode, DamageNumberTuning knobs, int cellSize, double interpolationAlpha) {
        List<Counter> unseen = new ArrayList<>(0);
        for (Counter counter : this.counters.values()) {
            if (!counter.shown) {
                unseen.add(counter);
            }
        }
        if (unseen.isEmpty()) {
            return;
        }
        unseen.sort(Counter.LARGEST_FIRST);
        float perRegion = knobs.value(DamageNumberKnob.COUNTERS_PER_REGION);
        float height = knobs.value(DamageNumberKnob.SIZE_PERCENT) / 100f * cellSize;
        float apart = knobs.value(DamageNumberKnob.APART) * height;
        int takenCount = this.markCounters(height);
        for (Counter counter : unseen) {
            if (this.air.onBoard() >= MOST_ON_SCREEN) {
                return;
            }
            int region = counter.regionIn(cellSize, knobs);
            if (shownMode == DamageNumberMode.ALL) {
                counter.shown = true;
                this.air.counter(region);
            } else if (counter.value() > 0 && this.air.countersIn(region) < perRegion) {
                counter.place(EnemyFrameBuilder.bodyOf(counter.mob, interpolationAlpha), cellSize, height, 0);
                float width = counter.room(height);
                if (NumberSlots.isClear(counter.x, counter.y, width, height, apart, this.taken, takenCount)) {
                    counter.shown = true;
                    this.air.counter(region);
                    takenCount = this.take(takenCount, counter.x, counter.y, width, height);
                }
            }
        }
    }

    /** Fills {@link #taken} with where every shown counter was drawn last; returns how many. */
    private int markCounters(float height) {
        int count = 0;
        for (Counter counter : this.counters.values()) {
            if (counter.shown) {
                count = this.take(count, counter.x, counter.y, counter.room(height), height);
            }
        }
        return count;
    }

    /** Gives a number to each hit the mode admits, where it is clear of the numbers already rising. */
    private void bear(DamageNumberMode shownMode, DamageNumberTuning knobs, LandedDamage landed, int cellSize,
            double interpolationAlpha) {
        List<LandedHit> hits = landed.hits();
        if (hits.isEmpty()) {
            return;
        }
        boolean inPoints = knobs.measuredInPoints();
        float regionCells = knobs.value(DamageNumberKnob.REGION_CELLS);
        List<Asking> asking = new ArrayList<>(hits.size());
        for (int i = 0; i < hits.size(); i++) {
            LandedHit hit = hits.get(i);
            HitResult result = hit.result();
            DefinedEnemyMob target = hit.target();
            Asking one = Asking.of(i, target.id(),
                    NumberAdmission.regionOf((float) target.getX(), (float) target.getY(), cellSize, regionCells),
                    NumberAdmission.weight(result.worth(), result.absorbed(), target.getMaxHealthPoints(), inPoints));
            if (result.critical()) {
                one = one.asCritical();
            }
            if (hit.killed()) {
                one = one.asKill();
            }
            if (DamageFigures.of(result.worth(), result.absorbed()).isZero()) {
                one = one.asZero();
            }
            asking.add(one);
        }
        List<Asking> admitted = shownMode == DamageNumberMode.ALL
                ? NumberAdmission.everyOneUpTo(MOST_ON_SCREEN, asking, this.air)
                : NumberAdmission.admitted(knobs, asking, this.air, this.pressure, MOST_ON_SCREEN);
        if (admitted.isEmpty()) {
            return;
        }
        float regular = knobs.value(DamageNumberKnob.SIZE_PERCENT) / 100f * cellSize;
        float life = knobs.value(DamageNumberKnob.LIFE_SECONDS);
        float apart = knobs.value(DamageNumberKnob.APART) * regular;
        int takenCount = this.markTaken(cellSize, regular);
        for (Asking one : admitted) {
            LandedHit hit = hits.get(one.hit());
            HitResult result = hit.result();
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(hit.target(), interpolationAlpha);
            float top = body.y() - body.scale() * EnemyExtents.of(body.look(), body.rank()).above();
            float alpha = Math.max(1f - body.cloakProgress(), EnemyBodyDraw.HIDDEN_SIGN_ALPHA);
            DamageFigures.Shown shown = DamageFigures.of(result.worth(), result.absorbed());
            OptionalInt worth = shown.worth();
            boolean lethal = hit.killed() && result.lethal();
            NumberTint tint = result.landed().type() == DamageType.MAGIC ? NumberTint.MAGIC : NumberTint.PHYSICAL;
            if (lethal) {
                takenCount = this.born(0, true, tint, NumberSize.LARGE, body.x(), top, regular, apart, alpha, life, one,
                        takenCount);
            } else if (worth.isPresent()) {
                NumberSize size = result.critical() ? NumberSize.LARGE : NumberSize.REGULAR;
                takenCount = this.born(worth.getAsInt(), false, tint, size, body.x(), top, regular, apart, alpha, life, one,
                        takenCount);
            }
            OptionalInt shield = shown.shield();
            if (shield.isPresent()) {
                boolean counted = !lethal && worth.isEmpty();
                if (!counted && this.air.onBoard() >= MOST_ON_SCREEN) {
                    continue;
                }
                if (!counted) {
                    this.air.rising(one.enemy(), one.region());
                }
                takenCount = this.born(shield.getAsInt(), false, NumberTint.SHIELD, NumberSize.SMALL, body.x(), top,
                        regular, apart, alpha, life, one, takenCount);
            }
        }
    }

    private int born(int value, boolean lethal, NumberTint tint, NumberSize size, float x, float top, float regular,
            float apart, float alpha, float life, Asking one, int takenCount) {
        float height = regular * size.scale();
        float width = DamageNumberDraw.width(value, lethal, height);
        float y = top - height / 2;
        float placed = NumberSlots.clearOf(x, y, width, height, apart, this.taken, takenCount);
        this.rising.add(new RisingNumber(value, lethal, tint, size, placed, y, alpha, life, one.enemy(),
                one.region()));
        return this.take(takenCount, placed, y, width, height);
    }

    /** Fills {@link #taken} with where every rising number is now; returns how many. */
    private int markTaken(int cellSize, float regular) {
        int count = 0;
        for (RisingNumber number : this.rising) {
            float height = regular * number.size.scale();
            count = this.take(count, number.x, number.yAt(cellSize), DamageNumberDraw.width(number.value, number.lethal, height),
                    height);
        }
        return count;
    }

    private int take(int count, float x, float y, float width, float height) {
        int at = count * 4;
        if (at + 4 > this.taken.length) {
            this.taken = Arrays.copyOf(this.taken, this.taken.length * 2);
        }
        this.taken[at] = x;
        this.taken[at + 1] = y;
        this.taken[at + 2] = width;
        this.taken[at + 3] = height;
        return count + 1;
    }

    private List<DamageNumberDraw> describe(DamageNumberTuning knobs, int cellSize, double interpolationAlpha,
            double elapsed) {
        float heightCells = knobs.value(DamageNumberKnob.SIZE_PERCENT) / 100f;
        float least = knobs.value(DamageNumberKnob.LEAST_PIXELS);
        List<DamageNumberDraw> draws = new ArrayList<>(this.rising.size() + this.counters.size());
        for (RisingNumber number : this.rising) {
            float share = number.age / number.life;
            float fade = share < FADE_FROM ? 1f : 1f - (share - FADE_FROM) / (1f - FADE_FROM);
            draws.add(new DamageNumberDraw(number.value, number.lethal, number.tint, number.size, number.x, number.yAt(cellSize),
                    heightCells, least, number.alpha * fade));
        }
        float regular = heightCells * cellSize;
        for (Counter counter : this.counters.values()) {
            if (counter.shown) {
                counter.place(EnemyFrameBuilder.bodyOf(counter.mob, interpolationAlpha), cellSize, regular, elapsed);
                draws.add(new DamageNumberDraw(counter.value(), false, counter.tint(), NumberSize.REGULAR, counter.x,
                        counter.y, heightCells, least, counter.alpha));
            }
        }
        return draws;
    }

    /** A hit's number, rising and fading over its life, independent of its enemy. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class RisingNumber {

        private final int value;
        private final boolean lethal;
        private final NumberTint tint;
        private final NumberSize size;
        private final float x;
        private final float y;
        private final float alpha;
        private final float life;
        private final long enemy;
        private final int region;
        private float age;

        RisingNumber(int value, boolean lethal, NumberTint tint, NumberSize size, float x, float y, float alpha,
                float life, long enemy, int region) {
            this.value = value;
            this.lethal = lethal;
            this.tint = tint;
            this.size = size;
            this.x = x;
            this.y = y;
            this.alpha = alpha;
            this.life = life;
            this.enemy = enemy;
            this.region = region;
        }

        float yAt(int cellSize) {
            return this.y - RISE_CELLS * cellSize * (float) Easing.out(this.age / this.life);
        }
    }

    /** One enemy's periodic damage since it began, beside its enemy until a gap without any. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Counter {

        static final Comparator<Counter> LARGEST_FIRST =
                (a, b) -> Integer.compare(b.physical + b.magic, a.physical + a.magic);

        private final DefinedEnemyMob mob;
        private int physical;
        private int magic;
        private double lastLanded;
        private boolean shown;
        private boolean placed;
        private float side;
        private float x;
        private float y;
        private float alpha;

        Counter(DefinedEnemyMob mob) {
            this.mob = mob;
        }

        int value() {
            return DamageFigures.wholePoints(this.physical + this.magic);
        }

        float room(float height) {
            return DamageNumberDraw.width(Math.max(COUNTER_ROOM, this.value()), false, height);
        }

        NumberTint tint() {
            return this.magic > this.physical ? NumberTint.MAGIC : NumberTint.PHYSICAL;
        }

        int regionIn(int cellSize, DamageNumberTuning knobs) {
            return NumberAdmission.regionOf((float) this.mob.getX(), (float) this.mob.getY(), cellSize,
                    knobs.value(DamageNumberKnob.REGION_CELLS));
        }

        /** Beside the lane: under the body where it runs across, right of it where it runs up or down. */
        void place(EnemyBodyDraw body, int cellSize, float height, double elapsed) {
            var extent = EnemyExtents.of(body.look(), body.rank());
            float wanted = Math.abs(Math.sin(body.headingRadians())) > Math.abs(Math.cos(body.headingRadians())) ? 1f : 0f;
            if (!this.placed) {
                this.side = wanted;
                this.placed = true;
            } else {
                float step = (float) (elapsed / SIDE_SECONDS);
                this.side = wanted > this.side ? Math.min(wanted, this.side + step) : Math.max(wanted, this.side - step);
            }
            float width = DamageNumberDraw.width(this.value(), false, height);
            float underX = body.x();
            float underY = body.y() + body.scale() * extent.beneath() + COUNTER_BELOW_CELLS * cellSize + height / 2;
            float rightX = body.x() + body.scale() * extent.reach() + COUNTER_GAP_CELLS * cellSize + width / 2;
            float rightY = body.y() - body.scale() * extent.centre();
            float mix = (float) Easing.inOut(this.side);
            this.x = underX + (rightX - underX) * mix;
            this.y = underY + (rightY - underY) * mix;
            this.alpha = Math.max(1f - body.cloakProgress(), EnemyBodyDraw.HIDDEN_SIGN_ALPHA);
        }
    }
}
