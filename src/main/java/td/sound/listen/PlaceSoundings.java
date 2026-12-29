package td.sound.listen;

import td.board.BoardShow;
import td.board.GroundStir;
import td.enemy.BodyArchetype;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.sound.scene.Cue;
import td.sound.scene.Ending;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.world.GameWorld;

import java.util.Set;

/** What the place the level lies in lets be heard. */
final class PlaceSoundings {

    private final GameWorld world;
    private final RoundSight round;
    private final BoardShow show;
    private final GroundAmbience ambience;
    private final SoundingList heard;

    PlaceSoundings(GameWorld world, RoundSight round, BoardShow show, GroundAmbience ambience, SoundingList heard) {
        this.world = world;
        this.round = round;
        this.show = show;
        this.ambience = ambience;
        this.heard = heard;
    }

    void list() {
        this.listPlace(this.ambience.of(SituationReader.placeOf(this.world, this.show)));
        // Of a board that was lost only the picture goes on.
        if (this.round.ending() != Ending.LOST) {
            for (GroundStir stir : this.show.stirs()) {
                // The storm is still for good once its own bosses have opened the ground.
                if (stir.kind() != GroundStir.Kind.TURN && (stir.kind() != GroundStir.Kind.STRIKE || !this.show.mood().groundOpened())) {
                    this.listStir(stir);
                }
            }
        }
    }

    private void listStir(GroundStir stir) {
        Cue cue = switch (stir.kind()) {
            case STRIKE -> Cue.AMB_THUNDER_NEAR;
            case WORM -> Cue.AMB_SAND_WORM;
            case HOUR_BACK -> Cue.AMB_HOUR_BACK;
            case TEAR -> Cue.AMB_RIFT_OPENS;
            case DOOR -> Cue.AMB_DOOR;
            case FISH -> Cue.AMB_FISH;
            case MILL -> Cue.AMB_MILL;
            case GUST -> Cue.AMB_GUST;
            case GATE_SHUTS -> Cue.AMB_GATE_SHUTS;
            case BARS_BREAK -> Cue.AMB_BARRICADE_BREAKS;
            case AMBER_OPENS -> Cue.AMB_AMBER_OPENS;
            case ROAD_OPENS -> Cue.AMB_ROAD_OPENS;
            case WAX_BREAKS -> Cue.AMB_WAX_BREAKS;
            case HIVE_STIRS -> Cue.AMB_SKEP_STIRS;
            case HIVE_TEARS -> Cue.AMB_STRAW_TEARS;
            case TURN -> throw new IllegalArgumentException("A turn is heard by what turns, not as a whole");
        };
        Sounding sounding = stir.number().isPresent() ? Sounding.happened(cue, SoundSource.game(), stir.number().getAsLong())
                : Sounding.stands(cue, SoundSource.game());
        this.heard.add(stir.x().isPresent() ? this.heard.placed(sounding, stir.x().getAsDouble()) : sounding);
    }

    private void listPlace(GroundAmbience.Ambience place) {
        for (Cue loop : place.loops()) {
            this.heard.add(Sounding.stands(loop, SoundSource.game()));
        }
        if (!this.show.mood().groundOpened()) {
            for (Cue loop : place.closedLoops()) {
                this.heard.add(Sounding.stands(loop, SoundSource.game()));
            }
        }
        if (place.scattered().isPresent() && this.round.ending() != Ending.LOST && !this.isAnyInTheWave(place.silencers())) {
            this.heard.add(Sounding.stands(place.scattered().get(), SoundSource.game()));
        }
    }

    /** Whether the wave has any of {@code bodies}, dead or not yet entered too. */
    private boolean isAnyInTheWave(Set<BodyArchetype> bodies) {
        for (EnemyMob enemy : this.world.enemies().getEnemies()) {
            if (bodies.contains(enemy.accept(EnemyMobVisitor.AS_DEFINED).definition().archetype())) {
                return true;
            }
        }
        return false;
    }
}
