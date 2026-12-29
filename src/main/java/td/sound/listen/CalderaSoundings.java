package td.sound.listen;

import td.effect.EffectKind;
import td.enemy.CrustFall;
import td.enemy.DefinedEnemyMob;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

/**
 * What only the Caldera lets be heard: its crust, flung open by a freeze and slammed shut some time after it, and the lava
 * that lies bare once it has erupted. The crust goes by the cold of its last ticks, which the eruption makes it forget.
 */
final class CalderaSoundings implements BossReader {

    /** Far enough back for whatever is still to be listed. */
    private static final int TICKS_LOOKED_AT = SoundingList.CROWD_TICKS + CrustFall.CALM_TICKS;

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        if (mob.appearance().phase().shown() > 0) {
            heard.addStanding(Cue.BOSS_CALDERA_LAVA, source, mob.getX());
        }
        int free = 0;
        for (int back = TICKS_LOOKED_AT; back >= 0; back--) {
            if (!mob.appearance().hadEffect(EffectKind.FREEZE, back)) {
                free++;
                continue;
            }
            if (free >= CrustFall.CALM_TICKS) {
                heard.addRecent(Cue.BOSS_CALDERA_OPENS, source, heard.tickOf(back), mob.getX());
            }
            free = 0;
        }
        if (free > 0 && free <= TICKS_LOOKED_AT) {
            listSlam(mob, free - 1, source, heard);
        }
    }

    /** Whether its plates are off its core: from a freeze on until they are heard to fall shut. */
    static boolean isOpen(DefinedEnemyMob mob) {
        for (int thawed = 0; thawed <= CrustFall.SHUT_AFTER_TICKS; thawed++) {
            if (mob.appearance().hadEffect(EffectKind.FREEZE, thawed)) {
                int since = thawed - 1;
                return since < CrustFall.AT_REST_AFTER_TICKS
                        || since < CrustFall.SHUT_AFTER_TICKS && !wasChilled(mob, since - CrustFall.AT_REST_AFTER_TICKS);
            }
        }
        return false;
    }

    /** It thawed {@code since} ticks ago, and no freeze has caught its plates in their fall. */
    private static void listSlam(DefinedEnemyMob mob, int since, SoundSource source, SoundingList heard) {
        if (wasChilled(mob, since - CrustFall.AT_REST_AFTER_TICKS)) {
            heard.addRecent(Cue.BOSS_CALDERA_SHUTS, source, heard.tickOf(since - CrustFall.AT_REST_AFTER_TICKS), mob.getX());
        } else if (since >= CrustFall.SHUT_AFTER_TICKS && !wasChilled(mob, since - CrustFall.SHUT_AFTER_TICKS)) {
            heard.addRecent(Cue.BOSS_CALDERA_SHUTS, source, heard.tickOf(since - CrustFall.SHUT_AFTER_TICKS), mob.getX());
        }
    }

    private static boolean wasChilled(DefinedEnemyMob mob, int back) {
        return back >= 0 && mob.appearance().hadEffect(EffectKind.CHILL, back);
    }
}
