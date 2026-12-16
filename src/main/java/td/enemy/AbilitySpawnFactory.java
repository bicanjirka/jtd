package td.enemy;

import td.enemy.MobMoments.Moment;
import td.path.ArcLengthPath;
import td.path.Lane;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.IntToDoubleFunction;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Builds the mobs a spawn ability creates: at the caster's position or as far ahead of or behind it on its path as the
 * ability says, at its rank unless the ability fixes one, held to the top of the spawned enemy's own ladder, each member delayed
 * by the shape's spacing so they don't stack. A caster that takes no lives on a leak spawns ones that take none either,
 * a called one that pays nothing spawns ones that pay nothing, and its wave's pay holds for what it spawns. What it spawns remembers who called it.
 */
final class AbilitySpawnFactory {

    /** How far behind another each body of a squad comes, in slots. */
    private static final float SQUAD_SLOTS = 1.6f;
    /** How far behind another each body one march call brings comes, in slots: close, as of one birth. */
    private static final float MARCH_SLOTS = 0.5f;

    private AbilitySpawnFactory() {
    }

    static List<DefinedEnemyMob> build(GameWorld world, DefinedEnemyMob caster, SpawnEnemiesAction spawn, int gameTime) {
        return build(world, caster, spawn, gameTime, UnaryOperator.identity());
    }

    /** As {@link #build(GameWorld, DefinedEnemyMob, SpawnEnemiesAction, int)}, each of a kind changed by {@code grown}. */
    private static List<DefinedEnemyMob> build(GameWorld world, DefinedEnemyMob caster, SpawnEnemiesAction spawn,
                                               int gameTime, UnaryOperator<EnemyDefinition> grown) {
        Breed breed = Breed.of(world, caster, spawn.definitionId(), spawn.rank().orElse(caster.getRank())).grown(grown);
        AbilitySpawnShape shape = spawn.shape();
        EnemyDefinition definition = breed.definition();
        int health = Math.round(definition.baseHealth() * shape.healthMultiplier());
        // What a called body that pays nothing brings pays and scores nothing either, or calling it would be a farm.
        int price = caster.caller().isPresent() && caster.getBounty() == 0 ? 0 : Math.round(definition.price() * shape.bountyMultiplier());
        // What it hatches into is called by whoever called it: to them it is the same body.
        OptionalLong caller = spawn.consumesSelf() ? caster.caller() : OptionalLong.of(caster.id());
        double ahead = spawn.aheadCells() * world.getBoard().scale();
        return IntStream.range(0, shape.members())
                .mapToObj(i -> {
                    SpawnParameters spawnParameters = SpawnParameters.of(i * shape.delaySpacingSlots(), definition.baseSpeed(),
                            health, price, shape.sizeMultiplier(), 1f, new Vec2(0, 0), laneOf(caster, definition))
                            .withPay(caster.pay()).withCaller(caller);
                    DefinedEnemyMob spawned = breed.born(world, sized(world, spawnParameters, spawn, definition, caster));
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
        if (born.definition().fight().way().equals(caster.definition().fight().way())) {
            born.motion().startWhere(caster.motion());
        } else {
            double from = hauntedBy(caster).map(here -> here.ground().from()).orElse(0.0);
            born.jumpToDistance(from + caster.motion().walkedInPiece());
        }
    }

    /** The lane one of {@code definition} born of {@code caster} walks. */
    private static int laneOf(DefinedEnemyMob caster, EnemyDefinition definition) {
        return definition.fight().way().equals(caster.definition().fight().way()) ? caster.pathIndex()
                : hauntedBy(caster).map(HauntedStretch::lane).orElse(caster.pathIndex());
    }

    /** The stretch {@code caster} is on; empty for one that walks its lane whole. */
    private static Optional<HauntedStretch> hauntedBy(DefinedEnemyMob caster) {
        return caster.mechanics().find(MobHaunt.class).filter(haunt -> !haunt.stretches().isEmpty())
                .map(haunt -> haunt.stretches().get(caster.motion().piece()));
    }

    /**
     * What {@code spawn} brings, each laid along {@code caster}'s course as far ahead of it as {@code cellsAhead} says by
     * its number, the first being 0, negative behind; bunched where the course begins or ends.
     */
    static List<DefinedEnemyMob> laidOut(GameWorld world, DefinedEnemyMob caster, SpawnEnemiesAction spawn,
                                         IntToDoubleFunction cellsAhead, int gameTime) {
        List<DefinedEnemyMob> bodies = build(world, caster, spawn, gameTime);
        for (int i = 0; i < bodies.size(); i++) {
            bodies.get(i).shoveAlong(cellsAhead.applyAsDouble(i) * world.getBoard().scale());
        }
        return bodies;
    }

    /** Those {@code caster} sends in its place, on the board at once in a row along its path round where it stands. */
    static List<DefinedEnemyMob> inPlace(GameWorld world, DefinedEnemyMob caster, SendInPlaceAction sending, int gameTime) {
        int earlier = caster.life().sentInPlace();
        List<DefinedEnemyMob> others = build(world, caster, sending.sent(), gameTime,
                kind -> sending.hardening().after(kind, earlier));
        double scale = world.getBoard().scale();
        double apart = sending.apartCells() * scale;
        double first = sending.behindCells() == 0f ? -apart * (others.size() - 1) / 2 : -sending.behindCells() * scale;
        double step = sending.behindCells() == 0f ? apart : -apart;
        double rear = Math.min(first, first + step * (others.size() - 1));
        double intoLane = Math.max(0, -(caster.motion().walkedInPiece() + rear));
        for (int i = 0; i < others.size(); i++) {
            others.get(i).shoveAlong(first + i * step + intoLane);
        }
        return others;
    }

    /** {@code born} of {@code spawn}, a body of {@code definition}, with the health its caster gives it, if any. */
    private static SpawnParameters sized(GameWorld world, SpawnParameters born, SpawnEnemiesAction spawn,
                                         EnemyDefinition definition, DefinedEnemyMob caster) {
        AbilitySpawnShape shape = spawn.shape();
        SpawnParameters sized = shape.sizedByCaster()
                ? born.withFinalHealth(Math.max(1, Math.round(shape.sizing().pointsOf(caster) * shape.healthMultiplier())))
                : born;
        Optional<HeirHealth> heir = takesItsPlace(spawn, caster) ? caster.mechanics().find(HeirHealth.class) : Optional.empty();
        return heir.map(health -> sized.withFinalHealth(
                        Math.max(1, health.heirHealth(sized.healthPoints(definition, world.playtestRules().enemyHealthScale())))))
                .orElse(sized);
    }

    /** Whether what {@code spawn} brings takes the place of {@code caster}: it turns into that, or leaves that one body as it dies. */
    private static boolean takesItsPlace(SpawnEnemiesAction spawn, DefinedEnemyMob caster) {
        return spawn.consumesSelf() || caster.isDead() && spawn.shape().members() == 1;
    }

    /**
     * The next body of {@code march}, where its caster's lane begins, {@code inCall} places behind the first that one
     * call brings, so those of one call never stand on one pixel.
     */
    static DefinedEnemyMob march(GameWorld world, DefinedEnemyMob caster, MarchAction march, int called, int inCall) {
        Breed breed = Breed.of(world, caster, march.definitionId(), march.rankAfter(called));
        return breed.born(world, SpawnParameters.atSlot(inCall * MARCH_SLOTS, breed.definition().baseSpeed(),
                breed.definition().baseHealth(), 0, caster.pathIndex()).calledBy(caster.id()));
    }

    /**
     * The bodies of {@code squad}, one behind another from where its caster's lane begins, or from where on the lane its
     * mechanic names it says.
     */
    static List<DefinedEnemyMob> squad(GameWorld world, DefinedEnemyMob caster, SquadAction squad) {
        Optional<SquadLane> named = caster.mechanics().find(SquadLane.class);
        return squad(world, caster, squad, SquadPlace.along(named.map(SquadLane::squadLane).orElse(caster.pathIndex()),
                named.map(SquadLane::squadFrom).orElse(0.0)));
    }

    /**
     * The bodies of {@code squad}, one behind another from {@code place}, with its lane or against it; a body that takes
     * no share of its caster's health has its kind's, as a wave's would.
     */
    static List<DefinedEnemyMob> squad(GameWorld world, DefinedEnemyMob caster, SquadAction squad, SquadPlace place) {
        Breed breed = Breed.of(world, caster, squad.definitionId(), squad.rank());
        Optional<Integer> shared = squad.healthShare().map(share -> Math.max(1, Math.round(caster.getMaxHealthPoints() * share)));
        int health = shared.orElse(breed.definition().baseHealth());
        float slot = SQUAD_SLOTS * SpawnParameters.DEFAULT_DELAY_TICKS_PER_SLOT / breed.definition().baseSpeed();
        return IntStream.range(0, squad.members())
                .mapToObj(i -> SpawnParameters.afterTicks(squad.warnedTicks() + i * slot, health, 0, 1f, 1f, new Vec2(0, 0),
                        place.lane()))
                .map(spawn -> shared.map(spawn::withFinalHealth).orElse(spawn).calledBy(caster.id()))
                .map(spawn -> breed.bornAt(world, spawn, place))
                .toList();
    }

    /**
     * The two bodies {@code caster} breaks into, both on the board at once so either may be hit or shielded. One is thrown
     * ahead, at most half the way that is left, and the other back, each the further the less far the other could go.
     */
    static List<DefinedEnemyMob> split(GameWorld world, DefinedEnemyMob caster, SplitAction split, int gameTime) {
        Breed breed = Breed.of(world, caster, split.definitionId(), caster.getRank());
        SplitBirth birth = new SplitBirth(caster, split.healthShare());
        SpawnParameters spawnParameters = SpawnParameters.splitOff(birth, split.sizeShare(), laneOf(caster, breed.definition()));
        boolean first = caster.life().fight().bodies().stream()
                .noneMatch(body -> body.life().phase().cameTo(birth.phase(), gameTime));
        List<DefinedEnemyMob> bodies = Stream.generate(() -> breed.born(world, spawnParameters)).limit(2).toList();
        for (DefinedEnemyMob body : bodies) {
            place(body, caster);
            body.life().phase().bornAt(gameTime, first, world.phaseTurn());
        }
        double apart = split.apartCells() * world.getBoard().scale();
        double most = bodies.getFirst().distanceToExit() / 2;
        double ahead = bodies.getFirst().motion().throwBy(Math.min(apart / 2, most));
        double back = bodies.getLast().motion().throwBy(ahead - apart);
        bodies.getFirst().motion().throwBy(Math.min(apart + back, most) - ahead);
        return bodies;
    }

    /** What rises as {@code caster} goes: one on every cell of the misty stretches, and the last where it stands. */
    static List<DefinedEnemyMob> haunt(GameWorld world, DefinedEnemyMob caster, MobHaunt haunted, HauntAction haunt,
                                       int gameTime) {
        HauntedStretch here = haunted.stretches().get(caster.motion().piece());
        double cell = world.getBoard().scale();
        Stream<DefinedEnemyMob> misty = haunted.rise(gameTime).stream()
                .flatMap(stretch -> IntStream.range(0, Math.max(1, (int) Math.round(stretch.length() / cell)))
                        .mapToObj(i -> risen(world, caster, haunt, stretch, Math.min((i + 0.5) * cell, stretch.length()))))
                .limit(haunt.most());
        List<DefinedEnemyMob> bodies = Stream.concat(misty,
                Stream.of(risen(world, caster, haunt, here, caster.motion().walkedInPiece()))).toList();
        bodies.forEach(body -> body.moments().record(Moment.ABILITY_SPAWN, gameTime));
        return bodies;
    }

    private static DefinedEnemyMob risen(GameWorld world, DefinedEnemyMob caster, HauntAction haunt, HauntedStretch on, double distance) {
        Breed breed = Breed.of(world, caster, haunt.definitionId(), haunt.rank());
        DefinedEnemyMob body = breed.born(world, breed.onItsOwn(on.lane())
                .withFinalHealth(Math.max(1, Math.round(caster.getMaxHealthPoints() * haunt.healthShare()))).calledBy(caster.id()));
        body.jumpToDistance(on.ground().from() + distance);
        return body;
    }

    /** One of {@code definitionId} at its kind's health, called by {@code caster} and paying nothing, {@code along} lane {@code lane}. */
    static DefinedEnemyMob calledBack(GameWorld world, DefinedEnemyMob caster, String definitionId, int lane, double along) {
        Breed breed = Breed.of(world, caster, definitionId, caster.getRank());
        DefinedEnemyMob body = breed.born(world, breed.onItsOwn(lane).calledBy(caster.id()));
        body.jumpToDistance(along);
        return body;
    }

    /**
     * One of {@code fallen}'s kind, rank, size and pace, called by {@code caster} and paying nothing, standing where
     * {@code fallen} stood {@code ticks} live ticks before it fell, with the health it had then.
     */
    static DefinedEnemyMob standingAgain(GameWorld world, DefinedEnemyMob caster, DefinedEnemyMob fallen, int ticks) {
        DefinedEnemyMob body = new DefinedEnemyMob(fallen.definition(), world,
                fallen.birth().rising(caster.id(), fallen.getMaxHealthPoints()), fallen.getRank());
        body.motion().riseWhere(fallen.motion(), ticks);
        body.life().health().riseWith(fallen.life().health().ticksAgo(ticks));
        return body;
    }

    /** What one born of a caster is. */
    private record Breed(EnemyDefinition definition, Rank rank) {

        /** {@code definitionId} at {@code asked}, held to the top of its own ladder, and as harmless as {@code caster}. */
        private static Breed of(GameWorld world, DefinedEnemyMob caster, String definitionId, Rank asked) {
            RankedEnemy ranked = world.getEnemyCatalog().ranked(definitionId);
            Rank rank = ranked.effectiveRank(asked);
            EnemyDefinition definition = ranked.definitionFor(rank);
            return new Breed(caster.livesOnLeak() == 0 ? definition.withLeakCost(LeakCost.NOTHING) : definition, rank);
        }

        /** One of them alone on lane {@code pathIndex}, with the health of its kind; it pays nothing. */
        private SpawnParameters onItsOwn(int pathIndex) {
            return SpawnParameters.atSlot(0, this.definition.baseSpeed(), this.definition.baseHealth(), 0, pathIndex);
        }

        private Breed grown(UnaryOperator<EnemyDefinition> grown) {
            return new Breed(grown.apply(this.definition), this.rank);
        }

        private DefinedEnemyMob born(GameWorld world, SpawnParameters spawn) {
            return new DefinedEnemyMob(this.definition, world, spawn, this.rank);
        }

        /**
         * One born at {@code place}: against its lane, it walks the lane turned over from there, which the lane itself
         * does not.
         */
        private DefinedEnemyMob bornAt(GameWorld world, SpawnParameters spawn, SquadPlace place) {
            DefinedEnemyMob body = this.born(world, spawn);
            if (place.againstLane()) {
                Lane against = world.level().laneAt(place.lane()).turned();
                double length = against.course().map(ArcLengthPath::totalLength).orElse(0.0);
                body.motion().enterBy(against);
                body.jumpToDistance(Math.clamp(length - place.from(), 0.0, length));
            } else {
                body.jumpToDistance(place.from());
            }
            return body;
        }
    }
}
