package td.sound.listen;

import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection.Fate;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.EnemyRegistry;
import td.enemy.MobMoments.Moment;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;

import java.util.OptionalInt;

/**
 * What the fight of every boss lets be heard alike: a phase the game stands still for, and its end. The storm's twins have
 * a reader of their own.
 */
final class BossSoundings {

    private final EnemyRegistry enemies;
    private final SoundingList heard;

    BossSoundings(EnemyRegistry enemies, SoundingList heard) {
        this.enemies = enemies;
        this.heard = heard;
    }

    void list() {
        for (EnemyMob enemy : this.enemies.getEnemies()) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (isToldHere(mob) && EnemySoundings.isShown(mob)) {
                this.listPhase(mob);
                this.listEnd(mob);
            }
        }
    }

    /**
     * Whether {@code mob} was killed and what the player fought is beaten with it, which is told in place of a death. A shell
     * that lets another boss out as it falls dies like any other body, though its own fight pays and is over.
     */
    static boolean endsAFight(DefinedEnemyMob mob) {
        return mob.fate() == Fate.KILLED && isToldHere(mob) && !mob.appearance().fight().goesOn()
                && mob.definition().archetype() != BodyArchetype.COLOSSUS;
    }

    /** Goes by the fight and not by the rank, which the bodies a boss calls take from it. */
    private static boolean isToldHere(DefinedEnemyMob mob) {
        return mob.appearance().fight().isABoss() && !TwinsFightReader.isTwin(mob);
    }

    /**
     * Only while the game stands still for it: a phase that begins in play is not told. It is the game's own sound, since
     * the pieces a boss breaks into share one standstill.
     */
    private void listPhase(DefinedEnemyMob mob) {
        if (!mob.isDead() && mob.appearance().phase().turnShare() < 1f) {
            this.listMoment(Cue.BOSS_PHASE, SoundSource.game(), mob, Moment.PHASE_BEGAN);
        }
    }

    private void listEnd(DefinedEnemyMob mob) {
        if (endsAFight(mob)) {
            this.listMoment(Cue.BOSS_DOWN, new SoundSource.Enemy(mob.id()), mob, Moment.DEATH);
        }
    }

    private void listMoment(Cue cue, SoundSource source, DefinedEnemyMob mob, Moment moment) {
        OptionalInt since = mob.moments().ticksSince(moment, this.heard.time());
        if (since.isPresent()) {
            this.heard.addKept(cue, source, this.heard.tickOf(since.getAsInt()), mob.getX());
        }
    }
}
