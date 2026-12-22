package td.ui.enemy;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.GameEngine;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;
import td.util.RandomSource;
import td.util.TickRate;
import td.world.GameHost;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Who walks in each look, for the tools that measure one: the enemy with the most ranks among those the game draws so,
 * its lowest and highest rank, how large each is on the game's own board and how fast it walks. Lab code.
 */
final class EnemyLadders {

    private EnemyLadders() {
    }

    /** One look's enemy: its body radius in board pixels and its speed in board pixels a second, at both ends of its ranks. */
    record Ladder(EnemyLook look, String enemy, RankLook low, RankLook high, float lowRadius, float highRadius, double lowSpeed,
                  double highSpeed) {

        String name() {
            return this.look.name().toLowerCase(Locale.ROOT);
        }
    }

    /** Every look an enemy that is no boss is drawn as. */
    static List<Ladder> ofEnemies() {
        return all().stream().filter(ladder -> !EnemyBodyLooks.bosses().contains(ladder.look())).toList();
    }

    /** Every look an enemy is drawn as, in the order of {@link EnemyLook}. */
    static List<Ladder> all() {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.WARN);
        Map<EnemyLook, Ladder> ladders = new EnumMap<>(EnemyLook.class);
        Map<EnemyLook, Integer> ranks = new EnumMap<>(EnemyLook.class);
        for (LevelDefinition level : new BuiltInLevelCatalog().levels()) {
            GameEngine engine = new GameEngine(GameHost.noOp(), RandomSource.seeded(1));
            engine.loadLevel(level);
            EnemyCatalog catalog = engine.getGameWorld().getEnemyCatalog();
            for (String id : catalog.ids()) {
                RankedEnemy enemy = catalog.ranked(id);
                // As a Boss a kind may wear a body of its own.
                for (EnemyLook look : ranksOf(enemy).stream().map(rank -> lookOf(enemy, rank)).distinct().toList()) {
                    List<Rank> worn = ranksOf(enemy).stream().filter(rank -> lookOf(enemy, rank) == look)
                            .filter(rank -> rank != Rank.BOSS || enemy.isUnique() || EnemyBodyLooks.bosses().contains(look)).toList();
                    if (worn.size() > ranks.getOrDefault(look, 0)) {
                        ranks.put(look, worn.size());
                        ladders.put(look, ladder(look, enemy, worn, engine.getGameWorld()));
                    }
                }
            }
        }
        return List.copyOf(ladders.values());
    }

    /** The looks among {@code args}, or every one when none is named. */
    static List<Ladder> named(String[] args) {
        List<String> looks = Arrays.stream(args).filter(arg -> !arg.contains("=")).flatMap(arg -> Stream.of(arg.split(",")))
                .map(name -> name.toUpperCase(Locale.ROOT)).toList();
        return all().stream().filter(ladder -> looks.isEmpty() || looks.contains(ladder.look().name())).toList();
    }

    static double number(String[] args, String name, double usual) {
        return Arrays.stream(args).filter(arg -> arg.startsWith(name + "=")).findFirst()
                .map(arg -> Double.parseDouble(arg.substring(name.length() + 1))).orElse(usual);
    }

    private static EnemyLook lookOf(RankedEnemy enemy, Rank rank) {
        return EnemyFrameBuilder.lookFor(enemy.definitionFor(rank).archetype());
    }

    private static Ladder ladder(EnemyLook look, RankedEnemy enemy, List<Rank> ranks, GameWorld world) {
        Rank low = ranks.getFirst();
        Rank high = ranks.getLast();
        return new Ladder(look, enemy.id(), EnemyBodyFrameBuilder.rankOf(low), EnemyBodyFrameBuilder.rankOf(high),
                radius(enemy, low, world), radius(enemy, high, world), speed(enemy, low), speed(enemy, high));
    }

    private static float radius(RankedEnemy enemy, Rank rank, GameWorld world) {
        return world.getEnemyCatalog().spawn(enemy.id(), world, 0, 1, 0, rank).getBodyScale();
    }

    private static double speed(RankedEnemy enemy, Rank rank) {
        return enemy.definitionFor(rank).baseSpeed() * TickRate.TICKS_PER_SECOND;
    }

    private static List<Rank> ranksOf(RankedEnemy enemy) {
        return Arrays.stream(Rank.values()).filter(rank -> enemy.effectiveRank(rank) == rank).toList();
    }
}
