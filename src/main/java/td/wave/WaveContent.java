package td.wave;

import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.enemy.SpawnParameters;
import td.util.GameStartupException;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A parsed wave: one {@link WaveSlot} per spawn slot, in order, repeats and brackets expanded, and the spawn
 * delay one slot of spacing is worth. Nothing after the parser knows of a bracket. World-free; {@link Wave} makes it
 * live.
 */
public record WaveContent(List<WaveSlot> spawnSequence, float delayTicksPerSlot) {

    public WaveContent {
        spawnSequence = List.copyOf(spawnSequence);
        if (!(delayTicksPerSlot > 0f) || Float.isInfinite(delayTicksPerSlot)) {
            throw new GameStartupException(
                    "A wave's spawn spacing must be a positive number of ticks, was " + delayTicksPerSlot);
        }
    }

    /** At the default spacing. */
    public WaveContent(List<WaveSlot> spawnSequence) {
        this(spawnSequence, SpawnParameters.DEFAULT_DELAY_TICKS_PER_SLOT);
    }

    /** This wave with every enemy taking {@code lives} if it reaches the end of the path. */
    public WaveContent withLivesOnLeak(int lives) {
        List<WaveSlot> slots = this.spawnSequence.stream().<WaveSlot>map(slot -> switch (slot) {
            case EnemySlot s -> new EnemySlot(s.definition().withLivesOnLeak(lives), s.rank(), s.shape(), s.unique());
            case EmptySlot empty -> empty;
        }).toList();
        return new WaveContent(slots, this.delayTicksPerSlot);
    }

    /** Distinct enemy definitions in first-seen order, without the spacer. */
    public Set<EnemyDefinition> enemySet() {
        Set<EnemyDefinition> set = new LinkedHashSet<>();
        for (WaveSlot slot : this.spawnSequence) {
            switch (slot) {
                case EnemySlot s -> set.add(s.definition());
                case EmptySlot ignored -> {
                }
            }
        }
        return set;
    }

    /** The resolved rank of the slot spawning {@code definition}. */
    public Rank rankFor(EnemyDefinition definition) {
        for (WaveSlot slot : this.spawnSequence) {
            switch (slot) {
                case EnemySlot s -> {
                    if (s.definition().equals(definition)) {
                        return s.rank();
                    }
                }
                case EmptySlot ignored -> {
                }
            }
        }
        throw new IllegalArgumentException("No slot in this wave spawns " + definition.id());
    }

    /** The highest rank any slot spawns at; {@link Rank#GRUNT} for a wave of spacers only. */
    public Rank highestRank() {
        Rank highest = Rank.GRUNT;
        for (WaveSlot slot : this.spawnSequence) {
            switch (slot) {
                case EnemySlot s -> highest = s.rank().compareTo(highest) > 0 ? s.rank() : highest;
                case EmptySlot ignored -> {
                }
            }
        }
        return highest;
    }

    /** What every enemy the slots spawn pays when killed, before anything they spawn in play. */
    public int bounty() {
        int bounty = 0;
        for (WaveSlot slot : this.spawnSequence) {
            switch (slot) {
                case EnemySlot s -> bounty += Arrays.stream(s.shape().bountyShares(s.definition().bounty())).sum();
                case EmptySlot ignored -> {
                }
            }
        }
        return bounty;
    }

    /** Whether any slot spawns a unique enemy. */
    public boolean hasUnique() {
        return this.spawnSequence.stream().anyMatch(slot -> switch (slot) {
            case EnemySlot s -> s.unique();
            case EmptySlot ignored -> false;
        });
    }

    public int enemyCount(EnemyDefinition definition) {
        int count = 0;
        for (WaveSlot slot : this.spawnSequence) {
            switch (slot) {
                case EnemySlot s -> {
                    if (s.definition().equals(definition)) {
                        count += s.shape().members();
                    }
                }
                case EmptySlot ignored -> {
                }
            }
        }
        return count;
    }

    /**
     * Enemies in the wave: every slot's member count, without spacers. The roster's alive count is
     * seeded from this, so a wave clears only when every member is dead.
     */
    public int enemyCount() {
        int count = 0;
        for (WaveSlot slot : this.spawnSequence) {
            switch (slot) {
                case EnemySlot s -> count += s.shape().members();
                case EmptySlot ignored -> {
                }
            }
        }
        return count;
    }
}
