package td.sound.listen;

import td.enemy.AbilityCast;
import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.EnemyRegistry;
import td.enemy.MobMoments;
import td.sound.scene.Cue;
import td.sound.scene.Ending;
import td.sound.scene.SoundSource;

import java.util.Optional;
import java.util.OptionalInt;

/** What the enemies let be heard, in one look at each: its end, its casts and the hit it dodged. */
final class EnemySoundings {

    private final EnemyRegistry enemies;
    private final EnemyVoices voices;
    private final RoundSight round;
    private final SoundingList heard;

    EnemySoundings(EnemyRegistry enemies, EnemyVoices voices, RoundSight round, SoundingList heard) {
        this.enemies = enemies;
        this.voices = voices;
        this.round = round;
        this.heard = heard;
    }

    void list() {
        for (EnemyMob enemy : this.enemies.getEnemies()) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (isShown(mob)) {
                this.list(mob);
            }
        }
    }

    /** Whether the board has shown {@code mob} alive: nothing of any other may be heard. */
    static boolean isShown(DefinedEnemyMob mob) {
        return mob.hasEntered() && !mob.appearance().phase().isUnborn();
    }

    private void list(DefinedEnemyMob mob) {
        SoundSource source = new SoundSource.Enemy(mob.id());
        this.listEnd(mob, source);
        // The enemies walk on after a loss, unheard.
        if (this.round.ending() != Ending.LOST) {
            this.listCast(mob, source);
            this.listWindUp(mob, source);
            this.listDodge(mob, source);
        }
    }

    private void listEnd(DefinedEnemyMob mob, SoundSource source) {
        OptionalInt sinceEnd = mob.moments().ticksSince(MobMoments.Moment.DEATH, this.heard.time());
        if (sinceEnd.isEmpty()) {
            return;
        }
        long tick = this.heard.tickOf(sinceEnd.getAsInt());
        switch (mob.fate()) {
            case LEAKED -> this.listLeak(mob, source, tick);
            case KILLED -> this.listDeath(mob, source, tick);
            case ALIVE, HATCHED -> {
            }
        }
    }

    /** One that gets through once the level is decided costs no life. */
    private void listLeak(DefinedEnemyMob mob, SoundSource source, long tick) {
        OptionalInt decidedAt = this.round.decidedAt();
        if (decidedAt.isEmpty() || tick <= decidedAt.getAsInt()) {
            this.heard.addKept(Cue.SIG_LIFE_LOST, source, tick, mob.getX());
        }
    }

    private void listDeath(DefinedEnemyMob mob, SoundSource source, long tick) {
        Optional<Cue> death = this.voices.deathOf(bodyOf(mob), mob.getRank());
        if (death.isPresent() && this.round.ending() != Ending.LOST) {
            this.heard.addRecent(death.get(), source, tick, mob.getX());
        }
    }

    private void listCast(DefinedEnemyMob mob, SoundSource source) {
        Optional<AbilityCast> cast = mob.moments().lastAbilityCast();
        if (cast.isEmpty()) {
            return;
        }
        Optional<Cue> voice = this.isOfItsDeath(mob, cast.get())
                ? this.voices.castInDeathOf(bodyOf(mob), cast.get().family())
                : this.voices.castOf(bodyOf(mob), cast.get().family());
        if (voice.isPresent()) {
            this.heard.addRecent(voice.get(), source, cast.get().tick(), mob.getX());
        }
    }

    private boolean isOfItsDeath(DefinedEnemyMob mob, AbilityCast cast) {
        OptionalInt sinceEnd = mob.moments().ticksSince(MobMoments.Moment.DEATH, this.heard.time());
        return sinceEnd.isPresent() && cast.tick() >= this.heard.tickOf(sinceEnd.getAsInt());
    }

    private void listWindUp(DefinedEnemyMob mob, SoundSource source) {
        Optional<Cue> voice = this.voices.windUpOf(bodyOf(mob));
        if (voice.isPresent() && mob.moments().casting().windUp().isPresent()) {
            this.heard.addStanding(voice.get(), source, mob.getX());
        }
    }

    private void listDodge(DefinedEnemyMob mob, SoundSource source) {
        OptionalInt since = mob.moments().ticksSince(MobMoments.Moment.DODGE, this.heard.time());
        if (since.isPresent()) {
            this.heard.addRecent(Cue.EN_DODGE, source, this.heard.tickOf(since.getAsInt()), mob.getX());
        }
    }

    private static BodyArchetype bodyOf(DefinedEnemyMob mob) {
        return mob.definition().archetype();
    }
}
