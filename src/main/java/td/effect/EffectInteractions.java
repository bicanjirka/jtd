package td.effect;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The rules by which one active effect acts on another, in one place: what a pool earns while it lasts, what an
 * active kind keeps out, what it makes last longer, and what it makes stronger. A rule is data here, never a condition in {@code ActiveEffects}.
 */
final class EffectInteractions {

    /** A pool to the lasting marks it earns while it lasts. */
    private static final Map<EffectKind, List<EffectKind>> EARNS = new EnumMap<>(Map.of(
            EffectKind.BURN, List.of(EffectKind.SCORCHED),
            EffectKind.POISON, List.of(EffectKind.SICKENED),
            EffectKind.SOULFIRE, List.of(EffectKind.SCORCHED, EffectKind.SICKENED)));

    /** A kind to the kinds that keep it out: they strip nothing already there. */
    private static final Map<EffectKind, Set<EffectKind>> KEPT_OUT_BY = new EnumMap<>(Map.of(
            EffectKind.INVISIBLE, EnumSet.of(EffectKind.REVEALED),
            EffectKind.HEAL, EnumSet.of(EffectKind.WET)));

    /** What the time of a freeze landing on a wet enemy is multiplied by. */
    private static final float WET_FREEZE = 2f;

    /** What every slow on an ambered enemy is multiplied by, the amber's own too. */
    private static final float AMBERED_SLOW = 1.4f;
    /** The most speed a slow made stronger takes: it never turns into a stop. */
    private static final float MOST_SLOW = 0.9f;

    private EffectInteractions() {
    }

    /** What the time of {@code kind} is multiplied by as it lands among the {@code active} kinds. */
    static float lengthening(EffectKind kind, Set<EffectKind> active) {
        return kind == EffectKind.FREEZE && active.contains(EffectKind.WET) ? WET_FREEZE : 1f;
    }

    /** What a slow's share of speed is multiplied by among the {@code active} kinds. */
    static float deepening(Set<EffectKind> active) {
        return active.contains(EffectKind.AMBERED) ? AMBERED_SLOW : 1f;
    }

    /** The share of speed a slow of {@code share} takes among the {@code active} kinds. */
    static float slowAmong(Set<EffectKind> active, float share) {
        return Math.max(share, Math.min(MOST_SLOW, share * deepening(active)));
    }

    /** The lasting marks {@code pool} earns while it lasts; none for any other kind. */
    static List<EffectKind> earnedBy(EffectKind pool) {
        return EARNS.getOrDefault(pool, List.of());
    }

    /** The first of the {@code active} kinds, in kind order, that keeps {@code kind} out. */
    static Optional<EffectKind> keptOutBy(EffectKind kind, Set<EffectKind> active) {
        for (EffectKind other : EffectKind.values()) {
            if (active.contains(other) && KEPT_OUT_BY.getOrDefault(kind, Set.of()).contains(other)) {
                return Optional.of(other);
            }
        }
        return Optional.empty();
    }

    /** Whether one of the {@code active} kinds keeps {@code incoming} out. */
    static boolean blocks(Set<EffectKind> active, EffectKind incoming) {
        return KEPT_OUT_BY.getOrDefault(incoming, Set.of()).stream().anyMatch(active::contains);
    }

    /** Every kind that the {@code active} kinds currently keep out. */
    static Set<EffectKind> blockedBy(Set<EffectKind> active) {
        Set<EffectKind> blocked = EnumSet.noneOf(EffectKind.class);
        KEPT_OUT_BY.forEach((kind, blockers) -> {
            if (blockers.stream().anyMatch(active::contains)) {
                blocked.add(kind);
            }
        });
        return blocked;
    }
}
