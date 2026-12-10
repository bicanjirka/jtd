package td.enemy;

import td.effect.EffectKind;
import td.enemy.MobMoments.Moment;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The candles of one mob: each different kind of effect that {@link EffectKind#weakens() weakens} it lights one, the
 * kind it has had longest first, and puts it out as it ends. None lights while a shield holds on the mob. Once every one
 * is lit they all go out, which a {@link CandlesLitTrigger} answers.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobCandles {

    private final Optional<CandleRule> rule;
    private final List<Candle> candles;

    private Optional<EffectKind> waiting = Optional.empty();
    private int readyAt;
    private int outUntil;
    private boolean over;

    private MobCandles(Optional<CandleRule> rule) {
        this.rule = rule;
        this.candles = new ArrayList<>(Collections.nCopies(rule.map(CandleRule::count).orElse(0), Candle.unlit()));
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

    /** The candles a mob of {@code abilities} keeps: those one of them answers, if any does. */
    static MobCandles of(List<Ability> abilities) {
        return new MobCandles(abilities.stream().map(Ability::trigger).filter(CandlesLitTrigger.class::isInstance)
                .map(CandlesLitTrigger.class::cast).map(CandlesLitTrigger::candles).findFirst());
    }

    /** Once per live tick of {@code mob}, before its abilities. */
    void follow(DefinedEnemyMob mob, int gameTime) {
        if (this.rule.isEmpty() || mob.isDead() || this.over) {
            return;
        }
        CandleRule keeps = this.rule.get();
        this.waiting = Optional.empty();
        this.over = mob.appearance().phase().reached() >= keeps.overInPhase();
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
            this.light(this.waiting.get(), keeps, gameTime);
            if (this.lit() == keeps.count()) {
                this.candles.replaceAll(_ -> new Candle(Optional.empty(), gameTime));
                this.outUntil = gameTime + keeps.outTicks();
                mob.moments().record(Moment.CANDLES_LIT, gameTime);
            }
        }
    }

    private void light(EffectKind kind, CandleRule keeps, int gameTime) {
        this.candles.set(this.nextToLight(), new Candle(Optional.of(kind), gameTime));
        this.readyAt = gameTime + keeps.restTicks();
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

    /** What its candles keep to, if it has any. */
    public Optional<CandleRule> rule() {
        return this.rule;
    }

    /** Every candle, as it stands now, or as it stood when they were over; empty for a mob that keeps none. */
    public List<Candle> all() {
        return List.copyOf(this.candles);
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
        int rest = this.rule.map(CandleRule::restTicks).orElse(0);
        return rest == 0 ? 1f : Math.clamp(1f - (float) (this.readyAt - gameTime) / rest, 0f, 1f);
    }

    /** How much of the time they stay out once all were lit has passed, 0 to 1. */
    public float recovery(double gameTime) {
        int out = this.rule.map(CandleRule::outTicks).orElse(0);
        return out == 0 ? 1f : Math.clamp(1f - (float) (this.outUntil - gameTime) / out, 0f, 1f);
    }
}
