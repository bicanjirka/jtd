package td.sound.listen;

import td.enemy.AbilityCast;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobErrand;
import td.enemy.MobHaunt;
import td.enemy.MobHaunt.Mark;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPhase;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;
import java.util.OptionalInt;

/** What only the Haunting lets be heard: that it leaves a stretch and is back on the next, and what rose out of its mist. */
final class HauntingSoundings implements BossReader {

    /** The phase its Shades rise in. */
    private static final int RISING = 2;

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        listLeaving(mob, source, heard);
        listReturn(mob, source, heard);
        listShades(mob, source, heard);
    }

    /** From where it left: it stands where it will be back already. */
    private static void listLeaving(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        OptionalInt since = mob.moments().ticksSince(Moment.CROSSED, heard.time());
        Optional<MobHaunt> haunt = mob.appearance().mechanic(MobHaunt.class);
        int left = mob.appearance().piece() - 1;
        if (since.isPresent() && haunt.isPresent() && left >= 0) {
            Cue cue = haunt.get().mark(left) == Mark.MISTY ? Cue.BOSS_HAUNTING_MIST : Cue.BOSS_HAUNTING_PASSES;
            heard.addRecent(cue, source, heard.tickOf(since.getAsInt()), haunt.get().end(left).at().x());
        }
    }

    /** Not the return its last phase begins with, which is told by that. */
    private static void listReturn(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        OptionalInt since = mob.moments().ticksSince(Moment.CAME_BACK, heard.time());
        if (since.isEmpty() || isTheLast(mob.appearance().phase()) && since.equals(mob.moments().ticksSince(Moment.PHASE_BEGAN, heard.time()))) {
            return;
        }
        long tick = heard.tickOf(since.getAsInt());
        Optional<AbilityCast> wail = mob.moments().strikeWithin(heard.time(), SoundingList.CROWD_TICKS);
        boolean wails = wail.isPresent() && wail.get().tick() == tick;
        heard.addRecent(wails ? Cue.BOSS_HAUNTING_WAIL : Cue.BOSS_HAUNTING_BACK, source, tick, mob.getX());
    }

    private static boolean isTheLast(MobPhase phase) {
        return phase.reached() == phase.count() - 1;
    }

    /** One sound for all that rose, its take by whether there was any mist: without it only the one where it stood rises. */
    private static void listShades(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        MobErrand errand = mob.appearance().errand();
        if (!errand.waitsForSent()) {
            return;
        }
        heard.addStanding(Cue.BOSS_HAUNTING_EMPTY, source, mob.getX());
        OptionalInt since = mob.moments().ticksSince(Moment.PHASE_BEGAN, heard.time());
        if (since.isPresent() && mob.appearance().phase().reached() == RISING && heard.isRecent(heard.tickOf(since.getAsInt()))) {
            heard.addKept(Cue.BOSS_HAUNTING_SHADES, source, errand.sent().size() == 1 ? 1 : 2, mob.getX());
        }
    }
}
