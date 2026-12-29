package td.enemy;

import td.damage.AttackOrigin;
import td.effect.ActiveEffects;
import td.effect.Cleanse;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.FreezeMeter;
import td.effect.IceKind;
import td.effect.RestoreGate;
import td.stat.EnemyStat;
import td.stat.StatCurves;
import td.term.Side;
import td.util.ThreadConfined;
import td.zone.ZoneKind;

import java.util.List;
import java.util.OptionalDouble;
import java.util.stream.Stream;

/**
 * One mob's effects and how they change: what arrives is kept out or timed as {@link EffectAdmission} rules and, if it
 * would restore the mob, passes the {@link RestoreGate}; what strips or holds them; and what answers for them (the gate,
 * the freeze meter, the last ice). Every change goes to the observer it is handed, which reports only while on, and
 * marks the mob's stats stale, but for an effect joining one of its kind that leaves what the effects add to them as it
 * was.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobEffects {

    private final ActiveEffects live;
    private final RestoreGate restores;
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
        this.restores = new RestoreGate(live);
        this.admission = new EffectAdmission(stats.traits());
        this.freezeMeter = new FreezeMeter(rank.freezeDrain());
        this.stats = stats;
    }

    /** The effects on it now: the set the mob, its sheet and its inspection read. */
    ActiveEffects live() {
        return this.live;
    }

    /** Every debuff that breaks what it casts and that neither its traits nor what is on it keeps out now. */
    List<EffectKind> castBreakers() {
        boolean shielded = this.live.has(EffectKind.SHIELD);
        return Stream.concat(EffectKind.stopping().stream(), Stream.of(EffectKind.SILENCED))
                .filter(kind -> kind.side() == Side.DEBUFF && this.live.keptOutBy(kind).isEmpty()
                        && !this.admission.keepsOut(kind, shielded, this.stats.isSpurred(), this.stats.phase()))
                .toList();
    }

    /** Applies the effect unless its traits keep it out, or what the {@link RestoreGate} leaves of it. */
    void apply(Effect effect, AttackOrigin from, MobObserver observer) {
        observer.effectRequested(effect, from);
        if (this.isKeptOut(effect)) {
            observer.effectBlocked(effect.kind(), "immune");
            return;
        }
        Effect keyed = EffectAdmission.keyed(effect, from);
        if (this.restores.turns()) {
            this.settle(this.restores.arriving(keyed, this.restoreWorth()), from, observer);
        } else {
            this.applyTimed(keyed, from, observer);
        }
    }

    /** Applies {@code own}, a debuff the mob gives itself, at its full length, unless its traits keep it out. */
    void applyOwn(Effect own, MobObserver observer) {
        observer.effectRequested(own, AttackOrigin.none());
        if (this.isKeptOut(own)) {
            observer.effectBlocked(own.kind(), "immune");
            return;
        }
        this.land(own, observer);
    }

    /** Applies {@code effect} at its full length, whatever keeps it out. */
    void impose(Effect effect, MobObserver observer) {
        observer.effectRequested(effect, AttackOrigin.none());
        this.land(effect, observer);
    }

    /** Takes the effect of {@code kind} off. */
    void release(EffectKind kind, MobObserver observer) {
        if (this.live.consume(kind)) {
            this.stats.invalidate();
            observer.effectsNow(this.live, "released");
        }
    }

    /** The share of what is poured into its {@code pool} that gets in: none kept out, else what tenacity makes of it. */
    float admittedShare(EffectKind pool) {
        boolean kept = this.live.keptOutBy(pool).isPresent() || this.admission.keepsOut(pool, this.live.has(EffectKind.SHIELD),
                this.stats.isSpurred(), this.stats.phase());
        return kept ? 0f : EffectAdmission.tenacityFactor(pool, this.stats);
    }

    private boolean isKeptOut(Effect effect) {
        return this.admission.keepsOut(effect, this.live.has(EffectKind.SHIELD), this.stats.isSpurred(), this.stats.phase());
    }

    /** What spirit makes its recovery worth. */
    private float restoreWorth() {
        return StatCurves.restoreFactor(this.stats.value(EnemyStat.SPIRIT));
    }

    /**
     * Puts the effect on at the length this mob gives it; a shield landing lifts what its traits keep out while one
     * holds.
     */
    private void applyTimed(Effect incoming, AttackOrigin from, MobObserver observer) {
        this.applyRetimed(incoming, observer);
        if (incoming.kind() == EffectKind.SHIELD) {
            this.live.effects().stream().filter(this.admission::shieldKeepsOut).map(Effect::kind).forEach(this.live::consume);
            this.stats.invalidate();
            observer.effectsNow(this.live, from);
        }
    }

    /** Deals what the gate took of an effect and puts on what it left, which does not pass the gate again. */
    private void settle(RestoreGate.Arrival arrival, AttackOrigin from, MobObserver observer) {
        this.deal(arrival.turn(), observer);
        arrival.turned().ifPresent(kind -> observer.effectTurned(kind, arrival.turn().struck()));
        arrival.left().ifPresent(left -> this.applyTimed(left, from, observer));
    }

    /** Deals what a hex on it took of a restore, through the hex, which credits whoever cast it. */
    private void deal(RestoreGate.Turn turn, MobObserver observer) {
        if (turn.isNone()) {
            return;
        }
        this.stats.invalidate();
        if (turn.spent()) {
            observer.effectsNow(this.live, "spent");
        }
        observer.dealing(turn.by());
        turn.deal();
        observer.dealt();
    }

    private void applyRetimed(Effect effect, MobObserver observer) {
        float factor = this.admission.factor(effect.kind(), this.stats, this.freezeMeter) * this.live.lengthening(effect.kind());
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
        boolean changed = this.live.apply(effect);
        if (effect.kind() == EffectKind.FREEZE) {
            this.lastIce = this.live.find(EffectKind.FREEZE).map(Effect::ice).orElse(this.lastIce);
        }
        if (changed) {
            this.stats.invalidate();
        }
        observer.effectApplied(this.live, effect.kind());
    }

    /** Whether an effect on it turns what would restore it. */
    boolean turnsHeals() {
        return this.restores.turns();
    }

    /** How many of {@code units} of health coming back would land now. */
    int restoreLanding(int units) {
        return units - this.restores.wouldTake(units);
    }

    /** Strikes it for what an effect on it takes of {@code units} of health coming back; the units left to land. */
    int restoreLeft(int units, MobObserver observer) {
        RestoreGate.Turn turn = this.restores.health(units);
        this.deal(turn, observer);
        return units - turn.struck();
    }

    /** Ends every effect at once, a lasting mark included. */
    void clear(String cause, MobObserver observer) {
        this.live.activeKinds().forEach(this.live::consume);
        this.stats.invalidate();
        observer.effectsNow(this.live, cause);
    }

    /** How far a ground zone of {@code kind} reaches it. */
    GroundReach groundReach(ZoneKind kind) {
        return this.admission.groundReach(kind, this.live.has(EffectKind.WET));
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
    void holdStacks(EffectKind kind, int ticksPerStack, int cap, int fadeTicks) {
        if (!this.admission.keepsOut(kind)) {
            // A holder's fade step is a length like any other: tenacity sets it on each tick it holds, never later.
            float tenacity = EffectAdmission.tenacityFactor(kind, this.stats);
            this.live.hold(kind, ticksPerStack, cap, Math.round(fadeTicks * tenacity));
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
