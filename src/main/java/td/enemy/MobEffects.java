package td.enemy;

import td.damage.AttackOrigin;
import td.damage.Damage;
import td.effect.ActiveEffects;
import td.effect.BacklashTurn;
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

import java.util.List;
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

    private IceKind lastIce = IceKind.FROST;

    /**
     * @param live  the set these effects are kept in, empty and shared with {@code stats}
     * @param stats the mob's stats, which read {@code live} and are marked stale by each change
     */
    MobEffects(ActiveEffects live, MobStats stats, Rank rank) {
        this.live = live;
        this.admission = new EffectAdmission(stats.traits());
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
        switch (this.verdict(effect)) {
            case STRUCK_SHIELD -> this.turnShield(EffectAdmission.keyed(effect, from), from, observer);
            case STRUCK_HEAL -> this.turnHeal(EffectAdmission.keyed(effect, from), from, observer);
            case NOTHING -> {
            }
            case IMMUNE -> observer.effectBlocked(effect.kind(), "immune");
            case TIMED -> this.applyTimed(EffectAdmission.keyed(effect, from), from, observer);
        }
    }

    /** Applies {@code own}, a debuff the mob gives itself, at its full length, unless its traits keep it out. */
    void applyOwn(Effect own, MobObserver observer) {
        observer.effectRequested(own, AttackOrigin.none());
        if (this.verdict(own) == EffectAdmission.Verdict.IMMUNE) {
            observer.effectBlocked(own.kind(), "immune");
            return;
        }
        this.land(own, observer);
    }

    private EffectAdmission.Verdict verdict(Effect effect) {
        return this.admission.verdict(effect, this.live.has(EffectKind.BACKLASH),
                this.live.has(EffectKind.SHIELD), this.stats.isSpurred(), this.stats.phase());
    }

    /**
     * Puts the effect on at the length this mob gives it; Backlash landing turns a heal already on, and a shield
     * landing lifts what its traits keep out while one holds.
     */
    private void applyTimed(Effect incoming, AttackOrigin from, MobObserver observer) {
        boolean hexed = this.turnsHeals();
        this.applyRetimed(incoming, observer);
        if (incoming.kind() == EffectKind.SHIELD) {
            this.live.effects().stream().filter(this.admission::shieldKeepsOut).map(Effect::kind).forEach(this.live::consume);
            this.stats.invalidate();
            observer.effectsNow(this.live, from);
        }
        if (incoming.kind() == EffectKind.BACKLASH && this.turnsHeals()) {
            if (!hexed) {
                // What the last hex could not turn went on as a heal, and none of that is struck yet.
                this.turnedHeals.forget();
            }
            this.live.find(EffectKind.HEAL).ifPresent(heal -> {
                this.live.consume(EffectKind.HEAL);
                this.stats.invalidate();
                this.turnHeal(heal, from, observer);
                observer.effectsNow(this.live, from);
            });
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
        this.land(scaled, observer);
    }

    private void land(Effect effect, MobObserver observer) {
        this.live.apply(effect);
        if (effect.kind() == EffectKind.FREEZE) {
            this.lastIce = this.live.find(EffectKind.FREEZE).map(Effect::ice).orElse(this.lastIce);
        }
        this.stats.invalidate();
        observer.effectApplied(this.live, effect.kind());
    }

    /**
     * Strikes it through its Backlash for what {@code heal} adds to the heals turned before, as far as the hex's pool
     * turns it; what the pool could not take lands, as a heal shorter in proportion.
     */
    private void turnHeal(Effect heal, AttackOrigin from, MobObserver observer) {
        float worth = StatCurves.restoreFactor(this.stats.value(EnemyStat.SPIRIT));
        long adds = this.turnedHeals.turn(heal);
        int units = EffectAdmission.healStrike(adds, worth);
        int struck = this.backlashTakes(units, observer);
        observer.effectTurned(EffectKind.HEAL, struck);
        if (struck < units) {
            float landing = (units - struck) / (float) units * adds / TurnedHeals.worthOf(heal);
            this.apply(heal.withDurationScaledBy(landing), from, observer);
        }
    }

    /** Strikes it through its Backlash for {@code shield}'s pool, as far as the hex's pool turns it; the rest goes on. */
    private void turnShield(Effect shield, AttackOrigin from, MobObserver observer) {
        int units = Math.round(shield.shieldRemaining());
        int struck = this.backlashTakes(units, observer);
        observer.effectTurned(EffectKind.SHIELD, struck);
        if (struck < units) {
            this.apply(BacklashTurn.thinned(shield, struck / (float) units), from, observer);
        }
    }

    /** Whether a Backlash on it turns what would restore it. */
    boolean turnsHeals() {
        return this.live.has(EffectKind.BACKLASH);
    }

    /**
     * Strikes it through a Backlash on it for as much of {@code units}, that would have restored it, as the hex's pool
     * still turns, and spends that much of it: a pool spent ends the hex.
     *
     * @return the units struck, none without a Backlash
     */
    int backlashTakes(int units, MobObserver observer) {
        if (units <= 0) {
            return 0;
        }
        return this.live.find(EffectKind.BACKLASH).map(backlash -> {
            BacklashTurn turn = BacklashTurn.of(backlash, units);
            this.live.consume(EffectKind.BACKLASH);
            turn.after().ifPresent(this.live::apply);
            this.stats.invalidate();
            if (turn.after().isEmpty()) {
                observer.effectsNow(this.live, "spent");
            }
            dealBacklash(backlash, turn.struck(), observer);
            return turn.struck();
        }).orElse(0);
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

    /** Lifts what {@code cleanse} names; the kinds something came off. */
    List<EffectKind> lift(Cleanse cleanse, MobObserver observer) {
        List<EffectKind> lifted = this.live.lift(cleanse);
        if (!lifted.isEmpty()) {
            this.stats.invalidate();
            observer.effectsNow(this.live, "lifted");
        }
        return lifted;
    }

    /** A rule of its fight begins to drive it on: what its traits keep out meanwhile comes off, as a shield's does. */
    void spurBegins(MobObserver observer) {
        List<EffectKind> kept = this.live.effects().stream().filter(this.admission::spurKeepsOut).map(Effect::kind).toList();
        if (!kept.isEmpty()) {
            kept.forEach(this.live::consume);
            this.stats.invalidate();
            observer.effectsNow(this.live, "spurred");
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
        this.live.tick(cellSize > 0 ? speed / cellSize : 0f, observer);
        observer.dealt();
        this.stats.invalidate();
        observer.effectsNow(this.live, EffectDiff.TICK);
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
