package td.enemy;

import td.effect.ActiveEffects;
import td.stat.BaseStats;
import td.stat.EnemyStat;
import td.stat.StatView;

import java.util.Arrays;
import java.util.List;

/**
 * Everything a trace needs to check the numbers that follow it: health, every stat, traits and active effects.
 *
 * @param health  in units
 * @param traits  each trait's title
 * @param effects in kind order
 */
public record MobSnapshot(int health, List<StatReading> stats, List<String> traits, List<EffectState> effects) {

    public MobSnapshot {
        stats = List.copyOf(stats);
        traits = List.copyOf(traits);
        effects = List.copyOf(effects);
    }

    /** A mob as it is now: {@code base} is what it was born with, {@code stats} what it resolves to. */
    static MobSnapshot of(int health, BaseStats<EnemyStat> base, StatView stats, List<Trait> traits,
                          ActiveEffects effects) {
        List<StatReading> readings = Arrays.stream(EnemyStat.values())
                .map(stat -> new StatReading(stat, base.value(stat), stats.value(stat))).toList();
        List<String> titles = traits.stream().map(trait -> trait.entry().term().title()).toList();
        return new MobSnapshot(health, readings, titles, List.copyOf(EffectStates.of(effects).values()));
    }

    /** One stat: what the enemy is born with and what it resolves to now. */
    public record StatReading(EnemyStat stat, float base, float value) {
    }
}
