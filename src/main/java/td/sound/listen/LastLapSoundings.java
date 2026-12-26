package td.sound.listen;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobAppearance;
import td.enemy.MobMoments.Moment;
import td.enemy.RunShadow;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;
import java.util.OptionalInt;

/** What only the Last Lap lets be heard: that it comes round again, and how it stands with the shadow it chases. */
final class LastLapSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        // As the next lap is its last, its phase follows at once and tells it.
        if (mob.appearance().piece() == 1) {
            listMoment(mob, Moment.CROSSED, Cue.BOSS_RUNNER_LAP, source, heard);
        }
        if (gains(mob)) {
            heard.addStanding(Cue.BOSS_RUNNER_GAINS, source, mob.getX());
        }
        listMoment(mob, Moment.SHADOW_CAUGHT, Cue.BOSS_RUNNER_CATCH, source, heard);
        listMoment(mob, Moment.SHADOW_LOST, Cue.BOSS_RUNNER_LOST, source, heard);
    }

    private static void listMoment(DefinedEnemyMob mob, Moment moment, Cue cue, SoundSource source, SoundingList heard) {
        OptionalInt since = mob.moments().ticksSince(moment, heard.time());
        if (since.isPresent()) {
            heard.addRecent(cue, source, heard.tickOf(since.getAsInt()), mob.getX());
        }
    }

    private static boolean gains(DefinedEnemyMob mob) {
        MobAppearance seen = mob.appearance();
        Optional<RunShadow> shadow = seen.mechanic(RunShadow.class);
        if (seen.errand().isAway() || shadow.isEmpty() || shadow.get().run().isEmpty()) {
            return false;
        }
        return shadow.get().run().get().stands() - seen.walkedInPiece() < RunShadow.NEAR_CELLS * mob.cellSize();
    }
}
