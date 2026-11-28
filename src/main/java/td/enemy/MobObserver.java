package td.enemy;

import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.damage.Delivery;
import td.effect.ActiveEffects;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.PeriodicDamageListener;
import td.stat.StatView;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * One mob's trace: the events it reports, built here from what the mob hands over, and what the trace needs between
 * them (the effects it last reported, the effect dealing the periodic damage now landing, its totals). An unobserved
 * mob holds {@link #off()}, whose every report returns before it builds anything, so a mob nobody watches builds no
 * event and names no cause.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobObserver implements PeriodicDamageListener {

    /** The cause a shield's drain under a hit reports under. */
    static final String ABSORBED = "absorbed";

    private static final MobObserver OFF = new MobObserver(MobEventSink.none(), _ -> "-", false);

    private final MobEventSink sink;
    private final Function<AttackOrigin, String> names;
    private final boolean on;

    private Map<EffectKind, EffectState> effects = Map.of();
    private Optional<EffectKind> periodicSource = Optional.empty();
    private MobTotals totals = MobTotals.none();

    private MobObserver(MobEventSink sink, Function<AttackOrigin, String> names, boolean on) {
        this.sink = sink;
        this.names = names;
        this.on = on;
    }

    /** Shared by every unobserved mob, so it never changes. */
    static MobObserver off() {
        return OFF;
    }

    /** @param names who an origin is, as the trace names a cause */
    static MobObserver reportingTo(MobEventSink sink, Function<AttackOrigin, String> names) {
        return new MobObserver(sink, names, true);
    }

    boolean isOn() {
        return this.on;
    }

    void report(MobEvent event) {
        this.totals = this.totals.plus(event);
        this.sink.report(event);
    }

    /** The first line: how observation began and all of the mob; its effects now are what the first change is measured from. */
    void start(String via, MobSnapshot snapshot, ActiveEffects now) {
        this.effects = EffectStates.of(now);
        this.report(new MobEvent.Started(via, snapshot));
    }

    /** @return the observer the mob holds from now on: off, after the last line if this one was on */
    MobObserver end(String how, int livedTicks, ActiveEffects now) {
        if (this.on) {
            this.report(new MobEvent.Ended(how, livedTicks, this.totals, List.copyOf(EffectStates.of(now).values())));
        }
        return OFF;
    }

    void snapshot(MobSnapshot snapshot) {
        if (this.on) {
            this.report(new MobEvent.Snapshot(snapshot));
        }
    }

    /** Reports every change to its effects since the last look, under {@code cause}. */
    void effectsNow(ActiveEffects now, String cause) {
        if (this.on) {
            Map<EffectKind, EffectState> states = EffectStates.of(now);
            EffectDiff.between(this.effects, states, cause).forEach(this::report);
            this.effects = states;
        }
    }

    /** {@link #effectsNow(ActiveEffects, String)} under the name of {@code cause}. */
    void effectsNow(ActiveEffects now, AttackOrigin cause) {
        if (this.on) {
            this.effectsNow(now, this.names.apply(cause));
        }
    }

    /** Reports what applying {@code kind} changed; if it changed nothing of its own kind, says so and why. */
    void effectApplied(ActiveEffects now, EffectKind kind) {
        if (!this.on) {
            return;
        }
        Map<EffectKind, EffectState> states = EffectStates.of(now);
        List<MobEvent.EffectChanged> changes = EffectDiff.between(this.effects, states, "applied:" + kind.title());
        changes.forEach(this::report);
        if (changes.stream().noneMatch(change -> change.kind() == kind)) {
            EffectState state = Optional.ofNullable(states.get(kind)).orElseGet(() -> EffectStates.absent(kind));
            this.report(new MobEvent.EffectChanged(MobEvent.Change.UNCHANGED, state, state,
                    now.keptOutBy(kind).map(by -> "kept-out-by:" + by.title()).orElse("no-change")));
        }
        this.effects = states;
    }

    /** An effect arriving from {@code from}, or from its own origin when {@code from} names none. */
    void effectRequested(Effect effect, AttackOrigin from) {
        if (this.on) {
            AttackOrigin origin = from == AttackOrigin.none() ? effect.origin() : from;
            this.report(new MobEvent.EffectRequested(effect.kind(), this.names.apply(origin), effect.remainingTicks()));
        }
    }

    void effectBlocked(EffectKind kind, String why) {
        if (this.on) {
            this.report(new MobEvent.EffectBlocked(kind, why));
        }
    }

    void effectRetimed(EffectKind kind, float factor, int ticks) {
        if (this.on) {
            this.report(new MobEvent.EffectRetimed(kind, factor, ticks));
        }
    }

    /** {@code kind} never went on and was struck as {@code units} of magic instead. */
    void effectTurned(EffectKind kind, float units) {
        if (this.on) {
            this.report(new MobEvent.EffectTurned(kind,
                    "struck as " + MobEventText.number(DamageUnits.inPoints(units)) + " magic"));
        }
    }

    void healthChanged(String cause, int before, int after) {
        if (this.on) {
            this.report(new MobEvent.HealthChanged(cause, before, after));
        }
    }

    void dodged(AttackOrigin by, Damage arrived) {
        if (this.on) {
            this.report(new MobEvent.Dodged(this.names.apply(by), arrived));
        }
    }

    /**
     * A hit that landed: its steps, read off {@code stats} before the hit changes them, and what it did. A shield that
     * drank some of it reports its drain under {@link #ABSORBED}.
     *
     * @param raw          the hit after its crit roll
     * @param healthBefore its health before {@code result} landed
     */
    void hit(Damage arrived, AttackProfile attacker, Damage raw, StatView stats, HitResult result, int healthBefore,
             ActiveEffects now) {
        if (!this.on) {
            return;
        }
        MobEvent.HitOutcome outcome = new MobEvent.HitOutcome(result.absorbed(), result.landed(), healthBefore,
                healthBefore - result.landed().amount());
        boolean rolledCrit = raw.critical() && !arrived.critical();
        Optional<EffectKind> source = attacker.delivery() == Delivery.PERIODIC ? this.periodicSource : Optional.empty();
        this.report(new MobEvent.Hit(new MobEvent.HitCause(this.names.apply(attacker.origin()), source),
                HitResolution.steps(arrived, attacker, stats, rolledCrit, outcome.absorbed()), outcome));
        if (outcome.absorbed() > 0) {
            this.effectsNow(now, ABSORBED);
        }
    }

    void killed(AttackOrigin by, int overkill) {
        if (this.on) {
            this.report(new MobEvent.Killed(this.names.apply(by), overkill));
        }
    }

    @Override
    public void dealing(EffectKind kind) {
        if (this.on) {
            this.periodicSource = Optional.of(kind);
        }
    }

    /** The effects are done dealing: periodic damage from now on comes from elsewhere until named again. */
    void dealt() {
        if (this.on) {
            this.periodicSource = Optional.empty();
        }
    }
}
