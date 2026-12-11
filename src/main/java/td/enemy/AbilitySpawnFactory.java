package td.enemy;

import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Builds the mobs a spawn ability creates: at the caster's position or as far ahead of or behind it on its path as the
 * ability says, at its rank unless the ability fixes one, held to the top of the spawned enemy's own ladder, each member delayed
 * by the shape's spacing so they don't stack. A caster that takes no lives on a leak spawns ones that take none either,
 * and its wave's pay holds for what it spawns. What it spawns remembers who called it.
 */
final class AbilitySpawnFactory {

    /** How far behind another each body of a squad comes, in slots. */
    private static final float SQUAD_SLOTS = 1.6f;

    private AbilitySpawnFactory() {
    }

    static List<DefinedEnemyMob> build(GameWorld world, DefinedEnemyMob caster, SpawnEnemiesAction spawn, int gameTime) {
        RankedEnemy ranked = world.getEnemyCatalog().ranked(spawn.definitionId());
        Rank rank = ranked.effectiveRank(spawn.rank().orElse(caster.getRank()));
        AbilitySpawnShape shape = spawn.shape();
        EnemyDefinition definition = asHarmlessAs(caster, ranked.definitionFor(rank));
        int health = Math.round(definition.baseHealth() * shape.healthMultiplier());
        int price = Math.round(definition.price() * shape.bountyMultiplier());
        // What it hatches into is called by whoever called it: to them it is the same body.
        OptionalLong caller = spawn.consumesSelf() ? caster.caller() : OptionalLong.of(caster.id());
        double ahead = spawn.aheadCells() * world.getBoard().scale();
        return IntStream.range(0, shape.members())
                .mapToObj(i -> {
                    SpawnParameters spawnParameters = SpawnParameters.of(i * shape.delaySpacingSlots(), definition.baseSpeed(),
                            health, price, shape.sizeMultiplier(), 1f, new Vec2(0, 0), laneOf(caster, definition))
                            .withPay(caster.pay()).withCaller(caller);
                    DefinedEnemyMob spawned = new DefinedEnemyMob(definition, world,
                            sized(spawnParameters, shape, caster), rank);
                    place(spawned, caster);
                    if (ahead != 0) {
                        spawned.shoveAlong(ahead);
                    }
                    spawned.moments().record(Moment.ABILITY_SPAWN, gameTime);
                    return spawned;
                })
                .toList();
    }

    /** Puts {@code born} where {@code caster} stands: as far on the same way, or at that spot of the lane if it walks another. */
    private static void place(DefinedEnemyMob born, DefinedEnemyMob caster) {
        if (born.definition().way().equals(caster.definition().way())) {
            born.motion().startWhere(caster.motion());
        } else {
            double from = hauntedBy(caster).map(here -> here.ground().from()).orElse(0.0);
            born.jumpToDistance(from + caster.appearance().walkedInPiece());
        }
    }

    /** The lane one of {@code definition} born of {@code caster} walks. */
    private static int laneOf(DefinedEnemyMob caster, EnemyDefinition definition) {
        return definition.way().equals(caster.definition().way()) ? caster.pathIndex()
                : hauntedBy(caster).map(HauntedStretch::lane).orElse(caster.pathIndex());
    }

    /** The stretch {@code caster} is on; empty for one that walks its lane whole. */
    private static Optional<HauntedStretch> hauntedBy(DefinedEnemyMob caster) {
        List<HauntedStretch> stretches = caster.abilities().haunt().stretches();
        return stretches.isEmpty() ? Optional.empty() : Optional.of(stretches.get(caster.appearance().piece()));
    }

    /** Those {@code caster} sends in its place, on the board at once in a row along its path round where it stands. */
    static List<DefinedEnemyMob> inPlace(GameWorld world, DefinedEnemyMob caster, SendInPlaceAction sending, int gameTime) {
        List<DefinedEnemyMob> others = build(world, caster, sending.sent(), gameTime);
        double apart = sending.apartCells() * world.getBoard().scale();
        double first = -apart * (others.size() - 1) / 2;
        for (int i = 0; i < others.size(); i++) {
            others.get(i).shoveAlong(first + i * apart);
        }
        return others;
    }

    private static SpawnParameters sized(SpawnParameters spawn, AbilitySpawnShape shape, DefinedEnemyMob caster) {
        return shape.sizedByCaster()
                ? spawn.withFinalHealth(Math.max(1, Math.round(caster.getMaxHealthPoints() * shape.healthMultiplier())))
                : spawn;
    }

    /** The next body of {@code march}, where its caster's lane begins. */
    static DefinedEnemyMob march(GameWorld world, DefinedEnemyMob caster, MarchAction march, int called) {
        RankedEnemy ranked = world.getEnemyCatalog().ranked(march.definitionId());
        Rank rank = ranked.effectiveRank(march.rankAfter(called));
        EnemyDefinition definition = asHarmlessAs(caster, ranked.definitionFor(rank));
        return new DefinedEnemyMob(definition, world,
                SpawnParameters.atSlot(0, definition.baseSpeed(), definition.baseHealth(), 0, caster.pathIndex())
                        .calledBy(caster.id()), rank);
    }

    /** The bodies of {@code squad}, one behind another from where its caster's lane begins. */
    static List<DefinedEnemyMob> squad(GameWorld world, DefinedEnemyMob caster, SquadAction squad) {
        RankedEnemy ranked = world.getEnemyCatalog().ranked(squad.definitionId());
        Rank rank = ranked.effectiveRank(squad.rank());
        EnemyDefinition definition = asHarmlessAs(caster, ranked.definitionFor(rank));
        int health = Math.max(1, Math.round(caster.getMaxHealthPoints() * squad.healthShare()));
        float slot = SQUAD_SLOTS * SpawnParameters.DEFAULT_DELAY_TICKS_PER_SLOT / definition.baseSpeed();
        return IntStream.range(0, squad.members())
                .mapToObj(i -> SpawnParameters.afterTicks(squad.warnedTicks() + i * slot, health, 0, 1f, 1f, new Vec2(0, 0),
                        caster.pathIndex()).withFinalHealth(health).calledBy(caster.id()))
                .map(spawn -> new DefinedEnemyMob(definition, world, spawn, rank))
                .toList();
    }

    /**
     * The two bodies {@code caster} breaks into, both on the board at once so either may be hit or shielded. One is thrown
     * ahead, at most half the way that is left, and the other back, each the further the less far the other could go.
     */
    static List<DefinedEnemyMob> split(GameWorld world, DefinedEnemyMob caster, SplitAction split, int gameTime) {
        EnemyDefinition definition = asHarmlessAs(caster, world.getEnemyCatalog().get(split.definitionId(), caster.getRank()));
        SplitBirth birth = new SplitBirth(caster, split.healthShare());
        SpawnParameters spawnParameters = SpawnParameters.splitOff(birth, split.sizeShare(), laneOf(caster, definition));
        boolean first = caster.appearance().fight().bodies().stream()
                .noneMatch(body -> body.appearance().phase().cameTo(birth.phase(), gameTime));
        List<DefinedEnemyMob> bodies = Stream.generate(() -> new DefinedEnemyMob(definition, world, spawnParameters, caster.getRank()))
                .limit(2).toList();
        for (DefinedEnemyMob body : bodies) {
            place(body, caster);
            body.appearance().phase().bornAt(gameTime, first, world.phaseTurn());
        }
        double apart = split.apartCells() * world.getBoard().scale();
        double most = bodies.getFirst().distanceToExit() / 2;
        double ahead = bodies.getFirst().motion().throwBy(Math.min(apart / 2, most));
        double back = bodies.getLast().motion().throwBy(ahead - apart);
        bodies.getFirst().motion().throwBy(Math.min(apart + back, most) - ahead);
        return bodies;
    }

    /** What rises as {@code caster} goes: one on every cell of the misty stretches, and the last where it stands. */
    static List<DefinedEnemyMob> haunt(GameWorld world, DefinedEnemyMob caster, HauntAction haunt, int gameTime) {
        MobHaunt haunted = caster.abilities().haunt();
        HauntedStretch here = haunted.stretches().get(caster.appearance().piece());
        double cell = world.getBoard().scale();
        Stream<DefinedEnemyMob> misty = haunted.rise(gameTime).stream()
                .flatMap(stretch -> IntStream.range(0, Math.max(1, (int) Math.round(stretch.length() / cell)))
                        .mapToObj(i -> risen(world, caster, haunt, stretch, Math.min((i + 0.5) * cell, stretch.length()))))
                .limit(haunt.most());
        List<DefinedEnemyMob> bodies = Stream.concat(misty,
                Stream.of(risen(world, caster, haunt, here, caster.appearance().walkedInPiece()))).toList();
        bodies.forEach(body -> body.moments().record(Moment.ABILITY_SPAWN, gameTime));
        return bodies;
    }

    private static DefinedEnemyMob risen(GameWorld world, DefinedEnemyMob caster, HauntAction haunt, HauntedStretch on, double distance) {
        RankedEnemy ranked = world.getEnemyCatalog().ranked(haunt.definitionId());
        Rank rank = ranked.effectiveRank(haunt.rank());
        EnemyDefinition definition = asHarmlessAs(caster, ranked.definitionFor(rank));
        DefinedEnemyMob body = new DefinedEnemyMob(definition, world,
                SpawnParameters.atSlot(0, definition.baseSpeed(), definition.baseHealth(), 0, on.lane())
                        .withFinalHealth(Math.max(1, Math.round(caster.getMaxHealthPoints() * haunt.healthShare())))
                        .calledBy(caster.id()), rank);
        body.jumpToDistance(on.ground().from() + distance);
        return body;
    }

    private static EnemyDefinition asHarmlessAs(DefinedEnemyMob caster, EnemyDefinition definition) {
        return caster.livesOnLeak() == 0 ? definition.withLivesOnLeak(0) : definition;
    }
}
