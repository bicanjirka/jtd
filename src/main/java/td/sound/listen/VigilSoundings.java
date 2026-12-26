package td.sound.listen;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobCandles;
import td.enemy.MobMoments.Moment;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;
import java.util.OptionalInt;

/** What only the Vigil lets be heard: its candles, what they bring as the last is lit, its shield's end and its last prayer. */
final class VigilSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        listCandles(mob, source, heard);
        listAbsolution(mob, source, heard);
        listShieldBreak(mob, source, heard);
        listPrayer(mob, source, heard);
    }

    /** One that is lit has the number of those that burn, which picks its take; the one before it is no longer recent by then. */
    private static void listCandles(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        Optional<MobCandles> candles = mob.appearance().mechanic(MobCandles.class);
        if (candles.isEmpty() || candles.get().isOver()) {
            return;
        }
        OptionalInt newest = candles.get().newestLitAt();
        if (newest.isPresent() && heard.isRecent(newest.getAsInt())) {
            heard.addKept(Cue.BOSS_VIGIL_CANDLE, source, candles.get().lit(), mob.getX());
        }
    }

    /** By the phase it was absolved in, so one of a phase that is over is not told again as another. */
    private static void listAbsolution(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        OptionalInt since = mob.moments().ticksSince(Moment.CANDLES_LIT, heard.time());
        if (since.isEmpty()) {
            return;
        }
        OptionalInt sincePhase = mob.moments().ticksSince(Moment.PHASE_BEGAN, heard.time());
        if (sincePhase.isPresent() && since.getAsInt() <= sincePhase.getAsInt()) {
            Cue cue = mob.appearance().phase().reached() == 0 ? Cue.BOSS_VIGIL_ABSOLVE : Cue.BOSS_VIGIL_PANES;
            heard.addRecent(cue, source, heard.tickOf(since.getAsInt()), mob.getX());
        }
    }

    /** Only of a shield from its second phase on, which its panes bring: one from an ally before that is no window. */
    private static void listShieldBreak(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        OptionalInt since = mob.moments().ticksSince(Moment.SHIELD_BROKEN, heard.time());
        if (since.isPresent() && mob.appearance().phase().shieldedSince() > 0) {
            heard.addRecent(Cue.BOSS_VIGIL_SHIELD, source, heard.tickOf(since.getAsInt()), mob.getX());
        }
    }

    /** Not before the standstill it may fall into is over: a loop runs on unheard through that, and would be ahead of the prayer. */
    private static void listPrayer(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        if (mob.hasEffect(EffectKind.KNEELING)) {
            if (mob.appearance().phase().turnShare() >= 1f) {
                heard.addStanding(Cue.BOSS_VIGIL_KNEEL, source, mob.getX());
            }
            return;
        }
        OptionalInt since = mob.moments().effectLostWithin(EffectKind.KNEELING, heard.time(), SoundingList.CROWD_TICKS);
        if (since.isPresent()) {
            heard.addRecent(Cue.BOSS_VIGIL_RISES, source, heard.tickOf(since.getAsInt()), mob.getX());
        }
    }
}
