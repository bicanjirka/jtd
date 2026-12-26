package td.sound.listen;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobShedding;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;

/** What only the Molten Core lets be heard: that it runs, and the embers it sheds; those it sheds as it dies are part of its fall. */
final class CoreSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        heard.addStanding(Cue.BOSS_CORE_RUNS, source, mob.getX());
        Optional<MobShedding> shedding = mob.appearance().mechanic(MobShedding.class);
        if (shedding.isPresent()) {
            heard.addRecent(Cue.BOSS_CORE_EMBERS, source, shedding.get().shedAt(), mob.getX());
        }
    }
}
