package td.sound.listen;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobPurges;
import td.enemy.MobPurges.Purge;
import td.enemy.PurgeRule;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;

/** What only the Immaculate lets be heard: the heal it gathers, and that it washed itself or found too little to wash off and is healed. */
final class ImmaculateSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (!mob.isDead()) {
            listGathering(mob, heard);
            listPurge(mob, heard);
        }
    }

    /** Only while it would heal, so that a debuff laid on it in time is heard to stop it. */
    private static void listGathering(DefinedEnemyMob mob, SoundingList heard) {
        Optional<PurgeRule> purging = mob.definition().fight().mechanic(PurgeRule.class);
        if (mob.moments().casting().windUp().isPresent() && purging.isPresent() && purging.get().wouldHeal(mob)) {
            heard.addStanding(Cue.BOSS_IMMACULATE_DRAWS, new SoundSource.Enemy(mob.id()), mob.getX());
        }
    }

    /** One that found too little tells only of the healing: that is the news of the two. */
    private static void listPurge(DefinedEnemyMob mob, SoundingList heard) {
        Optional<MobPurges> purges = mob.appearance().mechanic(MobPurges.class);
        if (purges.isEmpty() || purges.get().all().isEmpty()) {
            return;
        }
        Purge last = purges.get().all().getLast();
        Cue cue = last.missed() > 0 ? Cue.BOSS_IMMACULATE_HEALS : Cue.BOSS_IMMACULATE_WASH;
        heard.addRecent(cue, new SoundSource.Enemy(mob.id()), last.tick(), last.at().x());
    }
}
