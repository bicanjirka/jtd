package td.sound.listen;

import td.enemy.AbilityCast;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPhase;
import td.enemy.SharedFaithTrait;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;
import java.util.OptionalInt;

/** What only the Pilgrimage lets be heard: each toll of its bell, that nobody's faith is left to it, and its last mile. */
final class PilgrimageSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        listToll(mob, source, heard);
        Optional<SharedFaithTrait> faith = mob.definition().trait(SharedFaithTrait.class);
        if (faith.isPresent() && mob.appearance().called().killed() >= faith.get().fallenToStrip()) {
            heard.addStanding(Cue.BOSS_PILGRIM_BARE, source, mob.getX());
        }
        MobPhase phase = mob.appearance().phase();
        if (phase.isLast() && phase.turnShare() >= 1f) {
            heard.addStanding(Cue.BOSS_PILGRIM_RUNS, source, mob.getX());
        }
    }

    /**
     * By any cast, as the board shows its tolls: on its last mile the sprint takes the call's place as the last cast. A tick
     * late, since only then is it known whether that call brought on a phase, which is told in its place.
     */
    private static void listToll(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        Optional<AbilityCast> cast = mob.moments().lastAbilityCast();
        if (cast.isEmpty() || cast.get().tick() >= heard.time()) {
            return;
        }
        OptionalInt sincePhase = mob.moments().ticksSince(Moment.PHASE_BEGAN, heard.time());
        if (sincePhase.isEmpty() || heard.tickOf(sincePhase.getAsInt()) != cast.get().tick() + 1L) {
            heard.addRecent(Cue.BOSS_PILGRIM_TOLL, source, cast.get().tick(), mob.getX());
        }
    }
}
