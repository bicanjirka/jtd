package td.balance;

import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.MobMoments.Moment;
import td.util.ThreadConfined;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Adds up what the enemies of one play did themselves: the effects they carried and started, and what they cast. */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class EnemyActivityTally {

    // Keyed by identity, as the recorder's roster: a corpse stays on the board through its fade.
    private final Map<EnemyMob, Set<EffectKind>> effectsHeld = new IdentityHashMap<>();
    private final Map<EnemyMob, Integer> lastCastTick = new IdentityHashMap<>();
    private final Map<EffectKind, Long> effectTicks = new EnumMap<>(EffectKind.class);
    private final Map<EffectKind, Integer> effectStarts = new EnumMap<>(EffectKind.class);
    private final Map<String, Integer> casts = new LinkedHashMap<>();

    private long enemyTicks;

    /** Call when a round starts: the enemies of the last one are gone. */
    void roundStarted() {
        this.effectsHeld.clear();
        this.lastCastTick.clear();
    }

    /** Call the first tick {@code mob} is seen: counts it as cast if an ability brought it onto the board. */
    void arrived(EnemyMob mob, PlayRecord.Foe foe, int tick) {
        if (mob.accept(defined -> defined.moments().ticksSince(Moment.ABILITY_SPAWN, tick)).isPresent()) {
            this.casts.merge(PlayRecord.Watch.spawnKey(foe.kind()), 1, Integer::sum);
        }
    }

    /** Counts the effects {@code mob} carries and starts, and an ability it cast this tick, death casts included. */
    void watch(EnemyMob mob, PlayRecord.Foe foe) {
        if (mob.isInactive()) {
            return;
        }
        Set<EffectKind> held = mob.activeEffectKinds();
        if (!mob.isDead()) {
            this.enemyTicks++;
            held.forEach(kind -> this.effectTicks.merge(kind, 1L, Long::sum));
        }
        Set<EffectKind> before = this.effectsHeld.getOrDefault(mob, Set.of());
        held.stream().filter(kind -> !before.contains(kind))
                .forEach(kind -> this.effectStarts.merge(kind, 1, Integer::sum));
        this.effectsHeld.put(mob, Set.copyOf(held));
        mob.accept(defined -> defined.moments().lastAbilityCast())
                .filter(cast -> cast.tick() != this.lastCastTick.getOrDefault(mob, -1))
                .ifPresent(cast -> {
                    this.lastCastTick.put(mob, cast.tick());
                    this.casts.merge(PlayRecord.Watch.castKey(LevelKinds.kindKey(foe.kind(), foe.rank()), cast.kind()),
                            1, Integer::sum);
                });
    }

    PlayRecord.EffectUse effectUse() {
        return new PlayRecord.EffectUse(this.enemyTicks, this.effectTicks, this.effectStarts);
    }

    Map<String, Integer> casts() {
        return new LinkedHashMap<>(this.casts);
    }
}
