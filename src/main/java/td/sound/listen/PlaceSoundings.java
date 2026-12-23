package td.sound.listen;

import td.board.BoardMood;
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
    private final BoardMood mood;
    private final GroundAmbience ambience;
    private final SoundingList heard;

    PlaceSoundings(GameWorld world, RoundSight round, BoardMood mood, GroundAmbience ambience, SoundingList heard) {
        this.world = world;
        this.round = round;
        this.mood = mood;
        this.ambience = ambience;
        this.heard = heard;
    }

    void list() {
        this.listPlace(this.ambience.of(this.world.level().ground().motif()));
    }

    private void listPlace(GroundAmbience.Ambience place) {
        for (Cue loop : place.loops()) {
            this.heard.add(Sounding.stands(loop, SoundSource.game()));
        }
        if (!this.mood.groundOpened()) {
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
