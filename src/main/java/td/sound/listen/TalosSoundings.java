package td.sound.listen;

import td.enemy.CastEnd;
import td.enemy.CastOutcome;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobWallBreak;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;
import java.util.OptionalInt;

/** What only Talos lets be heard: his shell as it closes anew and as it breaks again, and the wall his last throw brings down. */
final class TalosSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        SoundSource source = new SoundSource.Enemy(mob.id());
        if (mob.isDead()) {
            listWall(mob, source, heard);
            return;
        }
        listShell(mob, source, heard);
        listBreak(mob, source, heard);
    }

    /** By the end of a wind-up: the shell he comes in had none, and is part of his arrival. */
    private static void listShell(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        if (mob.moments().casting().windUp().isPresent()) {
            heard.addStanding(Cue.BOSS_TALOS_RAISES, source, mob.getX());
        }
        Optional<CastEnd> end = mob.moments().casting().endedWithin(heard.time(), SoundingList.CROWD_TICKS);
        if (end.isPresent() && end.get().outcome() == CastOutcome.RELEASED) {
            heard.addRecent(Cue.BOSS_TALOS_SHELL, source, end.get().tick(), mob.getX());
        }
    }

    /** Not the first break, on whose tick his next phase begins, which tells it. */
    private static void listBreak(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        OptionalInt since = mob.moments().ticksSince(Moment.SHIELD_BROKEN, heard.time());
        OptionalInt sincePhase = mob.moments().ticksSince(Moment.PHASE_BEGAN, heard.time());
        if (since.isPresent() && mob.appearance().phase().reached() > 0 && sincePhase.isPresent()
                && since.getAsInt() < sincePhase.getAsInt()) {
            heard.addRecent(Cue.BOSS_TALOS_BREAKS, source, heard.tickOf(since.getAsInt()), mob.getX());
        }
    }

    /** It falls on the tick after his death, once the standstill of the throw is over. */
    private static void listWall(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        Optional<MobWallBreak> wall = mob.appearance().mechanic(MobWallBreak.class);
        OptionalInt since = mob.moments().ticksSince(Moment.DEATH, heard.time());
        if (wall.isPresent() && wall.get().broke().isPresent() && since.isPresent()) {
            heard.addRecent(Cue.BOSS_TALOS_WALL, source, heard.tickOf(since.getAsInt()) + 1, wall.get().broke().get().middle().x());
        }
    }
}
