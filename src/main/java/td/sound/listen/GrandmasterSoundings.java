package td.sound.listen;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection.Fate;
import td.enemy.MobErrand;
import td.enemy.MobEscort;
import td.enemy.MobMoments.Moment;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** What only the Grandmaster lets be heard: his Knights as they are set down and taken, and that he leaves the board and is back. */
final class GrandmasterSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        SoundSource source = new SoundSource.Enemy(mob.id());
        List<DefinedEnemyMob> guards = guardsOf(mob);
        MobErrand errand = mob.appearance().errand();
        listTaken(mob, lastBroughtBy(mob), source, heard);
        if (mob.isDead()) {
            return;
        }
        listSetDown(Cue.BOSS_KING_ORDER, guards, source, heard);
        listSetDown(Cue.BOSS_KING_LEAVES, errand.sent(), source, heard);
        listReturn(mob, source, heard);
    }

    /** The Knights {@code mob} brought last, those that are gone too: his guard until he first sent others. */
    static List<DefinedEnemyMob> lastBroughtBy(DefinedEnemyMob mob) {
        List<DefinedEnemyMob> sent = mob.appearance().errand().sent();
        return sent.isEmpty() ? guardsOf(mob) : sent;
    }

    private static List<DefinedEnemyMob> guardsOf(DefinedEnemyMob mob) {
        Optional<MobEscort> escort = mob.appearance().mechanic(MobEscort.class);
        return escort.isPresent() ? escort.get().guards() : List.of();
    }

    private static void listSetDown(Cue cue, List<DefinedEnemyMob> set, SoundSource source, SoundingList heard) {
        if (set.isEmpty()) {
            return;
        }
        DefinedEnemyMob first = set.getFirst();
        OptionalInt since = first.moments().ticksSince(Moment.ABILITY_SPAWN, heard.time());
        if (since.isPresent()) {
            heard.addRecent(cue, source, heard.tickOf(since.getAsInt()), first.getX());
        }
    }

    /**
     * The newest that fell of the {@code set} he brought last, as one for all that fell on a tick. Not the last of them,
     * which he answers himself, unless he was dead by then.
     */
    private static void listTaken(DefinedEnemyMob mob, List<DefinedEnemyMob> set, SoundSource source, SoundingList heard) {
        boolean stands = false;
        long newest = -1;
        double x = 0;
        for (DefinedEnemyMob piece : set) {
            OptionalInt since = piece.moments().ticksSince(Moment.DEATH, heard.time());
            stands |= !piece.isDead();
            if (since.isPresent() && piece.fate() == Fate.KILLED && heard.tickOf(since.getAsInt()) > newest) {
                newest = heard.tickOf(since.getAsInt());
                x = piece.getX();
            }
        }
        if (newest >= 0 && (stands || wasDeadBy(mob, newest, heard))) {
            heard.addRecent(Cue.BOSS_KING_TAKEN, source, newest, x);
        }
    }

    private static boolean wasDeadBy(DefinedEnemyMob mob, long tick, SoundingList heard) {
        OptionalInt since = mob.moments().ticksSince(Moment.DEATH, heard.time());
        return since.isPresent() && heard.tickOf(since.getAsInt()) <= tick;
    }

    /** Not where his last phase begins as he is back: that throws off the shield he came with, and is told alone. */
    private static void listReturn(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        OptionalInt since = mob.moments().ticksSince(Moment.CAME_BACK, heard.time());
        if (since.isPresent() && !since.equals(mob.moments().ticksSince(Moment.PHASE_BEGAN, heard.time()))) {
            heard.addRecent(Cue.BOSS_KING_RETURNS, source, heard.tickOf(since.getAsInt()), mob.getX());
        }
    }
}
