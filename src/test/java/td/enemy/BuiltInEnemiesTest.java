package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.WorldFixtures;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Rules every built-in enemy keeps, a level's own included. What one enemy is - its stats,
 * abilities and numbers - is content: its mechanics are tested on definitions built in their own
 * tests, and its numbers in the balance report.
 */
class BuiltInEnemiesTest {

    private static final int LIFETIME_TICKS = 300;
    private static final int HELD_UP_TICKS = 6 * LIFETIME_TICKS;
    private static final Damage LETHAL = Damage.physical(1_000_000_000);

    /** The catalog each built-in level plays with: the built-in enemies and its own. */
    private static List<EnemyCatalog> catalogs() {
        List<EnemyCatalog> catalogs = new ArrayList<>();
        for (LevelDefinition level : new BuiltInLevelCatalog().levels()) {
            EnemyCatalog catalog = EnemyCatalog.builtIn();
            level.customEnemies().forEach(catalog::register);
            level.customRankedEnemies().forEach(catalog::register);
            catalogs.add(catalog);
        }
        return catalogs;
    }

    @Test
    void noEnemyGetsWeakerOrPaysLessAsItsRankRises() {
        List<String> problems = new ArrayList<>();

        for (EnemyCatalog catalog : catalogs()) {
            for (String id : catalog.ids()) {
                for (int i = 1; i < Rank.values().length; i++) {
                    EnemyDefinition lower = catalog.get(id, Rank.values()[i - 1]);
                    EnemyDefinition higher = catalog.get(id, Rank.values()[i]);
                    if (higher.baseHealth() < lower.baseHealth() || higher.price() < lower.price()) {
                        problems.add(id + " at " + Rank.values()[i]);
                    }
                }
            }
        }

        assertThat(problems).isEmpty();
    }

    @Test
    void everyEnemyAnAbilityOrAMechanicBringsIsInTheCatalog() {
        List<String> problems = new ArrayList<>();

        for (EnemyCatalog catalog : catalogs()) {
            for (String id : catalog.ids()) {
                for (Rank rank : Rank.values()) {
                    spawnedIds(catalog.get(id, rank)).filter(spawned -> !catalog.contains(spawned))
                            .forEach(spawned -> problems.add(id + " at " + rank + " spawns " + spawned));
                }
            }
        }

        assertThat(problems).isEmpty();
    }

    @Test
    void everyEnemyHasOneRoleSentenceAtEveryRankThatOnlyItsBossMayChange() {
        List<String> problems = new ArrayList<>();

        for (EnemyCatalog catalog : catalogs()) {
            for (String id : catalog.ids()) {
                String first = catalog.get(id, Rank.GRUNT).description();
                for (Rank rank : Rank.values()) {
                    String description = catalog.get(id, rank).description();
                    if (description.isEmpty() || !description.endsWith(".")
                            || rank != Rank.BOSS && !description.equals(first)) {
                        problems.add(id + " at " + rank + ": \"" + description + "\"");
                    }
                }
            }
        }

        assertThat(problems).isEmpty();
    }

    @Test
    void everyEnemyAtEveryRankWalksCastsAndDiesWithoutFailing() {
        for (EnemyCatalog catalog : catalogs()) {
            for (String id : catalog.ids()) {
                for (Rank rank : Rank.values()) {
                    GameWorld world = WorldFixtures.newWorldOnStraightPath(catalog);
                    EnemyDefinition definition = catalog.get(id, rank);
                    EnemyMob mob = catalog.spawn(id, world, 0, definition.baseHealth(), definition.price(), rank);
                    world.enemies().add(mob);

                    live(world, 1, LIFETIME_TICKS);
                    // One that others fight in place of is back once they have fallen.
                    for (EnemyMob other : world.enemies().getEnemies()) {
                        other.doDamage(LETHAL);
                    }
                    live(world, LIFETIME_TICKS + 1, LIFETIME_TICKS + 1);
                    mob.doDamage(LETHAL);
                    live(world, LIFETIME_TICKS + 2, 2 * LIFETIME_TICKS);
                    // One whose health a rule of its fight holds up falls once that rule lets it go.
                    for (int t = 2 * LIFETIME_TICKS + 1; mob.fate() == EnemyInspection.Fate.ALIVE && t <= HELD_UP_TICKS; t++) {
                        mob.doDamage(LETHAL);
                        live(world, t, t);
                    }

                    assertThat(mob.fate()).as(id + " at " + rank).isNotEqualTo(EnemyInspection.Fate.ALIVE);
                }
            }
        }
    }

    private static Stream<String> spawnedIds(EnemyDefinition definition) {
        return Stream.concat(definition.abilities().stream().flatMap(ability -> spawnedIds(ability.action()).stream()),
                definition.fight().mechanics().stream().flatMap(mechanic -> mechanic.brings().stream()));
    }

    private static List<String> spawnedIds(AbilityAction action) {
        return switch (action) {
            case BirthAction birth -> List.of(birth.definitionId());
            case ApplyEffectAction ignored -> List.of();
            case LeaveZoneAction ignored -> List.of();
            case ShoveAlliesAction ignored -> List.of();
            case RestoringAction ignored -> List.of();
            case FreezeNearAction ignored -> List.of();
            case FellCalledAction ignored -> List.of();
            case MechanicAction cast -> cast.mechanic().brings();
        };
    }

    private static void live(GameWorld world, int fromTick, int toTick) {
        for (int t = fromTick; t <= toTick; t++) {
            for (EnemyMob enemy : world.enemies().getEnemies()) {
                enemy.doTick(t);
            }
            world.zones().doTick(t);
        }
    }
}
