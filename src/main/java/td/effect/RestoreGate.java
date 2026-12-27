package td.effect;

import td.damage.Damage;
import td.util.ThreadConfined;

import java.util.Optional;

/**
 * What the effects on one enemy take of whatever would restore it, before it lands: a Backlash turns health coming
 * back, a heal's tick or regeneration's, and a shield as it goes on, into a strike for what it would have given, as
 * far as its pool goes. It answers what is struck and what is left to land; the enemy deals the one and lands the
 * other, which never comes through here again.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class RestoreGate {

    private final ActiveEffects live;

    /** @param live the effects on the enemy, which a hex is read from and spent in */
    public RestoreGate(ActiveEffects live) {
        this.live = live;
    }

    /** Whether a hex that turns restores is on. */
    public boolean turns() {
        return this.live.has(EffectKind.BACKLASH);
    }

    /** What {@link #health} would take of {@code units} now; nothing is spent. */
    public int wouldTake(int units) {
        return units <= 0 ? 0 : this.live.find(EffectKind.BACKLASH).map(hex -> poolOf(hex).taking(units).struck()).orElse(0);
    }

    /** What is taken of {@code units} of health about to come back. */
    public Turn health(int units) {
        // Asked for every regenerating enemy every tick: with no hex on it nothing is built.
        if (units <= 0 || !this.turns()) {
            return Turn.none();
        }
        return this.live.find(EffectKind.BACKLASH).map(hex -> this.spent(hex, units)).orElseGet(Turn::none);
    }

    /**
     * What is taken of {@code effect}, about to go on while a hex that turns restores is on: a shield, worth what it
     * would hold; a heal goes on whole, each tick of it taken as it comes.
     *
     * @param worth what spirit makes recovery worth
     */
    public Arrival arriving(Effect effect, float worth) {
        return switch (effect.dynamics()) {
            case ShieldPool _ -> this.shield(effect, worth);
            case EffectDynamics.HealOverTime _, EffectDynamics.StackShares _, EffectDynamics.Bleeds _, EffectDynamics.OneClock _ ->
                    Arrival.untouched(effect);
        };
    }

    /** It strikes for what the shield would hold; what the pool could not take goes on thinner in proportion. */
    private Arrival shield(Effect shield, float worth) {
        int units = Math.round(shield.shieldRemaining() * worth);
        Turn turn = this.health(units);
        return new Arrival(Optional.of(shield.kind()), turn, turn.struck() < units
                ? Optional.of(shield.withDynamics(shield.shieldPool().weakened(turn.struck() / (float) units))) : Optional.empty());
    }

    /** Spends {@code hex} on {@code units}; one with nothing left ends. */
    private Turn spent(Effect hex, int units) {
        EffectDynamics.Taking taking = poolOf(hex).taking(units);
        this.live.consume(hex.kind());
        taking.after().map(hex::withDynamics).ifPresent(this.live::apply);
        return new Turn(hex.kind(), taking.struck(), hex.sink(), taking.after().isEmpty());
    }

    private static EffectDynamics.TurnPool poolOf(Effect hex) {
        return switch (hex.dynamics()) {
            case EffectDynamics.TurnPool pool -> pool;
            case EffectDynamics.OneClock _, EffectDynamics.Shares _ ->
                    throw new IllegalStateException(hex.kind() + " holds no pool to turn a restore with");
        };
    }

    /**
     * What a hex took of one restore.
     *
     * @param by      the hex
     * @param struck  the units of the restore it strikes for instead
     * @param through where the strike is dealt, which credits whoever cast the hex
     * @param spent   whether that ended the hex
     */
    public record Turn(EffectKind by, int struck, DamageSink through, boolean spent) {

        private static final Turn NONE = new Turn(EffectKind.BACKLASH, 0, DamageSink.none(), false);

        /** Nothing taken: the restore lands whole. */
        public static Turn none() {
            return NONE;
        }

        public boolean isNone() {
            return this.struck == 0 && !this.spent;
        }

        /** Deals the strike. */
        public void deal() {
            this.through.apply(Damage.magic(this.struck));
        }
    }

    /**
     * What became of an effect at the gate.
     *
     * @param turned the kind it was turned as, if only for nothing; empty for one that is no restore
     * @param left   what is left of it to go on; empty when nothing is
     */
    public record Arrival(Optional<EffectKind> turned, Turn turn, Optional<Effect> left) {

        static Arrival untouched(Effect effect) {
            return new Arrival(Optional.empty(), Turn.none(), Optional.of(effect));
        }
    }
}
