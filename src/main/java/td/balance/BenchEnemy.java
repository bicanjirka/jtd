package td.balance;

import td.effect.HealTemplate;
import td.effect.InvisibleTemplate;
import td.effect.ShieldTemplate;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.CastTime;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.HurtSpeedTrait;
import td.enemy.OnFirstDamageTakenTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.RegenerationTrait;
import td.enemy.SelfTarget;
import td.level.LevelDefinition;
import td.stat.DisruptionAura;
import td.wave.WaveScript;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * The enemies the tower bench fights: the Walker, and Walkers with one property each, so that a scenario shows what a
 * tower does about that property and nothing else. They are no enemies of the game and stay as they are when one of
 * those is tuned, which would otherwise move every tower's price. Their strengths are those of the game's enemies that
 * carried the property when they were written; what heals or shields is a share of health, since the bench searches health.
 */
enum BenchEnemy {
    PLAIN("walker") {
        @Override
        EnemyDefinition given(EnemyDefinition walker) {
            return walker;
        }
    },
    ARMORED("armoredDummy") {
        @Override
        EnemyDefinition given(EnemyDefinition walker) {
            return walker.withArmor(50f);
        }
    },
    PLATED("platedDummy") {
        @Override
        EnemyDefinition given(EnemyDefinition walker) {
            return walker.withPlating(35f);
        }
    },
    RESISTANT("resistantDummy") {
        @Override
        EnemyDefinition given(EnemyDefinition walker) {
            return walker.withMagicResist(120f);
        }
    },
    FADING("fadingDummy") {
        @Override
        EnemyDefinition given(EnemyDefinition walker) {
            return walker.withMoreAbilities(List.of(new Ability(AbilityTerm.FADE, new OnFirstDamageTakenTrigger(),
                    new ApplyEffectAction(new InvisibleTemplate(300), new SelfTarget()))));
        }
    },
    HURRYING("hurryingDummy") {
        @Override
        EnemyDefinition given(EnemyDefinition walker) {
            return walker.withMoreTraits(List.of(new HurtSpeedTrait(1.6f)));
        }
    },
    AGILE("agileDummy") {
        @Override
        EnemyDefinition given(EnemyDefinition walker) {
            return walker.withAgility(25f);
        }
    },
    REGENERATING("regeneratingDummy") {
        @Override
        EnemyDefinition given(EnemyDefinition walker) {
            return walker.withMoreTraits(List.of(new RegenerationTrait(0.02f * walker.baseHealth() / walker.healthDivisor())));
        }
    },
    /** Heals itself through a cast short enough that a team seldom breaks it by chance: for a tower that turns or denies the heal. */
    MENDING("mendingDummy") {
        @Override
        EnemyDefinition given(EnemyDefinition walker) {
            return walker.withMoreAbilities(List.of(new Ability(AbilityTerm.RECOVER, new PeriodicTrigger(100),
                    new ApplyEffectAction(HealTemplate.ofHealth(0.15f, 20), new SelfTarget())).withCast(CastTime.walking(20))));
        }
    },
    SHIELDING("shieldingDummy") {
        @Override
        EnemyDefinition given(EnemyDefinition walker) {
            return walker.withMoreAbilities(List.of(new Ability(AbilityTerm.BULWARK, new PeriodicTrigger(100),
                    new ApplyEffectAction(ShieldTemplate.ofHealthUntilBroken(0.15f), new SelfTarget()))));
        }
    },
    JAMMING("jammingDummy") {
        @Override
        EnemyDefinition given(EnemyDefinition walker) {
            return walker.withDisruption(new DisruptionAura(3.6f, 0.35f, 0.7f));
        }
    },
    TENACIOUS("tenaciousDummy") {
        @Override
        EnemyDefinition given(EnemyDefinition walker) {
            return walker.withTenacity(100f);
        }
    };

    private static final String ALONE = "benchmob";
    private static final RankedEnemy WALKER = EnemyCatalog.builtIn().ranked("walker");

    private final String id;

    BenchEnemy(String id) {
        this.id = id;
    }

    /** What a wave script and the enemy stage's sheet call it. */
    String id() {
        return this.id;
    }

    /** {@code walker}, its health settled, with this enemy's one property. */
    abstract EnemyDefinition given(EnemyDefinition walker);

    /** The points of health it has at {@code rank} unless the bench gives it others: a Walker's. */
    static double healthAt(Rank rank) {
        EnemyDefinition walker = WALKER.definitionFor(rank);
        return walker.baseHealth() / (double) walker.healthDivisor();
    }

    /** It as a ladder of its own called {@code called}, each rank of the Walker changed by {@code change} before it gets its property. */
    RankedEnemy ladder(String called, UnaryOperator<EnemyDefinition> change) {
        return WALKER.cloneAs(called, walker -> this.given(change.apply(walker)));
    }

    /** The tower bench's lane with one of it, of {@code health} points and a Veteran Walker in everything else. */
    LevelDefinition alone(int health) {
        return BenchLane.sending(List.of(this.ladder(ALONE, walker -> walker
                .withHealthAndPrice(Math.round(health * walker.healthDivisor()), 0))), WaveScript.underRank(Rank.VETERAN, ALONE));
    }

    /** It with a Walker's health, on a lane's content: what the enemy stage weighs. */
    LevelDefinition content() {
        return EnemyMeter.NO_CONTENT.withCustomRankedEnemies(this == PLAIN ? List.of() : List.of(this.ladder(this.id, UnaryOperator.identity())));
    }
}
