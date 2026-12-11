package td.enemy;

import td.damage.AttackOrigin;
import td.damage.Damage;
import td.effect.ActiveEffects;
import td.effect.Cleanse;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.FreezeMeter;
import td.effect.IceKind;
import td.effect.TurnedHeals;
import td.stat.EnemyStat;
import td.stat.StatCurves;
import td.util.ThreadConfined;
import td.zone.ZoneKind;

import java.util.OptionalDouble;

/**
 * One mob's effects and how they change: what arrives is applied as {@link EffectAdmission} rules (kept out, struck
 * under Backlash, or timed), what strips or holds them, and the meters that answer for them (the freeze meter, the heals
 * Backlash already turned, the last ice). Every change marks the mob's stats stale and goes to the observer it is
 * handed, which reports only while on.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobEffects {

    private final ActiveEffects live;
    private final TurnedHeals turnedHeals = new TurnedHeals();
    private final EffectAdmission admission;
    private final FreezeMeter freezeMeter;
    private final MobStats stats;
    private final MobHealth health;

    private IceKind lastIce = IceKind.FROST;

    /**
     * @param live  the set these effects are kept in, empty and shared with {@code stats}
     * @param stats the mob's stats, which read {@code live} and are marked stale by each change
     */
    MobEffects(ActiveEffects live, MobStats stats, MobHealth health, Rank rank) {
        this.live = live;
        this.admission = new EffectAdmission(stats.traits(), rank);
        this.health = health;
        this.freezeMeter = new FreezeMeter(rank.freezeDrain());
        this.stats = stats;
    }

    /** The effects on it now: the set the mob, its sheet and its inspection read. */
    ActiveEffects live() {
        return this.live;
    }

    /** Applies what {@link EffectAdmission} makes of the effect; a heal it had when Backlash lands strikes at once. */
    void apply(Effect effect, AttackOrigin from, MobObserver observer) {
        observer.effectRequested(effect, from);
        switch (this.admission.verdict(effect, this.live.has(EffectKind.BACKLASH),
                this.live.has(EffectKind.SHIELD), this.stats.isPastFirstPhase())) {
            case STRUCK_SHIELD -> this.strikeInsteadOfShielding(effect, observer);
            case STRUCK_HEAL -> this.live.find(EffectKind.BACKLASH).ifPresent(backlash ->
                    this.strikeInsteadOfHealing(EffectAdmission.keyed(effect, from), backlash, observer));
            case NOTHING -> {
            }
            case IMMUNE -> observer.effectBlocked(effect.kind(), "immune");
            case TIMED -> this.applyTimed(EffectAdmission.keyed(effect, from), from, observer);
        }
    }

    /**
     * Puts the effect on at the length this mob gives it; Backlash landing turns a heal already on, and a shield
     * landing lifts what its traits keep out while one holds.
     */
    private void applyTimed(Effect incoming, AttackOrigin from, MobObserver observer) {
        this.applyRetimed(incoming, observer);
        if (incoming.kind() == EffectKind.SHIELD) {
            this.live.effects().stream().filter(this.admission::shieldKeepsOut).map(Effect::kind).forEach(this.live::consume);
            this.stats.invalidate();
            observer.effectsNow(this.live, from);
        }
        if (incoming.kind() == EffectKind.BACKLASH && this.turnsHeals()) {
            this.live.find(EffectKind.BACKLASH).ifPresent(landed ->
                    this.live.find(EffectKind.HEAL).ifPresent(heal -> {
                        this.live.consume(EffectKind.HEAL);
                        this.stats.invalidate();
                        this.strikeInsteadOfHealing(heal, landed, observer);
                        observer.effectsNow(this.live, from);
                    }));
        }
    }

    private void applyRetimed(Effect effect, MobObserver observer) {
        float factor = this.admission.factor(effect.kind(), this.stats, this.freezeMeter);
        if (!EffectAdmission.lands(effect, factor)) {
            observer.effectBlocked(effect.kind(), "would last under a tick");
            return;
        }
        Effect scaled = EffectAdmission.retimed(effect, factor);
        if (EffectAdmission.reportsRetiming(effect, factor)) {
            observer.effectRetimed(effect.kind(), factor, scaled.remainingTicks());
        }
        this.live.apply(scaled);
        if (effect.kind() == EffectKind.FREEZE) {
            this.lastIce = this.live.find(EffectKind.FREEZE).map(Effect::ice).orElse(this.lastIce);
        }
        this.stats.invalidate();
        observer.effectApplied(this.live, effect.kind());
    }

    /** Strikes it through {@code backlash} for what {@code heal} adds to the heals turned before; the heal never goes on. */
    private void strikeInsteadOfHealing(Effect heal, Effect backlash, MobObserver observer) {
        float worth = StatCurves.restoreFactor(this.stats.value(EnemyStat.SPIRIT));
        int units = EffectAdmission.healStrike(this.turnedHeals.turn(heal), worth);
        observer.effectTurned(EffectKind.HEAL, units);
        if (units > 0) {
            dealBacklash(backlash, units, observer);
        }
    }

    /** Strikes it through its Backlash for {@code shield}'s pool; the shield never goes on. */
    private void strikeInsteadOfShielding(Effect shield, MobObserver observer) {
        int units = this.admission.shieldStrike(shield, this.health.max());
        observer.effectTurned(EffectKind.SHIELD, units);
        this.live.find(EffectKind.BACKLASH).ifPresent(backlash -> backlash.sink().apply(Damage.magic(units)));
    }

    /** Whether a Backlash on it turns what would restore it. */
    boolean turnsHeals() {
        return this.live.has(EffectKind.BACKLASH) && this.admission.turnsHeals();
    }

    /** @return whether a Backlash on it took {@code units} it would have restored, dealt to it as magic instead */
    boolean backlashTakes(int units, MobObserver observer) {
        if (!this.turnsHeals()) {
            return false;
        }
        this.live.find(EffectKind.BACKLASH).ifPresent(backlash -> dealBacklash(backlash, units, observer));
        return true;
    }

    /** {@code units} of magic dealt to it through {@code backlash}'s sink, which credits whoever cast the hex. */
    private static void dealBacklash(Effect backlash, int units, MobObserver observer) {
        observer.dealing(EffectKind.BACKLASH);
        backlash.sink().apply(Damage.magic(units));
        observer.dealt();
    }

    /** Ends every effect at once, a lasting mark included. */
    void clear(String cause, MobObserver observer) {
        this.live.activeKinds().forEach(this.live::consume);
        this.stats.invalidate();
        observer.effectsNow(this.live, cause);
    }

    /** How far a ground zone of {@code kind} reaches it. */
    GroundReach groundReach(ZoneKind kind) {
        return this.admission.groundReach(kind);
    }

    /** Lifts what {@code cleanse} names. */
    void lift(Cleanse cleanse, MobObserver observer) {
        if (this.live.lift(cleanse)) {
            this.stats.invalidate();
            observer.effectsNow(this.live, "lifted");
        }
    }

    /** Takes {@code fraction} of the shield it has now. */
    void breakShield(float fraction, MobObserver observer) {
        this.live.weakenShield(fraction);
        this.stats.invalidate();
        observer.effectsNow(this.live, "shield-broken");
    }

    /** Holds its stack debuff {@code kind} through its next tick, unless its traits keep the kind out. */
    void holdStacks(EffectKind kind, int ticksPerStack, int cap) {
        if (!this.admission.keepsOut(kind)) {
            // A holder's fade step is a length like any other: tenacity sets it on each tick it holds, never later.
            float tenacity = EffectAdmission.tenacityFactor(kind, this.stats);
            this.live.hold(kind, ticksPerStack, cap, Math.round(Effect.FADE_STEP_TICKS * tenacity));
        }
    }

    /** A live tick of every effect, for a mob walking {@code speed} pixels a tick on cells {@code cellSize} wide. */
    void tick(float speed, int cellSize, MobObserver observer) {
        boolean knelt = this.live.has(EffectKind.KNEELING);
        this.live.tick(cellSize > 0 ? speed / cellSize : 0f, observer);
        observer.dealt();
        if (knelt && !this.live.has(EffectKind.KNEELING)) {
            this.rise(observer);
        }
        this.stats.invalidate();
        observer.effectsNow(this.live, EffectDiff.TICK);
    }

    /** It has knelt to the end: it is healed to the share of its health it rises with, unless it died kneeling. */
    private void rise(MobObserver observer) {
        int before = this.health.current();
        int more = Math.round(this.health.max() * EffectKind.KNELT_HEALTH_SHARE) - before;
        if (more > 0 && !this.health.depleted()) {
            this.health.heal(more);
            observer.healthChanged("knelt", before, this.health.current());
        }
    }

    /** A live tick of the freeze meter: it fills while frozen and drains while the mob moves. */
    void tickFreezeMeter() {
        this.freezeMeter.tick(this.live.has(EffectKind.FREEZE), !this.live.isStopped());
    }

    /** A live tick of every heal Backlash turned, so a renewal strikes only what it adds. */
    void tickTurnedHeals() {
        this.turnedHeals.tick();
    }

    /** Whether the freeze meter still counts time spent frozen. */
    boolean freezeRunning() {
        return this.freezeMeter.isRunning();
    }

    /** The share of its authored time the next freeze would last, while the time already spent frozen tells. */
    OptionalDouble nextFreezeShare() {
        return this.freezeMeter.isRunning() ? OptionalDouble.of(this.freezeMeter.nextShare()) : OptionalDouble.empty();
    }

    /** What its freeze is made of, or the last one's once it thawed. */
    IceKind lastIce() {
        return this.lastIce;
    }
}
