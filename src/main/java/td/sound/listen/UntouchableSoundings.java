package td.sound.listen;

import td.effect.EffectKind;
import td.enemy.AbilityCast;
import td.enemy.CastEnd;
import td.enemy.CastOutcome;
import td.enemy.DefinedEnemyMob;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;

/** What only the Untouchable lets be heard: that it takes its stance, and whether it came to it or was made to falter. */
final class UntouchableSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        if (mob.moments().casting().windUp().isPresent()) {
            heard.addStanding(Cue.BOSS_DUELLIST_STANCE, source, mob.getX());
        }
        Optional<AbilityCast> cast = mob.moments().lastAbilityCast();
        if (cast.isPresent() && cast.get().gives().isPresent() && cast.get().gives().get() == EffectKind.EN_GARDE) {
            heard.addRecent(Cue.BOSS_DUELLIST_READY, source, cast.get().tick(), mob.getX());
        }
        Optional<CastEnd> end = mob.moments().casting().endedWithin(heard.time(), SoundingList.CROWD_TICKS);
        if (end.isPresent() && end.get().outcome() == CastOutcome.BROKEN) {
            heard.addRecent(Cue.BOSS_DUELLIST_BROKEN, source, end.get().tick(), mob.getX());
        }
    }
}
