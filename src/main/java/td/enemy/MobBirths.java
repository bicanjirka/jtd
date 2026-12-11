package td.enemy;

import td.world.GameWorld;

import java.util.List;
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
        EnemySpawner roster = world.enemies();
        List<DefinedEnemyMob> built = AbilitySpawnFactory.build(world, caster, spawn, gameTime);
        for (DefinedEnemyMob spawned : built) {
            if (spawn.consumesSelf()) {
                caster.markHatched();
                caster.moments().lastAbilityCast().ifPresent(spawned.moments()::inherit);
                roster.replace(caster, spawned);
            } else {
                roster.add(spawned);
            }
        }
        passObservationOn(caster, built, spawn.consumesSelf(), world);
    }

    private static void split(DefinedEnemyMob caster, SplitAction split, GameWorld world, int gameTime) {
        List<DefinedEnemyMob> bodies = AbilitySpawnFactory.split(world, caster, split, gameTime);
        bodies.forEach(world.enemies()::add);
        passObservationOn(caster, bodies, false, world);
    }

    private static void sendInPlace(DefinedEnemyMob caster, SendInPlaceAction sending, GameWorld world, int gameTime) {
        // A dying caster's abilities are asked once more, and one that is dead comes back from nowhere.
        if (caster.isDead()) {
            return;
        }
        List<DefinedEnemyMob> others = AbilitySpawnFactory.inPlace(world, caster, sending, gameTime);
        others.forEach(world.enemies()::add);
        caster.appearance().errand().begin(others, new ShieldedHomecoming(sending.shieldShare()));
        passObservationOn(caster, others, false, world);
    }

    /** Nothing rises from one that haunts no stretch, or is dead. */
    private static void haunt(DefinedEnemyMob caster, HauntAction haunt, GameWorld world, int gameTime) {
        if (caster.isDead() || caster.abilities().haunt().stretches().isEmpty()) {
            return;
        }
        List<DefinedEnemyMob> risen = AbilitySpawnFactory.haunt(world, caster, haunt, gameTime);
        risen.forEach(body -> world.enemies().addCalled(caster.id(), body));
        caster.appearance().errand().begin(risen, new LeakedHomecoming(haunt.healPerLeak()));
        passObservationOn(caster, risen, false, world);
    }

    private static void squad(DefinedEnemyMob caster, SquadAction squad, GameWorld world) {
        List<DefinedEnemyMob> bodies = AbilitySpawnFactory.squad(world, caster, squad);
        bodies.forEach(body -> world.enemies().addCalled(caster.id(), body));
        passObservationOn(caster, bodies, false, world);
    }

    /** Calls none while as many as may live do. */
    private static void march(DefinedEnemyMob caster, MarchAction march, GameWorld world, Runnable onCast) {
        CalledTally tally = world.enemies().calledBy(caster.id());
        if (tally.alive() >= march.most()) {
            return;
        }
        onCast.run();
        DefinedEnemyMob body = AbilitySpawnFactory.march(world, caster, march, tally.called());
        world.enemies().addCalled(caster.id(), body);
        passObservationOn(caster, List.of(body), false, world);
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
