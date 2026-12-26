package td.sound.listen;

import td.enemy.AbilityCast;
import td.enemy.CastFamily;
import td.enemy.DefinedEnemyMob;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;

/** What only the Monolith lets be heard: the tear that calls it, and its skin as it closes. */
final class MonolithSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        heard.addStanding(Cue.BOSS_MONOLITH_TEAR, source, mob.getX());
        Optional<AbilityCast> cast = mob.moments().lastAbilityCast();
        if (cast.isPresent() && cast.get().family() == CastFamily.WARD) {
            heard.addRecent(Cue.BOSS_MONOLITH_SKIN, source, cast.get().tick(), mob.getX());
        }
    }
}
