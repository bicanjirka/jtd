package td.enemy;

import td.effect.EffectKind;
import td.enemy.MobMoments.Moment;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * The candles of one mob: each different kind of effect that {@link EffectKind#weakens() weakens} it lights one, the
 * kind it has had longest first, and puts it out as it ends. None lights while a shield holds on the mob. Once every one
 * is lit they all go out, which the trigger of {@link CandleRule#lit} answers.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobCandles implements MobMechanic {

    private final CandleRule rule;
    private final List<Candle> candles;

    private Optional<EffectKind> waiting = Optional.empty();
    private int readyAt;
    private int outUntil;
    private boolean over;

    MobCandles(CandleRule rule) {
        this.rule = rule;
        this.candles = new ArrayList<>(Collections.nCopies(rule.count(), Candle.unlit()));
    }

    /** One candle: the kind that lit it, empty while it is out, and the tick it last lit or went out. */
    public record Candle(Optional<EffectKind> kind, int since) {

        private static Candle unlit() {
            return new Candle(Optional.empty(), 0);
        }

        public boolean isLit() {
            return this.kind.isPresent();
        }
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        if (this.over) {
            return;
        }
        this.waiting = Optional.empty();
        this.over = mob.life().phase().reached() >= this.rule.overInPhase();
        if (this.over) {
            return;
        }
        Set<EffectKind> active = mob.activeEffectKinds();
        this.candles.replaceAll(candle -> candle.kind().isPresent() && !active.contains(candle.kind().get())
                ? new Candle(Optional.empty(), gameTime) : candle);
        if (gameTime < this.outUntil || active.contains(EffectKind.SHIELD)) {
            return;
        }
        this.waiting = mob.moments().inGainedOrder(active).stream()
                .filter(kind -> kind.weakens() && !this.isLitBy(kind)).findFirst();
        if (this.waiting.isPresent() && gameTime >= this.readyAt) {
            this.light(this.waiting.get(), gameTime);
            if (this.lit() == this.rule.count()) {
                this.candles.replaceAll(_ -> new Candle(Optional.empty(), gameTime));
                this.outUntil = gameTime + this.rule.outTicks();
                mob.moments().record(Moment.CANDLES_LIT, gameTime);
            }
        }
    }

    private void light(EffectKind kind, int gameTime) {
        this.candles.set(this.nextToLight(), new Candle(Optional.of(kind), gameTime));
        this.readyAt = gameTime + this.rule.restTicks();
        this.waiting = Optional.empty();
    }

    private boolean isLitBy(EffectKind kind) {
        for (Candle candle : this.candles) {
            if (candle.kind().isPresent() && candle.kind().get() == kind) {
                return true;
            }
        }
        return false;
    }

    /** Every candle, as it stands now, or as it stood when they were over. */
    public List<Candle> all() {
        return List.copyOf(this.candles);
    }

    /** The tick the newest of those that burn was lit; empty while none does. */
    public OptionalInt newestLitAt() {
        OptionalInt newest = OptionalInt.empty();
        for (Candle candle : this.candles) {
            if (candle.isLit() && (newest.isEmpty() || candle.since() > newest.getAsInt())) {
                newest = OptionalInt.of(candle.since());
            }
        }
        return newest;
    }

    /** How many are lit. */
    public int lit() {
        int lit = 0;
        for (Candle candle : this.candles) {
            lit += candle.isLit() ? 1 : 0;
        }
        return lit;
    }

    /** Whether they are over for good, however they stand. */
    public boolean isOver() {
        return this.over;
    }

    /** The kind that lights the next candle, if one waits for it. */
    public Optional<EffectKind> waiting() {
        return this.waiting;
    }

    /** Which candle lights next: the first that is out. */
    public int nextToLight() {
        int next = 0;
        while (next < this.candles.size() - 1 && this.candles.get(next).isLit()) {
            next++;
        }
        return next;
    }

    /** How near the next candle is to being free to light, 0 to 1. */
    public float readiness(double gameTime) {
        int rest = this.rule.restTicks();
        return rest == 0 ? 1f : Math.clamp(1f - (float) (this.readyAt - gameTime) / rest, 0f, 1f);
    }

    /** How much of the time they stay out once all were lit has passed, 0 to 1. */
    public float recovery(double gameTime) {
        int out = this.rule.outTicks();
        return out == 0 ? 1f : Math.clamp(1f - (float) (this.outUntil - gameTime) / out, 0f, 1f);
    }

    @Override
    public Optional<TraitEntry> traitEntry(DefinedEnemyMob mob) {
        TraitEntry entry = TraitEntry.of(TraitTerm.CANDLES, TermText.of(this.lit() + " of " + this.rule.count()
                + " lit: each different kind of debuff or hex on it lights one, at most one every "
                + seconds(this.rule.restTicks()) + ", which goes out as that ends; damage over time, slows, stops and ")
                .plus(EffectKind.REVEALED).plus(" light none, but the ").plus(EffectKind.SCORCHED).plus(" and ")
                .plus(EffectKind.SICKENED).plus(" they leave do; none lights for " + seconds(this.rule.outTicks())
                        + " after the last one did, nor while a ")
                .plus(EffectKind.SHIELD).plus(" holds on it; they are over in phase "
                        + TermNumbers.number(this.rule.overInPhase() + 1)));
        return Optional.of(this.over ? entry.asDormant() : entry);
    }

    private static String seconds(int ticks) {
        return TermNumbers.seconds(ticks / TickRate.TICKS_PER_SECOND);
    }
}
