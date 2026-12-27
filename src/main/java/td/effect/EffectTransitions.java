package td.effect;

import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Per mob, the tick each {@link EffectKind} was last gained or lost, diffed between calls.
 */
public final class EffectTransitions {

    private final Map<EffectKind, Integer> gainedTick = new EnumMap<>(EffectKind.class);
    private final Map<EffectKind, Integer> lostTick = new EnumMap<>(EffectKind.class);
    private final EnumSet<EffectKind> previouslyActive = EnumSet.noneOf(EffectKind.class);

    /**
     * Records {@code gameTime} for every kind that appeared or disappeared since the last call.
     * Called once per live tick, after expired effects are removed.
     */
    public void observe(Set<EffectKind> nowActive, int gameTime) {
        for (EffectKind kind : nowActive) {
            if (!this.previouslyActive.contains(kind)) {
                this.gainedTick.put(kind, gameTime);
            }
        }
        for (EffectKind kind : this.previouslyActive) {
            if (!nowActive.contains(kind)) {
                this.lostTick.put(kind, gameTime);
            }
        }
        this.previouslyActive.clear();
        this.previouslyActive.addAll(nowActive);
    }

    /** Whether {@code kind} was active at the last call. */
    public boolean wasActive(EffectKind kind) {
        return this.previouslyActive.contains(kind);
    }

    /** The kinds active at the last call. */
    public Set<EffectKind> lastActive() {
        return EnumSet.copyOf(this.previouslyActive);
    }

    /** {@code kinds} ordered by the tick each was last gained, oldest first, ties in kind order. */
    public List<EffectKind> inGainedOrder(Collection<EffectKind> kinds) {
        return kinds.stream().sorted(Comparator.comparingInt(EffectKind::ordinal))
                .sorted(Comparator.comparingInt(kind -> this.gainedTick.getOrDefault(kind, Integer.MAX_VALUE)))
                .toList();
    }

    /** Empty if never gained. */
    public OptionalInt ticksSinceGained(EffectKind kind, int gameTime) {
        return this.gainedWithin(kind, gameTime, Integer.MAX_VALUE);
    }

    /** How long ago {@code kind} was last gained, if no more than {@code ticks} ago. */
    public OptionalInt gainedWithin(EffectKind kind, int gameTime, int ticks) {
        return within(this.gainedTick, kind, gameTime, ticks);
    }

    /** How long ago {@code kind} was last lost, if no more than {@code ticks} ago. */
    public OptionalInt lostWithin(EffectKind kind, int gameTime, int ticks) {
        return within(this.lostTick, kind, gameTime, ticks);
    }

    /** Builds an answer only inside the window: the frame build asks every kind of every enemy each frame. */
    private static OptionalInt within(Map<EffectKind, Integer> at, EffectKind kind, int gameTime, int ticks) {
        if (!at.containsKey(kind)) {
            return OptionalInt.empty();
        }
        int since = gameTime - at.get(kind);
        return since > ticks ? OptionalInt.empty() : OptionalInt.of(since);
    }
}
