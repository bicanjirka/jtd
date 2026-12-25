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

/** What the enemies let be heard, in one look at each: its end, its casts, the hit it dodged, the shield it lost and the auras it carries. */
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
        this.listEnd(mob);
        // The enemies walk on after a loss, unheard.
        if (this.round.ending() != Ending.LOST) {
            this.listCast(mob);
            this.listWindUp(mob);
            this.listDodge(mob);
            this.listShieldBreak(mob);
            this.listAuras(mob);
        }
    }

    private void listEnd(DefinedEnemyMob mob) {
        OptionalInt sinceEnd = mob.moments().ticksSince(MobMoments.Moment.DEATH, this.heard.time());
        if (sinceEnd.isEmpty()) {
            return;
        }
        long tick = this.heard.tickOf(sinceEnd.getAsInt());
        switch (mob.fate()) {
            case LEAKED -> this.listLeak(mob, tick);
            case KILLED -> this.listDeath(mob, tick);
            case ALIVE, HATCHED -> {
            }
        }
    }

    /** One that gets through once the level is decided costs no life. */
    private void listLeak(DefinedEnemyMob mob, long tick) {
        OptionalInt decidedAt = this.round.decidedAt();
        if (decidedAt.isEmpty() || tick <= decidedAt.getAsInt()) {
            this.heard.addKept(Cue.SIG_LIFE_LOST, sourceOf(mob), tick, mob.getX());
        }
    }

    private void listDeath(DefinedEnemyMob mob, long tick) {
        if (BossSoundings.endsAFight(mob)) {
            return;
        }
        Optional<Cue> death = this.voices.deathOf(bodyOf(mob), mob.getRank());
        if (death.isPresent() && this.round.ending() != Ending.LOST) {
            this.heard.addRecent(death.get(), sourceOf(mob), tick, mob.getX());
        }
    }

    private void listCast(DefinedEnemyMob mob) {
        Optional<AbilityCast> cast = mob.moments().lastAbilityCast();
        if (cast.isEmpty()) {
            return;
        }
        Optional<Cue> voice = this.isOfItsDeath(mob, cast.get())
                ? this.voices.castInDeathOf(bodyOf(mob), cast.get().family())
                : this.voices.castOf(bodyOf(mob), cast.get().family());
        if (voice.isPresent()) {
            this.heard.addRecent(voice.get(), sourceOf(mob), cast.get().tick(), mob.getX());
        }
    }

    private boolean isOfItsDeath(DefinedEnemyMob mob, AbilityCast cast) {
        OptionalInt sinceEnd = mob.moments().ticksSince(MobMoments.Moment.DEATH, this.heard.time());
        return sinceEnd.isPresent() && cast.tick() >= this.heard.tickOf(sinceEnd.getAsInt());
    }

    private void listWindUp(DefinedEnemyMob mob) {
        if (mob.moments().casting().windUp().isEmpty()) {
            return;
        }
        Optional<Cue> voice = this.voices.windUpOf(bodyOf(mob));
        if (voice.isPresent()) {
            this.heard.addStanding(voice.get(), sourceOf(mob), mob.getX());
        }
    }

    private void listDodge(DefinedEnemyMob mob) {
        OptionalInt since = mob.moments().ticksSince(MobMoments.Moment.DODGE, this.heard.time());
        if (since.isPresent()) {
            this.heard.addRecent(Cue.EN_DODGE, sourceOf(mob), this.heard.tickOf(since.getAsInt()), mob.getX());
        }
    }

    private void listShieldBreak(DefinedEnemyMob mob) {
        OptionalInt since = mob.moments().ticksSince(MobMoments.Moment.SHIELD_BROKEN, this.heard.time());
        if (since.isPresent()) {
            this.heard.addRecent(Cue.EN_SHIELD_BREAK, sourceOf(mob), this.heard.tickOf(since.getAsInt()), mob.getX());
        }
    }

    /** What it does to those near it only by standing there: daylight takes both auras from it. */
    private void listAuras(DefinedEnemyMob mob) {
        if (!mob.leadsAllies() || !mob.validTarget() || mob.inDaylight()) {
            return;
        }
        if (mob.definition().supportAura().isPresent()) {
            this.heard.addStanding(Cue.LOOP_ENEMY_AURA, sourceOf(mob), mob.getX());
        }
        if (mob.definition().disruption().isPresent() && this.voices.jamsAloud(bodyOf(mob))) {
            this.heard.addStanding(Cue.LOOP_JAM, sourceOf(mob), mob.getX());
        }
    }

    /** Asked only for what is heard: most of a crowd is silent, and a source each would be made for nothing. */
    private static SoundSource sourceOf(DefinedEnemyMob mob) {
        return new SoundSource.Enemy(mob.id());
    }

    private static BodyArchetype bodyOf(DefinedEnemyMob mob) {
        return mob.definition().archetype();
    }
}
