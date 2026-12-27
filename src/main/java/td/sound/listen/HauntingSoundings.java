package td.sound.listen;

import td.enemy.AbilityCast;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection.Fate;
import td.enemy.MobErrand;
import td.enemy.MobHaunt;
import td.enemy.MobHaunt.Mark;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPhase;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;

/**
 * What only the Haunting lets be heard: that it leaves a stretch and is back on the next, that it was hurt enough on one,
 * and what rose out of its mist. How the music goes far off tells that it is seen no more, and that it is seen again.
 */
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
        listHeld(mob, source, heard);
        listShades(mob, source, heard);
        listHealing(mob, source, heard);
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

    /**
     * That it is back, and that it wails as it can be seen: the wail alone where it is back so late that both are one, and
     * neither where its last phase begins with them, which is told by that.
     */
    private static void listReturn(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        OptionalLong last = isTheLast(mob.appearance().phase()) ? tickOf(mob, Moment.PHASE_BEGAN, heard) : OptionalLong.empty();
        OptionalLong back = tickOf(mob, Moment.CAME_BACK, heard);
        Optional<AbilityCast> wail = mob.moments().strikeWithin(heard.time(), SoundingList.CROWD_TICKS);
        if (wail.isPresent() && !isAt(last, wail.get().tick())) {
            heard.addRecent(Cue.BOSS_HAUNTING_WAIL, source, wail.get().tick(), mob.getX());
        }
        if (back.isPresent() && !isAt(last, back.getAsLong()) && (wail.isEmpty() || !isAt(back, wail.get().tick()))) {
            heard.addRecent(Cue.BOSS_HAUNTING_BACK, source, back.getAsLong(), mob.getX());
        }
    }

    private static OptionalLong tickOf(DefinedEnemyMob mob, Moment moment, SoundingList heard) {
        OptionalInt since = mob.moments().ticksSince(moment, heard.time());
        return since.isPresent() ? OptionalLong.of(heard.tickOf(since.getAsInt())) : OptionalLong.empty();
    }

    private static boolean isAt(OptionalLong moment, long tick) {
        return moment.isPresent() && moment.getAsLong() == tick;
    }

    /** Not where that blow opened a phase, which is told alone. */
    private static void listHeld(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        Optional<MobHaunt> haunt = mob.appearance().mechanic(MobHaunt.class);
        if (haunt.isEmpty() || haunt.get().coveredAt().isEmpty()) {
            return;
        }
        long tick = haunt.get().coveredAt().getAsInt();
        if (!isAt(tickOf(mob, Moment.PHASE_BEGAN, heard), tick)) {
            heard.addRecent(Cue.BOSS_HAUNTING_HELD, source, tick, mob.getX());
        }
    }

    private static boolean isTheLast(MobPhase phase) {
        return phase.reached() == phase.count() - 1;
    }

    /** The newest of those it sent that got through, one for all of a tick, from where that was. */
    private static void listHealing(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        for (DefinedEnemyMob shade : mob.appearance().errand().sent()) {
            OptionalInt since = shade.moments().ticksSince(Moment.DEATH, heard.time());
            if (since.isPresent() && shade.fate() == Fate.LEAKED) {
                heard.addRecent(Cue.BOSS_HAUNTING_HEALS, source, heard.tickOf(since.getAsInt()), shade.getX());
            }
        }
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
