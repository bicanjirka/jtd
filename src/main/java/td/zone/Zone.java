package td.zone;

import td.enemy.EffectTaker;
import td.enemy.EnemyMob;
import td.stat.DisruptionPenalty;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.Optional;

/**
 * A disc on the board that keeps working after the shot that made it: every pulse it puts its
 * kind's effects on each enemy inside, hidden ones included, credited to the tower that made it.
 * One made of a {@link HeatGrid} works only where that burns, as strongly as it burns there.
 * Its pulses are periodic, so they never crit.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class Zone {

    /** A lifetime for a zone that stays until the wave is over. */
    public static final int UNTIL_WAVE_END = Integer.MAX_VALUE;
    /** A mine ignores whatever is on it this long after it is laid, so the enemy that laid it walks off first. */
    private static final int MINE_ARMING_TICKS = Math.round(TickRate.TICKS_PER_SECOND);


    private final ZoneKind kind;
    private final double x;
    private final double y;
    private final float radius;
    private final int lifetimeTicks;
    private final ZonePulse pulse;
    private final ZoneOwner owner;
    private final ZoneTrigger trigger;
    private final Optional<HeatGrid> heat;
    private DisruptionPenalty penalty;
    /** How long the ground takes to clear once a wave is over. */
    static final int SETTLE_TICKS = Math.round(TickRate.TICKS_PER_SECOND / 2f);

    private int ageTicks;
    private boolean triggered;
    /** The age it began to clear at, once the wave is over; {@code -1} before. */
    private int clearingSince = -1;
    private float lifeAtClearing;

    /**
     * @param radius pixels
     * @param pulse  what each pulse does to an enemy inside
     */
    public Zone(ZoneKind kind, double x, double y, float radius, int lifetimeTicks, ZonePulse pulse, ZoneOwner owner) {
        this(kind, x, y, radius, lifetimeTicks, pulse, owner, (_, _) -> {
        }, DisruptionPenalty.none(), Optional.empty());
    }

    private Zone(ZoneKind kind, double x, double y, float radius, int lifetimeTicks, ZonePulse pulse, ZoneOwner owner,
                 ZoneTrigger trigger, DisruptionPenalty penalty, Optional<HeatGrid> heat) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.lifetimeTicks = lifetimeTicks;
        this.pulse = pulse;
        this.owner = owner;
        this.trigger = trigger;
        this.penalty = penalty;
        this.heat = heat;
    }

    /** Ground of {@code kind} wherever {@code heat} burns, until all of it has cooled. */
    public static Zone cooling(ZoneKind kind, HeatGrid heat, ZonePulse pulse, ZoneOwner owner) {
        return new Zone(kind, heat.centreX(), heat.centreY(), heat.radius(), UNTIL_WAVE_END, pulse, owner, (_, _) -> {
        }, DisruptionPenalty.none(), Optional.of(heat));
    }

    /** A mine that {@code trigger} sets off, armed a moment after it is laid, for the enemy that steps on it. */
    public static Zone wardMine(double x, double y, float radius, int lifetimeTicks, ZoneOwner owner,
                                ZoneTrigger trigger) {
        return new Zone(ZoneKind.WARD_MINE, x, y, radius, lifetimeTicks, ZonePulse.of(0), owner, trigger, DisruptionPenalty.none(), Optional.empty());
    }

    /** A parcel {@code trigger} hands out, armed a moment after it is dropped, to the enemy that steps on it. */
    public static Zone parcel(double x, double y, float radius, int lifetimeTicks, ZoneOwner owner, ZoneTrigger trigger) {
        return new Zone(ZoneKind.PARCEL, x, y, radius, lifetimeTicks, ZonePulse.of(0), owner, trigger, DisruptionPenalty.none(), Optional.empty());
    }

    /** Ground that heals as healing ground does and hardens what stands on it against magic. */
    public static Zone hardening(double x, double y, float radius, int lifetimeTicks, int unitsPerTick, ZoneOwner owner) {
        return new Zone(ZoneKind.HARDENING_GROUND, x, y, radius, lifetimeTicks, ZonePulse.of(unitsPerTick), owner,
                (_, _) -> {
                }, DisruptionPenalty.none(), Optional.empty());
    }

    /** Rain that heals as healing ground does and puts out the burns of what stands in it. */
    public static Zone rain(double x, double y, float radius, int lifetimeTicks, int unitsPerTick, ZoneOwner owner) {
        return new Zone(ZoneKind.RAIN, x, y, radius, lifetimeTicks, ZonePulse.of(unitsPerTick), owner, (_, _) -> {
        }, DisruptionPenalty.none(), Optional.empty());
    }

    /** Ground that heals {@code unitsPerTick} (in damage units) each tick, for as long as an enemy stands on it. */
    public static Zone healing(double x, double y, float radius, int lifetimeTicks, int unitsPerTick, ZoneOwner owner) {
        return new Zone(ZoneKind.HEALING_GROUND, x, y, radius, lifetimeTicks, ZonePulse.of(unitsPerTick), owner, (_, _) -> {
        }, DisruptionPenalty.none(), Optional.empty());
    }

    public static Zone haste(double x, double y, float radius, int lifetimeTicks, ZoneOwner owner) {
        return new Zone(ZoneKind.HASTE_GROUND, x, y, radius, lifetimeTicks, ZonePulse.of(0), owner, (_, _) -> {
        }, DisruptionPenalty.none(), Optional.empty());
    }

    /** A field that slows and shortens every tower within {@code radius} by {@code penalty}. */
    public static Zone jamming(double x, double y, float radius, int lifetimeTicks, DisruptionPenalty penalty,
                               ZoneOwner owner) {
        return new Zone(ZoneKind.JAMMING_FIELD, x, y, radius, lifetimeTicks, ZonePulse.of(0), owner, (_, _) -> {
        }, penalty, Optional.empty());
    }

    /** A field that blinds every tower within {@code radius} by {@code penalty}. */
    public static Zone blinding(double x, double y, float radius, int lifetimeTicks, DisruptionPenalty penalty,
                                ZoneOwner owner) {
        return new Zone(ZoneKind.BLINDING_FIELD, x, y, radius, lifetimeTicks, ZonePulse.of(0), owner, (_, _) -> {
        }, penalty, Optional.empty());
    }

    public ZoneKind kind() {
        return this.kind;
    }

    public double x() {
        return this.x;
    }

    public double y() {
        return this.y;
    }

    public float radius() {
        return this.radius;
    }

    /** How much of its life is left, from 1 when it was made to 0 when it ends. */
    public float lifeLeft() {
        if (this.clearingSince >= 0) {
            return this.lifeAtClearing * Math.max(0f, 1f - (float) (this.ageTicks - this.clearingSince) / SETTLE_TICKS);
        }
        return this.lastsUntilWaveEnd() ? 1f : Math.max(0f, 1f - (float) this.ageTicks / this.lifetimeTicks);
    }

    /** The wave is over, or its owner has left the board: it fades out over the settle, whatever life it had left. */
    void clear() {
        if (this.clearingSince < 0) {
            this.lifeAtClearing = this.lifeLeft();
            this.clearingSince = this.ageTicks;
        }
    }

    /**
     * Its maker lets it go before its time: it fades out as at a wave's clear. Besides a wave's clear and its owner
     * leaving the board, nothing ends a zone before its time.
     */
    public void putOut() {
        this.clear();
    }

    /** Whether it is still on the board and not yet fading out. */
    public boolean isBurning() {
        return this.clearingSince < 0 && !this.isExpired() && this.heat.map(HeatGrid::isBurning).orElse(true);
    }

    /** Whether it is over for good, faded out included; ground of plates may burn nowhere now and yet take fire again. */
    public boolean isGone() {
        return this.isExpired();
    }

    /** The plates it burns in; empty for a zone that works on its whole disc. */
    public Optional<HeatGrid> heat() {
        return this.heat;
    }

    /** What the towers within {@code radius} suffer; nothing for a kind that works on the enemies. */
    public DisruptionPenalty penalty() {
        return this.penalty;
    }

    /** What it does to the towers from now on is cut to {@code share} of what it did. */
    void ease(float share) {
        this.penalty = this.penalty.times(share);
    }

    /** Whether it holds until the wave is over rather than for a time. */
    boolean lastsUntilWaveEnd() {
        return this.lifetimeTicks == UNTIL_WAVE_END;
    }

    /** Whether whoever made it has left the board. */
    boolean isOrphaned() {
        return this.owner.isGone();
    }

    /** How far it has armed, from 0 to 1; what is no mine is armed as it is laid. */
    public float armedShare() {
        return this.kind.isMine() ? Math.min(1f, (float) this.ageTicks / MINE_ARMING_TICKS) : 1f;
    }

    /** Whether it can set off yet: only a mine waits to be armed. */
    boolean isArmed() {
        return !this.kind.isMine() || this.ageTicks >= MINE_ARMING_TICKS;
    }

    /** Whether it works at a point. */
    public boolean covers(double px, double py) {
        double dx = this.x - px;
        double dy = this.y - py;
        return dx * dx + dy * dy <= (double) this.radius * this.radius && this.strengthAt(px, py) > 0f;
    }

    /** How strongly it works at a point of its disc. */
    private float strengthAt(double px, double py) {
        return this.heat.map(grid -> grid.strengthAt(px, py)).orElse(1f);
    }

    /** How long it has been on the board. */
    public int ageTicks() {
        return this.ageTicks;
    }

    void age() {
        this.ageTicks++;
        this.heat.ifPresent(HeatGrid::age);
    }

    boolean isExpired() {
        return this.triggered || this.ageTicks >= this.lifetimeTicks || this.heat.map(HeatGrid::isSettled).orElse(false)
                || (this.clearingSince >= 0 && this.ageTicks - this.clearingSince >= SETTLE_TICKS);
    }

    /** A mine goes off for {@code by}, once, and is spent. */
    void detonate(EffectTaker by) {
        if (!this.triggered) {
            this.triggered = true;
            this.trigger.triggered(this, by);
        }
    }

    /**
     * Puts this pulse's effects on {@code enemy}, which stands inside, and the mark its kind holds; on one the ground
     * can't hold, only what is not a slow or a freeze.
     */
    void touch(EnemyMob enemy) {
        ZonePulse here = this.heat.map(grid -> this.pulse.shareOf(grid.strengthAt(enemy.getX(), enemy.getY()))).orElse(this.pulse);
        ZoneEffects.touch(this.kind, enemy.heldBy(this.kind) ? here : here.damageOnly(), this.owner, enemy);
        this.kind.mark().ifPresent(mark -> this.owner.applyEffect(enemy, mark::heldOn));
    }
}
