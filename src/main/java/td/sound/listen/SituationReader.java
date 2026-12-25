package td.sound.listen;

import td.projectile.CannonballProjectile;
import td.projectile.MissileProjectile;
import td.projectile.Projectile;
import td.projectile.ShellLook;
import td.sound.scene.Approach;
import td.sound.scene.Cue;
import td.sound.scene.Situation;
import td.sound.scene.WaveStage;
import td.world.GameWorld;

import java.util.Optional;

/** Reads where the game stands. */
final class SituationReader {

    private final GameWorld world;
    private final TwinsFightReader twins;

    SituationReader(GameWorld world, TwinsFightReader twins) {
        this.world = world;
        this.twins = twins;
    }

    Situation read(PulseSight sight) {
        return Situation.at(this.world.level().ground().motif())
                .withWave(this.world.waves().clock().out() ? WaveStage.RUNNING : WaveStage.BUILDING)
                .withFight(this.twins.fight())
                .withStandstill(this.world.phaseTurn().isOn())
                .withSpeed(sight.speed())
                .withEnding(sight.round().ending())
                .withApproach(this.nextNuke());
    }

    /** The Nuke that lands first of those in the air. */
    private Optional<Approach> nextNuke() {
        Optional<Approach> next = Optional.empty();
        for (Projectile projectile : this.world.projectiles().getProjectiles()) {
            Optional<Approach> nuke = nukeIn(projectile);
            if (nuke.isPresent() && (next.isEmpty() || nuke.get().ticks() < next.get().ticks())) {
                next = nuke;
            }
        }
        return next;
    }

    private static Optional<Approach> nukeIn(Projectile projectile) {
        return switch (projectile) {
            case CannonballProjectile shell when shell.look() == ShellLook.NUKE && !shell.isFinished() ->
                    Optional.of(new Approach(Cue.TW_MORTAR_NUKE, shell.ticksToLanding()));
            case CannonballProjectile _, MissileProjectile _ -> Optional.empty();
        };
    }
}
