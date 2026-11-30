package td.enemy;

import td.effect.EffectKind;
import td.effect.EffectTransitions;
import td.util.ThreadConfined;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * The tick each {@link Moment} last happened to one mob, when each effect kind was last gained or lost, and its last
 * cast. A moment that happens where no game time is known (a hit lands from another phase of the tick) is marked
 * pending and stamped by the next {@link #capturePending}. So is a death: a tower can kill a mob after the mob's own
 * tick ran, and what fires on death reads the stamp on the tick it is made, so it fires exactly once and never during
 * the fade. Until then the death moment is empty, like any moment that hasn't happened.
 * <p>
 * The mob hands this part out as it is: readers outside the package see only its queries, which the frame build makes
 * for every kind of every enemy, so each takes its window and builds no answer outside it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobMoments {

    private final Map<Moment, Integer> lastTick = new EnumMap<>(Moment.class);
    private final Set<Moment> pending = EnumSet.noneOf(Moment.class);
    private final EffectTransitions effects = new EffectTransitions();

    // Null until the first cast; never exposed as null.
    private AbilityCast lastAbilityCast;

    MobMoments() {
    }

    void markPending(Moment moment) {
        this.pending.add(moment);
    }

    void capturePending(int gameTime) {
        for (Moment moment : this.pending) {
            this.lastTick.put(moment, gameTime);
        }
        this.pending.clear();
    }

    void record(Moment moment, int gameTime) {
        this.lastTick.put(moment, gameTime);
    }

    void recordAbilityCast(CastFamily family, float radius, int gameTime) {
        this.lastAbilityCast = new AbilityCast(family, radius, gameTime);
    }

    /** Stamps every kind gained or lost since the last call; once per live tick, after expired effects are gone. */
    void observeEffects(Set<EffectKind> nowActive, int gameTime) {
        this.effects.observe(nowActive, gameTime);
    }

    /** {@code kinds} ordered by the tick each was last gained, oldest first, ties in kind order. */
    List<EffectKind> inGainedOrder(Collection<EffectKind> kinds) {
        return this.effects.inGainedOrder(kinds);
    }

    /** Empty if it never happened, or is still pending. */
    public OptionalInt ticksSince(Moment moment, int gameTime) {
        Integer tick = this.lastTick.get(moment);
        return tick == null ? OptionalInt.empty() : OptionalInt.of(gameTime - tick);
    }

    /** Empty if {@code kind} was never gained. */
    public OptionalInt ticksSinceEffectGained(EffectKind kind, int gameTime) {
        return this.effects.ticksSinceGained(kind, gameTime);
    }

    /** How long ago {@code kind} was last lost, if no more than {@code ticks} ago. */
    public OptionalInt effectLostWithin(EffectKind kind, int gameTime, int ticks) {
        return this.effects.lostWithin(kind, gameTime, ticks);
    }

    public Optional<AbilityCast> lastAbilityCast() {
        return Optional.ofNullable(this.lastAbilityCast);
    }

    /** What can happen to a mob at a tick. All but {@link #ABILITY_SPAWN} are captured on the mob's next tick. */
    public enum Moment {
        DAMAGE_TAKEN,
        CRITICAL_HIT,
        DODGE,
        /** Health was turned back at once. */
        REWIND,
        /** A hit landed on a shield. */
        SHIELD_HIT,
        /** A hit broke the last shield it met; running out of time isn't breaking. */
        SHIELD_BROKEN,
        /**
         * Recorded once: a dead mob takes no further hits. Stamped on the tick after it, so the fade follows the
         * simulation clock rather than the repaint rate.
         */
        DEATH,
        /** Never stamped on a mob that came from a wave. */
        ABILITY_SPAWN
    }
}
