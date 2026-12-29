package td.enemy;

import td.path.ArcLengthPath;
import td.path.Vec2;
import td.util.ThreadConfined;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.BooleanSupplier;

/**
 * A stone on the lanes as the enemies see it: a circle no walker may step into, and the crowd waiting behind it, each
 * at its own place within the spread, in the order they came.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class LaneBlock {

    /** How far round its centre it blocks, in cells. */
    public static final float RADIUS_CELLS = 0.5f;
    /** A hair past a stone's edge, in pixels: where one shoved out of it stands, still of its crowd. */
    static final double HAIR = 1.0;

    /** The golden ratio's fraction: arrivals stepped by it spread over the crowd's length without bunching. */
    private static final double GOLDEN = 0.6180339887498949;

    private final Vec2 centre;
    private final double radius;
    private final double spread;
    private final BooleanSupplier stands;
    /** Where each course runs inside it, found once a course; a lookup, never walked. */
    private final Map<ArcLengthPath, List<ArcLengthPath.Span>> spans = new IdentityHashMap<>();
    /** Every mob that came, in the order it came, and how far behind the entry it waits. */
    private final Map<DefinedEnemyMob, Double> came = new LinkedHashMap<>();

    /**
     * A stone at {@code centre} blocking {@code radius} round it, its crowd {@code spread} long behind it, in board
     * pixels; it stands while {@code stands} says so, and is dropped the first time it does not.
     */
    public LaneBlock(Vec2 centre, double radius, double spread, BooleanSupplier stands) {
        this.centre = centre;
        this.radius = radius;
        this.spread = spread;
        this.stands = stands;
    }

    public Vec2 centre() {
        return this.centre;
    }

    boolean stands() {
        return this.stands.getAsBoolean();
    }

    /** Where {@code course} runs inside it, the nearest first. */
    private List<ArcLengthPath.Span> spansOf(ArcLengthPath course) {
        if (!this.spans.containsKey(course)) {
            this.spans.put(course, course.spansWithin(this.centre.x(), this.centre.y(), this.radius));
        }
        return this.spans.get(course);
    }

    /**
     * How far of {@code step} {@code mob}, at {@code at} on {@code course}, may walk: all of it inside the circle or
     * past it; else up to its place in the crowd, which it is given as it first comes within the spread.
     */
    double allowed(DefinedEnemyMob mob, ArcLengthPath course, double at, double step) {
        for (ArcLengthPath.Span span : this.spansOf(course)) {
            if (at >= span.to()) {
                continue;
            }
            double entry = span.from();
            if (at >= entry || at + step < entry - this.spread) {
                return step;
            }
            return Math.clamp(entry - this.placeOf(mob) - at, 0.0, step);
        }
        return step;
    }

    /** How far behind the entry {@code mob} waits: given as it first comes, by the order it came alone. */
    private double placeOf(DefinedEnemyMob mob) {
        if (!this.came.containsKey(mob)) {
            double share = (this.came.size() + 1) * GOLDEN;
            this.came.put(mob, this.spread * (share - Math.floor(share)));
        }
        return this.came.get(mob);
    }

    /** The entry of the stretch inside it that {@code at} on {@code course} stands in, if it stands in one. */
    OptionalDouble entryAround(ArcLengthPath course, double at) {
        for (ArcLengthPath.Span span : this.spansOf(course)) {
            if (at >= span.from() && at < span.to()) {
                return OptionalDouble.of(span.from());
            }
        }
        return OptionalDouble.empty();
    }

    /** Whether {@code mob}, at {@code at} on {@code course}, stands within the crowd's length before an entry. */
    private boolean waitsAt(ArcLengthPath course, double at) {
        for (ArcLengthPath.Span span : this.spansOf(course)) {
            if (at < span.from()) {
                return span.from() - at <= this.spread + HAIR;
            }
            if (at < span.to()) {
                return false;
            }
        }
        return false;
    }

    /**
     * Adds to {@code waiting} the mobs waiting behind it now: each that came, alive and on the board, walking, and not
     * yet in the circle or past it.
     */
    public void addWaiting(List<EnemyMob> waiting) {
        for (DefinedEnemyMob mob : this.came.keySet()) {
            if (mob.validTarget() && Footing.onTheGround(mob)) {
                mob.motion().course().filter(course -> this.waitsAt(course, mob.motion().distance()))
                        .ifPresent(_ -> waiting.add(mob));
            }
        }
    }
}
