package td.sound.listen;

import td.enemy.CastEnd;
import td.enemy.CastOutcome;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobSignals;
import td.enemy.MobSignals.Sent;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;
import java.util.OptionalInt;

/** What only the Blackout lets be heard: each signal as a lamp calls it, and whether it was sent or cut. */
final class BlackoutSoundings implements BossReader {

    /** How many takes the signal of the last lamp has, the others having one each. */
    private static final int OF_THE_LAST_LAMP = 3;

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        if (mob.moments().casting().windUp().isPresent()) {
            heard.addStanding(Cue.BOSS_BLACKOUT_SIGNAL, source, mob.getX());
        }
        listSent(mob, source, heard);
        listCut(mob, source, heard);
    }

    /** Its number picks the take, by the lamp; the signal before it is no longer recent by then. */
    private static void listSent(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        Optional<MobSignals> signals = mob.appearance().mechanic(MobSignals.class);
        if (signals.isEmpty() || signals.get().last().isEmpty() || !heard.isRecent(signals.get().last().get().tick())) {
            return;
        }
        Sent sent = signals.get().last().get();
        boolean ofTheLastLamp = sent.arm() == signals.get().lost().size() + signals.get().left() - 1;
        int take = sent.arm() + 1 + (ofTheLastLamp ? sent.tick() % OF_THE_LAST_LAMP : 0);
        heard.addKept(Cue.BOSS_BLACKOUT_SENT, source, take, sent.from().x());
    }

    /** Not one it lost with the lamp that called it, as a phase began: nobody stopped that. */
    private static void listCut(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        Optional<CastEnd> end = mob.moments().casting().endedWithin(heard.time(), SoundingList.CROWD_TICKS);
        if (end.isEmpty() || end.get().outcome() != CastOutcome.BROKEN) {
            return;
        }
        OptionalInt sincePhase = mob.moments().ticksSince(Moment.PHASE_BEGAN, heard.time());
        if (sincePhase.isEmpty() || heard.tickOf(sincePhase.getAsInt()) != end.get().tick()) {
            heard.addRecent(Cue.BOSS_BLACKOUT_CUT, source, end.get().tick(), mob.getX());
        }
    }
}
