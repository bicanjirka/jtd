package td.tower.scorcher;

import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.FuelHeir;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.util.TickRate;
import td.zone.Frost;

import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * What a Scorcher's tank holds and its stream pours: Oil from the start, or what it drains from the captive it takes.
 * A fuel that feeds a pool pours into it every tick; one that feeds none gives a cold pulse instead.
 */
public enum ScorcherFuel {
    OIL(TowerTerm.OIL, Optional.of(Pool.of(EffectKind.BURN, false)), Optional.empty()),
    DAEMONS_BLOOD(TowerTerm.DAEMONS_BLOOD, Optional.of(Pool.of(EffectKind.SOULFIRE, true)),
            Optional.of(Breakout.DAEMON)),
    DRAGONS_BREATH(TowerTerm.DRAGONS_BREATH, Optional.of(Pool.of(EffectKind.BURN, false)),
            Optional.of(Breakout.DRAGON)),
    YETIS_BREATH(TowerTerm.YETIS_BREATH, Optional.empty(), Optional.of(Breakout.YETI));

    /** A cold stream gives its pulse this often, each what the stream poured since the last. */
    public static final float PULSE_SECONDS = 0.5f;
    public static final int PULSE_TICKS = Math.round(PULSE_SECONDS * TickRate.TICKS_PER_SECOND);

    private final TowerTerm term;
    private final Optional<Pool> pool;
    private final Optional<Breakout> breakout;

    ScorcherFuel(TowerTerm term, Optional<Pool> pool, Optional<Breakout> breakout) {
        this.term = term;
        this.pool = pool;
        this.breakout = breakout;
    }

    /** Its name, which the tank's bar shows. */
    public TowerTerm term() {
        return this.term;
    }

    /** The pool its stream feeds; empty for a fuel that pulses cold. */
    public Optional<EffectKind> pool() {
        return this.pool.map(Pool::kind);
    }

    /** How the captive it is drained from breaks loose when Unchained; empty for a fuel no captive gives. */
    public Optional<Breakout> breakout() {
        return this.breakout;
    }

    /** Whether its stream gives cold pulses in place of feeding a pool. */
    public boolean pulsesCold() {
        return this.pool.isEmpty();
    }

    /** Whether what it feeds deals Shadow damage. */
    boolean dealsShadow() {
        return this.pool.map(Pool::shadow).orElse(false);
    }

    /**
     * {@code fuel} into its pool, passing to {@code heir} once its carrier dies, as an effect on whom it lands; empty for
     * a fuel that feeds none.
     */
    Optional<Function<DamageSink, Effect>> feeding(Damage fuel, FuelHeir heir) {
        return this.pool.map(feeds -> sink -> Effect.pool(feeds.kind(), fuel, sink, heir));
    }

    /** What its stream puts on an enemy. */
    Set<Term> applies() {
        return this.pool.<Set<Term>>map(feeds -> Set.of(feeds.kind())).orElse(Set.of(EffectKind.CHILL));
    }

    /** What the node that brings it says, its breath holding its prey as {@code hold} does. */
    TermText describe(PreyHold hold) {
        return switch (this) {
            case OIL -> TermText.of("its tank holds ").plus(TowerTerm.OIL).plus(", whose stream pours ")
                    .plus(TowerTerm.FLAME).plus(" into ").plus(EffectKind.BURN);
            case DAEMONS_BLOOD -> TermText.of("its tank holds ").plus(TowerTerm.DAEMONS_BLOOD).plus(": its stream pours ")
                    .plus(TowerTerm.FLAME).plus(" into ").plus(EffectKind.SOULFIRE).plus(" in place of ")
                    .plus(EffectKind.BURN).plus(", and deals ").plus(TowerTerm.SHADOW).plus(" damage");
            case DRAGONS_BREATH -> TermText.of("its tank holds ").plus(TowerTerm.DRAGONS_BREATH)
                    .plus(": a weak stream that almost never stops, pouring ").plus(TowerTerm.FLAME).plus(" into ")
                    .plus(EffectKind.BURN).plus(". It holds its prey: once the enemy it streams at walks out of reach,"
                            + " the breath stretches after it over " + TermNumbers.seconds(hold.ticks() / TickRate.TICKS_PER_SECOND) + ", to "
                            + TermNumbers.times(hold.reachTimes()) + " its reach and "
                            + TermNumbers.percent(hold.widthTimes()) + " of its width, until that enemy dies, hides"
                            + " or walks past the longest stretch, or the stream ends: then the breath snaps back");
            case YETIS_BREATH -> TermText.of("its tank holds ").plus(TowerTerm.YETIS_BREATH).plus(": it feeds no ")
                    .plus(EffectKind.BURN).plus("; every " + TermNumbers.seconds(PULSE_SECONDS)
                            + " each enemy in the stream takes, as magic damage, the ").plus(TowerTerm.FLAME)
                    .plus(" the stream poured in that time, " + TermNumbers.number(Frost.FROZEN_TIMES)
                            + " times as much under ").plus(EffectKind.FREEZE).plus(", and ").plus(EffectKind.CHILL)
                    .plus(" of " + TermNumbers.percent(Frost.CHILL) + " for " + TermNumbers.seconds(Frost.CHILL_SECONDS)
                            + ": a pulse of frost. Feeding no fire, its stream gives no hidden enemy away");
        };
    }

    /** A pool a fuel feeds and whether it deals Shadow damage. */
    private record Pool(EffectKind kind, boolean shadow) {

        static Pool of(EffectKind kind, boolean shadow) {
            return new Pool(kind, shadow);
        }
    }
}
