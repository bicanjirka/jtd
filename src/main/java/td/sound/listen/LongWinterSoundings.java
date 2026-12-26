package td.sound.listen;

import td.enemy.AbilityCast;
import td.enemy.CastFamily;
import td.enemy.DefinedEnemyMob;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;

/** What only the Long Winter lets be heard: the cold round it as it walks, and its breath, drawn in and let out. */
final class LongWinterSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        // As long as it jams: daylight takes its cold from it.
        if (mob.validTarget() && !mob.inDaylight()) {
            heard.addStanding(Cue.BOSS_WINTER_STANDS, source, mob.getX());
        }
        if (mob.moments().casting().windUp().isPresent()) {
            heard.addStanding(Cue.BOSS_WINTER_INHALES, source, mob.getX());
        }
        Optional<AbilityCast> cast = mob.moments().lastAbilityCast();
        if (cast.isPresent() && cast.get().family() == CastFamily.FROST) {
            heard.addRecent(Cue.BOSS_WINTER_BREATH, source, cast.get().tick(), mob.getX());
        }
    }
}
