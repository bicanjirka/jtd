package td.sound.listen;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection.Fate;
import td.enemy.MobMoments.Moment;
import td.enemy.PhaseTurn;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;
import java.util.OptionalInt;

/** What only the Regrowth lets be heard, all of it from the tails it threw off: that one feeds it, and that one is cut off from it. */
final class RegrowthSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob tail, SoundingList heard) {
        if (feeds(tail)) {
            heard.addStanding(Cue.BOSS_REGROWTH_FEEDS, new SoundSource.Enemy(tail.id()), tail.getX());
        }
        OptionalInt since = tail.moments().ticksSince(Moment.DEATH, heard.time());
        if (since.isPresent() && tail.fate() == Fate.KILLED && !tail.fellWithItsCaller()) {
            heard.addRecent(Cue.BOSS_REGROWTH_SNAPS, new SoundSource.Enemy(tail.id()), heard.tickOf(since.getAsInt()), tail.getX());
        }
    }

    /** Whether nothing keeps it from healing its body. One is thrown off only as the body breaks out, though it is there before. */
    private static boolean feeds(DefinedEnemyMob tail) {
        if (!tail.validTarget() || tail.isSilenced() || tail.inDaylight()) {
            return false;
        }
        Optional<DefinedEnemyMob> body = tail.callerMob();
        return body.isPresent() && body.get().validTarget() && body.get().appearance().phase().turnShare() >= PhaseTurn.BREAK_SHARE;
    }
}
