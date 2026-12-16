package td.effect;

import td.damage.Damage;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;

/**
 * What the effects on one enemy take of whatever would restore it, before it lands: a Backlash turns a heal, a shield
 * or health coming back into a strike, as far as its pool goes. It answers what is struck and what is left to land; the
 * enemy deals the one and lands the other, which never comes through here again.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class RestoreGate {

    private final ActiveEffects live;
    /**
     * The heals the hex on it now turned, each struck whole as it came, one share per source on its own clock: a source
     * renewing its heal before it ran out strikes only what the renewal adds.
     */
    private List<HealShare> turned = List.of();

    /** @param live the effects on the enemy, which a hex is read from and spent in */
    public RestoreGate(ActiveEffects live) {
        this.live = live;
    }

    /** Whether a hex that turns restores is on. */
    public boolean turns() {
        return this.live.has(EffectKind.BACKLASH);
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
     * What is taken of {@code effect}, about to go on while a hex that turns restores is on.
     *
     * @param worth what spirit makes recovery worth
     */
    public Arrival arriving(Effect effect, float worth) {
        return switch (effect.dynamics()) {
            case EffectDynamics.ShieldPool _ -> this.shield(effect);
            case EffectDynamics.HealOverTime _ -> this.heal(effect, worth);
            case EffectDynamics.StackShares _, EffectDynamics.OneClock _ -> Arrival.untouched(effect);
        };
    }

    /**
     * A hex just went on an enemy that carried none: it knows nothing of the heals the last one turned, and a heal
     * already on comes off and is taken as if it arrived now.
     *
     * @param worth what spirit makes recovery worth
     */
    public Arrival began(float worth) {
        this.turned = List.of();
        Optional<Effect> had = this.live.find(EffectKind.HEAL);
        this.live.consume(EffectKind.HEAL);
        return had.map(heal -> this.heal(heal, worth)).orElseGet(Arrival::nothing);
    }

    /** One tick of every turned heal's clock. */
    public void tick() {
        if (!this.turned.isEmpty()) {
            this.turned = List.copyOf(SourceShares.retimed(this.turned, ticks -> ticks - 1));
        }
    }

    private Arrival shield(Effect shield) {
        int units = Math.round(shield.shieldRemaining());
        Turn turn = this.health(units);
        return new Arrival(Optional.of(shield.kind()), turn, turn.struck() < units
                ? Optional.of(shield.withDynamics(shield.shieldPool().weakened(turn.struck() / (float) units))) : Optional.empty());
    }

    /** It strikes for what it adds to the heals turned before; what the pool could not take is shorter in proportion. */
    private Arrival heal(Effect heal, float worth) {
        long before = left(this.turned);
        this.turned = List.copyOf(SourceShares.joined(this.turned, heal.healShares()));
        long adds = left(this.turned) - before;
        int units = Math.round(adds * worth);
        Turn turn = this.health(units);
        if (turn.struck() >= units) {
            return new Arrival(Optional.of(heal.kind()), turn, Optional.empty());
        }
        float landing = (units - turn.struck()) / (float) units * adds / left(heal.healShares());
        return new Arrival(Optional.of(heal.kind()), turn, Optional.of(heal.withDurationScaledBy(landing)));
    }

    /** Spends {@code hex} on {@code units}; one with nothing left ends, and the heals it turned are forgotten with it. */
    private Turn spent(Effect hex, int units) {
        EffectDynamics.Taking taking = poolOf(hex).taking(units);
        this.live.consume(hex.kind());
        taking.after().map(hex::withDynamics).ifPresentOrElse(this.live::apply, () -> this.turned = List.of());
        return new Turn(hex.kind(), taking.struck(), hex.sink(), taking.after().isEmpty());
    }

    private static EffectDynamics.TurnPool poolOf(Effect hex) {
        return switch (hex.dynamics()) {
            case EffectDynamics.TurnPool pool -> pool;
            case EffectDynamics.OneClock _, EffectDynamics.Shares _ ->
                    throw new IllegalStateException(hex.kind() + " holds no pool to turn a restore with");
        };
    }

    /** What {@code shares} have left to give, in damage units: one that lasts until ended has no whole, so its one tick. */
    private static long left(List<HealShare> shares) {
        long sum = 0L;
        for (HealShare share : shares) {
            long ticks = share.remainingTicks() == Effect.LASTING_TICKS ? 1L : share.remainingTicks();
            sum += share.perTick() * ticks;
        }
        return sum;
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

        static Arrival nothing() {
            return new Arrival(Optional.empty(), Turn.none(), Optional.empty());
        }

        static Arrival untouched(Effect effect) {
            return new Arrival(Optional.empty(), Turn.none(), Optional.of(effect));
        }
    }
}
