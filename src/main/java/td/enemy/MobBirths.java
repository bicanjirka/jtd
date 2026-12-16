package td.enemy;

import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntToDoubleFunction;
import java.util.stream.Collectors;

/** Brings onto the board what an ability calls out of its caster, each observed if its caster is. */
final class MobBirths {

    private MobBirths() {
    }

    /** @param onCast told of a birth its caster is seen to cast, before anything comes of it */
    static void bringForth(DefinedEnemyMob caster, BirthAction birth, GameWorld world, int gameTime, Runnable onCast) {
        switch (birth) {
            case SpawnEnemiesAction spawn -> {
                onCast.run();
                spawn(caster, spawn, world, gameTime);
            }
            case MarchAction march -> march(caster, march, world, onCast);
            case SquadAction squad -> squad(caster, squad, world);
            case SplitAction split -> split(caster, split, world, gameTime);
            case SendInPlaceAction sending -> sendInPlace(caster, sending, world, gameTime);
            case HauntAction haunt -> haunt(caster, haunt, world, gameTime);
        }
    }

    private static void spawn(DefinedEnemyMob caster, SpawnEnemiesAction spawn, GameWorld world, int gameTime) {
        EnemyRoster roster = world.enemies();
        List<DefinedEnemyMob> built = AbilitySpawnFactory.build(world, caster, spawn, gameTime);
        for (DefinedEnemyMob spawned : built) {
            if (spawn.consumesSelf()) {
                caster.markHatched();
                caster.moments().lastAbilityCast().ifPresent(spawned.moments()::inherit);
                roster.replace(caster, spawned);
            } else {
                roster.addBorn(spawned);
            }
        }
        passObservationOn(caster, built, spawn.consumesSelf(), world);
    }

    private static void split(DefinedEnemyMob caster, SplitAction split, GameWorld world, int gameTime) {
        List<DefinedEnemyMob> bodies = AbilitySpawnFactory.split(world, caster, split, gameTime);
        bodies.forEach(world.enemies()::addBorn);
        passObservationOn(caster, bodies, false, world);
    }

    private static void sendInPlace(DefinedEnemyMob caster, SendInPlaceAction sending, GameWorld world, int gameTime) {
        List<DefinedEnemyMob> others = AbilitySpawnFactory.inPlace(world, caster, sending, gameTime);
        others.forEach(world.enemies()::addBorn);
        caster.life().sendsInPlace(others, new ShieldedHomecoming(sending.shieldShare()));
        passObservationOn(caster, others, false, world);
    }

    /** Nothing rises from one that haunts no stretch. */
    private static void haunt(DefinedEnemyMob caster, HauntAction haunt, GameWorld world, int gameTime) {
        caster.mechanics().find(MobHaunt.class).filter(haunted -> !haunted.stretches().isEmpty()).ifPresent(haunted -> {
            List<DefinedEnemyMob> risen = AbilitySpawnFactory.haunt(world, caster, haunted, haunt, gameTime);
            risen.forEach(world.enemies()::addBorn);
            caster.life().sendsInPlace(risen, new LeakedHomecoming(haunt.healPerLeak()));
            passObservationOn(caster, risen, false, world);
        });
    }

    private static void squad(DefinedEnemyMob caster, SquadAction squad, GameWorld world) {
        welcome(caster, AbilitySpawnFactory.squad(world, caster, squad), world);
    }

    /**
     * {@code spawn} laid along {@code caster}'s course, each as far ahead of it as {@code cellsAhead} says by its number,
     * negative behind, as a rule of its fight brings it.
     */
    static List<DefinedEnemyMob> layOut(DefinedEnemyMob caster, SpawnEnemiesAction spawn, IntToDoubleFunction cellsAhead,
                                        GameWorld world, int gameTime) {
        List<DefinedEnemyMob> bodies = AbilitySpawnFactory.laidOut(world, caster, spawn, cellsAhead, gameTime);
        welcome(caster, bodies, world);
        return bodies;
    }

    /** {@code squad} called by {@code caster} at {@code place}, as a rule of its fight calls it. */
    static void squad(DefinedEnemyMob caster, SquadAction squad, SquadPlace place, GameWorld world) {
        welcome(caster, AbilitySpawnFactory.squad(world, caster, squad, place), world);
    }

    private static void welcome(DefinedEnemyMob caster, List<DefinedEnemyMob> bodies, GameWorld world) {
        bodies.forEach(world.enemies()::addBorn);
        passObservationOn(caster, bodies, false, world);
    }

    /** {@code fallen} stands again as it stood {@code ticks} live ticks before it fell, called by {@code caster}. */
    static void raise(DefinedEnemyMob caster, DefinedEnemyMob fallen, int ticks, GameWorld world, int gameTime) {
        DefinedEnemyMob body = AbilitySpawnFactory.standingAgain(world, caster, fallen, ticks);
        body.moments().record(MobMoments.Moment.ROSE, gameTime);
        world.enemies().addBorn(body);
        passObservationOn(caster, List.of(body), false, world);
    }

    /** One of {@code definitionId} called back by {@code caster}, {@code along} lane {@code lane}, paying nothing. */
    static void callBack(DefinedEnemyMob caster, String definitionId, int lane, double along, GameWorld world, int gameTime) {
        DefinedEnemyMob body = AbilitySpawnFactory.calledBack(world, caster, definitionId, lane, along);
        body.moments().record(MobMoments.Moment.ABILITY_SPAWN, gameTime);
        world.enemies().addBorn(body);
        passObservationOn(caster, List.of(body), false, world);
    }

    /** Calls none while as many of its kind as may live do: what else the caster called is not counted. */
    private static void march(DefinedEnemyMob caster, MarchAction march, GameWorld world, Runnable onCast) {
        int called = 0;
        int alive = 0;
        for (DefinedEnemyMob body : caster.life().calledBodies()) {
            if (body.definition().id().equals(march.definitionId())) {
                called++;
                alive += body.isDead() ? 0 : 1;
            }
        }
        int calling = march.toCall(alive);
        if (calling == 0) {
            return;
        }
        onCast.run();
        List<DefinedEnemyMob> bodies = new ArrayList<>();
        for (int i = 0; i < calling; i++) {
            DefinedEnemyMob body = AbilitySpawnFactory.march(world, caster, march, called + i, i);
            world.enemies().addBorn(body);
            bodies.add(body);
        }
        passObservationOn(caster, bodies, false, world);
    }

    /** What an observed enemy spawns is observed too; one that hatches ends its own trace in its hatchling. */
    private static void passObservationOn(DefinedEnemyMob caster, List<DefinedEnemyMob> built, boolean hatched, GameWorld world) {
        if (!caster.isObserved()) {
            return;
        }
        List<Long> ids = built.stream().map(DefinedEnemyMob::id).toList();
        caster.trace().observer().report(new MobEvent.Spawned(ids, hatched));
        String via = (hatched ? "hatched-from:#" : "spawned-by:#") + caster.id();
        built.forEach(spawned -> world.enemyObservation().observe(spawned, via));
        if (hatched) {
            caster.trace().end("hatched-into:" + ids.stream().map(id -> "#" + id).collect(Collectors.joining(",")));
        }
    }
}
