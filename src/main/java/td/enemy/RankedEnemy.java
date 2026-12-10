package td.enemy;

import td.util.GameStartupException;
import td.util.ThreadConfined;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.UnaryOperator;

/**
 * One enemy's rank ladder, authored progressively: each {@link Builder#thenAt} step receives the
 * previous rank's definition, so unchanged parts carry forward. Starts at {@link Rank#GRUNT} and
 * climbs without gaps, a gap or a backward step failing at startup; it need not reach {@link Rank#CHAMPION}. A ladder
 * that grows by a {@link RankGrowth} fills the ranks it does not author up to {@link Rank#CHAMPION}, unless it is
 * {@link #cappedAt capped} lower.
 * <p>
 * The type's own boss is the ladder's last rung ({@link Builder#thenBoss}) and no enemy of its own, so a wave script
 * sends it by its type's id, {@code boss yeti}.
 * <p>
 * Asking for a rank above the ladder's top resolves to that top: {@link #effectiveRank(Rank)} gives it, and a mob asked
 * for there is that rank in full.
 * <p>
 * A {@link #unique} enemy has no ladder: it exists only at {@link Rank#BOSS}, whatever rank is asked for.
 */
public final class RankedEnemy {

    private final String id;
    // EnumMap-backed: cloneAs walks ranks in order.
    private final Map<Rank, EnemyDefinition> definitionsByRank;
    private final Rank highestDefinedRank;
    private final boolean unique;

    private RankedEnemy(String id, Map<Rank, EnemyDefinition> definitionsByRank, Rank highestDefinedRank,
                        boolean unique) {
        this.id = id;
        this.definitionsByRank = definitionsByRank;
        this.highestDefinedRank = highestDefinedRank;
        this.unique = unique;
    }

    /**
     * A one-of-a-kind enemy: {@code boss} at {@link Rank#BOSS}, and no other rank, under a Boss's rules: a kill pays
     * its bounty like any other but scores {@code score} as {@link BossScore} says, and letting it through ends the
     * level, however many lives are left.
     */
    public static RankedEnemy unique(EnemyDefinition boss, int score) {
        return only(underBossRules(boss, score));
    }

    /**
     * A body that a Boss breaks into: a Boss in rank, and only in rank. What it pays and what it takes as it gets
     * through are as {@code body} says.
     */
    static RankedEnemy bossBody(EnemyDefinition body) {
        return only(body);
    }

    private static EnemyDefinition underBossRules(EnemyDefinition boss, int score) {
        return boss.withLivesOnLeak(EnemyDefinition.ALL_LIVES).withBossScore(new BossScore(score));
    }

    private static RankedEnemy only(EnemyDefinition boss) {
        Map<Rank, EnemyDefinition> only = new EnumMap<>(Rank.class);
        only.put(Rank.BOSS, boss);
        return new RankedEnemy(boss.id(), Collections.unmodifiableMap(only), Rank.BOSS, true);
    }

    /** Starts a ladder; a one-rank ladder is complete on its own. */
    public static Builder startingAt(EnemyDefinition grunt) {
        return new Builder(grunt, Optional.empty());
    }

    /**
     * Starts a ladder whose every rank, up to {@link Rank#CHAMPION}, takes its health and bounty from {@code growth}
     * before its own step applies, so a step's {@code withHealthAndPrice} overrides them for its rank alone; a rank
     * without a step is the rank below it, grown.
     */
    public static Builder startingAt(EnemyDefinition grunt, RankGrowth growth) {
        return new Builder(grunt, Optional.of(growth));
    }

    public String id() {
        return this.id;
    }

    /** Whether this enemy exists only at {@link Rank#BOSS}. */
    public boolean isUnique() {
        return this.unique;
    }

    /**
     * The rank a mob asked for at {@code requested} is, in full: the highest authored rank not above it;
     * {@link Rank#BOSS} for a unique enemy.
     */
    public Rank effectiveRank(Rank requested) {
        if (this.unique) {
            return Rank.BOSS;
        }
        return requested.compareTo(this.highestDefinedRank) > 0 ? this.highestDefinedRank : requested;
    }

    /** This ladder without the ranks above {@code top}: a request above it gets {@code top}. */
    public RankedEnemy cappedAt(Rank top) {
        if (this.unique || top.compareTo(this.highestDefinedRank) >= 0) {
            return this;
        }
        Map<Rank, EnemyDefinition> kept = new EnumMap<>(Rank.class);
        this.definitionsByRank.forEach((rank, definition) -> {
            if (rank.compareTo(top) <= 0) {
                kept.put(rank, definition);
            }
        });
        return new RankedEnemy(this.id, Collections.unmodifiableMap(kept), top, false);
    }

    public EnemyDefinition definitionFor(Rank requested) {
        return this.definitionsByRank.get(this.effectiveRank(requested));
    }

    /** Each authored definition once. */
    Collection<EnemyDefinition> authoredDefinitions() {
        return this.definitionsByRank.values();
    }

    /**
     * Clones the whole ladder under {@code newId}, running {@code adjust} over every authored rank.
     * Rank-blind; see {@link #cloneAs(String, BiFunction)} for a rank-aware change.
     */
    public RankedEnemy cloneAs(String newId, UnaryOperator<EnemyDefinition> adjust) {
        return this.cloneAs(newId, (_, definition) -> adjust.apply(definition));
    }

    /**
     * Like {@link #cloneAs(String, UnaryOperator)}, but {@code adjust} also sees the rank. Each
     * rank is adjusted from this ladder's definition, not the previous adjusted clone.
     */
    public RankedEnemy cloneAs(String newId, BiFunction<Rank, EnemyDefinition, EnemyDefinition> adjust) {
        if (this.unique) {
            return only(adjust.apply(Rank.BOSS, this.definitionFor(Rank.BOSS).withId(newId)));
        }
        Iterator<Map.Entry<Rank, EnemyDefinition>> ranks = this.definitionsByRank.entrySet().iterator();
        Map.Entry<Rank, EnemyDefinition> grunt = ranks.next();
        Builder builder = RankedEnemy.startingAt(adjust.apply(grunt.getKey(), grunt.getValue().withId(newId)));
        while (ranks.hasNext()) {
            Map.Entry<Rank, EnemyDefinition> entry = ranks.next();
            Rank rank = entry.getKey();
            EnemyDefinition renamed = entry.getValue().withId(newId);
            builder.step(rank, _ -> adjust.apply(rank, renamed));
        }
        return builder.build();
    }

    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    public static final class Builder {

        private final String id;
        private final EnemyDefinition grunt;
        private final Optional<RankGrowth> growth;
        private final Map<Rank, EnemyDefinition> definitionsByRank = new EnumMap<>(Rank.class);
        private Rank highestSoFar = Rank.GRUNT;

        private Builder(EnemyDefinition grunt, Optional<RankGrowth> growth) {
            this.id = grunt.id();
            this.grunt = grunt;
            this.growth = growth;
            this.definitionsByRank.put(Rank.GRUNT, grunt);
        }

        /**
         * Authors {@code next} as a change to the current highest rank. Ranks must be added in
         * order, one step at a time, except that a growing ladder grows the ranks it skips unchanged. A ladder stops at
         * {@link Rank#CHAMPION}, but for its {@link #thenBoss boss}.
         */
        public Builder thenAt(Rank next, UnaryOperator<EnemyDefinition> change) {
            if (next == Rank.BOSS) {
                throw new GameStartupException("Enemy '" + this.id + "' authors a BOSS step - a ladder tops out at"
                        + " CHAMPION, and its boss is authored with thenBoss");
            }
            return this.step(next, change);
        }

        /**
         * Authors the type's own boss as a change to its Champion, under a Boss's rules as {@link #unique} gives them.
         * It is the last step.
         */
        public Builder thenBoss(int score, UnaryOperator<EnemyDefinition> change) {
            return this.step(Rank.BOSS, champion -> underBossRules(change.apply(champion), score));
        }

        private Builder step(Rank next, UnaryOperator<EnemyDefinition> change) {
            while (this.growth.isPresent() && next.ordinal() > this.highestSoFar.ordinal() + 1) {
                this.step(Rank.values()[this.highestSoFar.ordinal() + 1], UnaryOperator.identity());
            }
            if (next.ordinal() != this.highestSoFar.ordinal() + 1) {
                throw new GameStartupException("Enemy '" + this.id + "' must author " + next
                        + " immediately after " + this.highestSoFar + " - ranks are authored contiguously"
                        + " from GRUNT, one step at a time");
            }
            EnemyDefinition definition = change.apply(this.grown(this.definitionsByRank.get(this.highestSoFar), next));
            if (!definition.id().equals(this.id)) {
                throw new GameStartupException("Enemy '" + this.id + "'s rank step for " + next
                        + " changed its id to '" + definition.id() + "' - a rank step may not change identity");
            }
            this.definitionsByRank.put(next, definition);
            this.highestSoFar = next;
            return this;
        }

        public RankedEnemy build() {
            while (this.growth.isPresent() && this.highestSoFar.compareTo(Rank.CHAMPION) < 0) {
                this.step(Rank.values()[this.highestSoFar.ordinal() + 1], UnaryOperator.identity());
            }
            // Not Map.copyOf: it does not keep EnumMap's rank order.
            return new RankedEnemy(this.id, Collections.unmodifiableMap(new EnumMap<>(this.definitionsByRank)),
                    this.highestSoFar, false);
        }

        private EnemyDefinition grown(EnemyDefinition previous, Rank rank) {
            return this.growth.filter(_ -> rank != Rank.BOSS)
                    .map(g -> previous.withHealthAndPrice(g.healthAt(this.grunt.baseHealth(), rank),
                            g.bountyAt(this.grunt.price(), rank)))
                    .orElse(previous);
        }
    }
}
