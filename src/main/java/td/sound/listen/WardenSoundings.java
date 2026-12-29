package td.sound.listen;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobPhase;
import td.enemy.MobSeal;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.Optional;
import java.util.OptionalInt;

/** What only the Warden lets be heard: that she drinks in her amber, that its shell is broken, and her wings in her frenzy. */
final class WardenSoundings implements BossReader {

    @Override
    public void list(DefinedEnemyMob mob, SoundingList heard) {
        if (mob.isDead()) {
            return;
        }
        SoundSource source = new SoundSource.Enemy(mob.id());
        listSeal(mob, source, heard);
        MobPhase phase = mob.appearance().phase();
        // A loop runs on unheard through a standstill, so hers begins only after it.
        if (phase.isLast() && phase.turnShare() >= 1f) {
            heard.addStanding(Cue.BOSS_WARDEN_WINGS, source, mob.getX());
        }
    }

    /** Whether she lies in her amber, its shell whole or broken. */
    static boolean isSealed(DefinedEnemyMob mob) {
        Optional<MobSeal> seal = mob.appearance().mechanic(MobSeal.class);
        return seal.isPresent() && seal.get().isSealed();
    }

    /** Nothing feeds her once her shell is broken, though she lies sealed on. */
    private static void listSeal(DefinedEnemyMob mob, SoundSource source, SoundingList heard) {
        Optional<MobSeal> seal = mob.appearance().mechanic(MobSeal.class);
        if (seal.isEmpty() || seal.get().eggs().isEmpty()) {
            return;
        }
        if (seal.get().shellLeft() > 0f) {
            heard.addStanding(Cue.BOSS_WARDEN_SEALED, source, mob.getX());
        }
        OptionalInt brokenAt = seal.get().eggs().getLast().brokenAt();
        if (brokenAt.isPresent()) {
            heard.addRecent(Cue.BOSS_WARDEN_SHELL, source, brokenAt.getAsInt(), mob.getX());
        }
    }
}
