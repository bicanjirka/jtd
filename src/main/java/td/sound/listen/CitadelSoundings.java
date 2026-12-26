package td.sound.listen;

import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.AbilityCast;
import td.enemy.CastFamily;
import td.enemy.DefinedEnemyMob;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;

/** What only the Citadel lets be heard: that a wall of its own is through, and that it reels for as long as it does. */
final class CitadelSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        // It mends as a wall of its own breaks and at no other time; a shield an ally gave it breaks without that.
        Optional<AbilityCast> mending = mob.moments().lastAbilityCast();
        Optional<Effect> daze = mob.activeEffect(EffectKind.DAZED);
        if (mob.isDead() || daze.isEmpty() || mending.isEmpty() || mending.get().family() != CastFamily.HEAL
                || !beganBy(mending.get().tick(), daze.get(), heard)) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        heard.addRecent(Cue.BOSS_CITADEL_BREACH, source, mending.get().tick(), mob.getX());
        heard.addStanding(Cue.BOSS_CITADEL_REELS, source, mob.getX());
    }

    /** Whether {@code daze} is the one it reels by; a tower's comes after, and its clock shows that before its mark does. */
    private static boolean beganBy(long tick, Effect daze, SoundingList heard) {
        int ranFor = daze.authoredDurationTicks() - daze.remainingTicks();
        return heard.time() - ranFor <= tick + 1;
    }
}
