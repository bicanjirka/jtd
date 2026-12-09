package td.enemy;

import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Builds the mobs a spawn ability creates: at the caster's position or as far ahead of it on its path as the ability
 * says, at its rank unless the ability fixes one, held to the top of the spawned enemy's own ladder, each member delayed
 * by the shape's spacing so they don't stack. A caster that takes no lives on a leak spawns ones that take none either,
 * and its wave's pay holds for what it spawns.
 */
final class AbilitySpawnFactory {

    private AbilitySpawnFactory() {
    }

    static List<DefinedEnemyMob> build(GameWorld world, DefinedEnemyMob caster, SpawnEnemiesAction spawn, int gameTime) {
        RankedEnemy ranked = world.getEnemyCatalog().ranked(spawn.definitionId());
        Rank rank = ranked.effectiveRank(spawn.rank().orElse(caster.getRank()));
        AbilitySpawnShape shape = spawn.shape();
        EnemyDefinition baseDefinition = ranked.definitionFor(rank);
        EnemyDefinition definition = caster.livesOnLeak() == 0 ? baseDefinition.withLivesOnLeak(0) : baseDefinition;
        int health = Math.round(definition.baseHealth() * shape.healthMultiplier());
        int price = Math.round(definition.price() * shape.bountyMultiplier());
        double ahead = spawn.aheadCells() * world.getBoard().scale();
        return IntStream.range(0, shape.members())
                .mapToObj(i -> {
                    SpawnParameters spawnParameters = SpawnParameters.of(i * shape.delaySpacingSlots(), definition.baseSpeed(),
                            health, price, shape.sizeMultiplier(), 1f, new Vec2(0, 0), caster.pathIndex())
                            .withPay(caster.pay());
                    DefinedEnemyMob spawned = new DefinedEnemyMob(definition, world, spawnParameters, rank);
                    spawned.spawnAtSamePositionAs(caster);
                    if (ahead > 0) {
                        spawned.shoveAlong(ahead);
                    }
                    spawned.moments().record(Moment.ABILITY_SPAWN, gameTime);
                    return spawned;
                })
                .toList();
    }
}
