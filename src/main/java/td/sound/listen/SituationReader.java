package td.sound.listen;

import td.board.BoardShow;
import td.board.GroundStir;
import td.enemy.EnemyMob;
import td.enemy.PhaseTurn;
import td.projectile.ArrowProjectile;
import td.projectile.CannonballProjectile;
import td.projectile.MissileProjectile;
import td.projectile.Projectile;
import td.projectile.ShellLook;
import td.sound.scene.Approach;
import td.sound.scene.Cue;
import td.sound.scene.Rewind;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.WaveStage;
import td.world.GameWorld;

import java.util.Optional;
import java.util.Set;

/** Reads where the game stands. */
final class SituationReader {

    private final GameWorld world;
    private final EnemyMob[] enemies;
    private final TwinsFightReader twins;

    /** @param enemies those of {@code world}, which whoever describes a pulse asks for once */
    SituationReader(GameWorld world, EnemyMob[] enemies, TwinsFightReader twins) {
        this.world = world;
        this.enemies = enemies;
        this.twins = twins;
    }

    Situation read(PulseSight sight, BoardShow show) {
        return Situation.at(placeOf(this.world, show))
                .withWave(this.world.waves().clock().out() ? WaveStage.RUNNING : WaveStage.BUILDING)
                .withFight(this.twins.fight().or(() -> LoneBossFightReader.fightIn(this.enemies, sight.time())))
                .withStandstill(this.world.phaseTurn().isOn())
                .withRewind(this.rewind(sight.standstill()))
                .withSpeed(sight.speed())
                .withEnding(sight.round().ending())
                .withApproach(this.nextNuke());
    }

    /** Where {@code world} is, {@code show} being what the frame shows of its board. */
    static SoundPlace placeOf(GameWorld world, BoardShow show) {
        for (GroundStir stir : show.stirs()) {
            if (stir.kind() == GroundStir.Kind.TURN) {
                return SoundPlace.TURNING;
            }
        }
        return SoundPlace.of(world.level().ground().motif(), world.level().acts().now());
    }

    /** Two that begin at once are one, and lead on if either does. */
    private Optional<Rewind> rewind(double seconds) {
        PhaseTurn turn = this.world.phaseTurn();
        if (!turn.isOn()) {
            return Optional.empty();
        }
        Set<PhaseTurn.Occasion> occasions = turn.occasions();
        boolean leadsOn = occasions.contains(PhaseTurn.Occasion.TIME_TURNED) || occasions.contains(PhaseTurn.Occasion.GLASS_TURNED);
        return leadsOn || occasions.contains(PhaseTurn.Occasion.TIME_REWOUND)
                ? Optional.of(new Rewind(turn.begun(), seconds, leadsOn)) : Optional.empty();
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
            case CannonballProjectile _, MissileProjectile _, ArrowProjectile _ -> Optional.empty();
        };
    }
}
