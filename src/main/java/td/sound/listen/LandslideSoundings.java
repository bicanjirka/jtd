package td.sound.listen;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection.Fate;
import td.enemy.MobMoments.Moment;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.OptionalInt;

/** What only the Landslide lets be heard, all of it from its bodies as they are killed: one breaks in two, and one of the smallest stays down. */
final class LandslideSoundings implements BossReader {

    /** The phase that the whole breaks into. */
    private static final int BROKEN = 1;

    @Override
    public void list(DefinedEnemyMob body, SoundingList heard) {
        OptionalInt since = body.moments().ticksSince(Moment.DEATH, heard.time());
        if (since.isEmpty() || body.fate() != Fate.KILLED || !heard.isRecent(heard.tickOf(since.getAsInt()))) {
            return;
        }
        long tick = heard.tickOf(since.getAsInt());
        if (!body.appearance().fight().splits()) {
            if (!BossSoundings.endsAFight(body)) {
                heard.addKept(Cue.BOSS_LANDSLIDE_CAIRN, new SoundSource.Enemy(body.id()), tick, body.getX());
            }
        } else if (body.appearance().phase().reached() < BROKEN) {
            // As its halves tell that phase, which they do only from the break on: so it is one sound, and begins with the standstill.
            heard.addKept(Cue.BOSS_LANDSLIDE_SUNDER, SoundSource.game(), BROKEN, body.getX());
        } else {
            heard.addKept(Cue.BOSS_LANDSLIDE_BREAKS, new SoundSource.Enemy(body.id()), tick, body.getX());
        }
    }
}
