package td.sound.listen;

import td.enemy.AbilityCast;
import td.enemy.BodyArchetype;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments;
import td.sound.scene.Cue;
import td.sound.scene.Ending;
import td.sound.scene.SoundSource;
import td.util.ThreadConfined;

import java.util.HashSet;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/** What the enemies let be heard, in one look at each: its end, its casts, the hit it dodged, that it hides no longer, the shield it lost and the auras it carries. */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class EnemySoundings {

    private final EnemyMob[] enemies;
    private final EnemyVoices voices;
    private final BossSoundings bosses;
    private final RoundSight round;
    private final SoundingList heard;
    /** The ids of those that tell the deaths of whom they called; empty until one asks. */
    private Optional<Set<Long>> tellers = Optional.empty();

    /** @param bosses whose own cues some of what these enemies do is part of */
    EnemySoundings(EnemyMob[] enemies, EnemyVoices voices, BossSoundings bosses, RoundSight round, SoundingList heard) {
        this.enemies = enemies;
        this.voices = voices;
        this.bosses = bosses;
        this.round = round;
        this.heard = heard;
    }

    void list() {
        for (EnemyMob enemy : this.enemies) {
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
            this.listUnhiding(mob);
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

    /** Some cost no life, and none does once the level is decided. */
    private void listLeak(DefinedEnemyMob mob, long tick) {
        OptionalInt decidedAt = this.round.decidedAt();
        if (mob.livesOnLeak() > 0 && (decidedAt.isEmpty() || tick <= decidedAt.getAsInt())) {
            this.heard.addKept(Cue.SIG_LIFE_LOST, sourceOf(mob), tick, mob.getX());
        }
    }

    /** What falls with its caller is part of that one's end. */
    private void listDeath(DefinedEnemyMob mob, long tick) {
        if (BossSoundings.endsAFight(mob) || mob.fellWithItsCaller()) {
            return;
        }
        Optional<Cue> death = this.voices.deathOf(bodyOf(mob), mob.getRank());
        if (death.isPresent() && this.round.ending() != Ending.LOST && this.heard.isRecent(tick) && !this.isToldByItsCaller(mob)) {
            this.heard.addKept(death.get(), sourceOf(mob), tick, mob.getX());
        }
    }

    /** Asked only for one that died lately: the first that somebody called has whoever tells such deaths looked for among all. */
    private boolean isToldByItsCaller(DefinedEnemyMob mob) {
        if (mob.caller().isEmpty()) {
            return false;
        }
        if (this.tellers.isEmpty()) {
            this.tellers = Optional.of(this.thoseThatTellOfTheirCalled());
        }
        return this.tellers.get().contains(mob.caller().getAsLong());
    }

    private Set<Long> thoseThatTellOfTheirCalled() {
        Set<Long> ids = new HashSet<>();
        for (EnemyMob enemy : this.enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (!this.voices.letsItsCalledDieAloud(bodyOf(mob))) {
                ids.add(mob.id());
            }
        }
        return ids;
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
        Optional<CastWindUp> windUp = mob.moments().casting().windUp();
        if (windUp.isEmpty()) {
            return;
        }
        Optional<Cue> voice = this.voices.windUpOf(bodyOf(mob), windUp.get().family());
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

    private void listUnhiding(DefinedEnemyMob mob) {
        OptionalInt since = mob.moments().ticksSince(MobMoments.Moment.UNHIDDEN, this.heard.time());
        if (since.isPresent() && !mob.isDead()) {
            this.heard.addRecent(Cue.EN_UNVEIL, sourceOf(mob), this.heard.tickOf(since.getAsInt()), mob.getX());
        }
    }

    /** Not of a shield that broke on the tick of a boss's own phase or end: the blow that did both is told by that. */
    private void listShieldBreak(DefinedEnemyMob mob) {
        OptionalInt since = mob.moments().ticksSince(MobMoments.Moment.SHIELD_BROKEN, this.heard.time());
        if (since.isEmpty() || !this.voices.breaksShieldsAloud(bodyOf(mob))) {
            return;
        }
        long tick = this.heard.tickOf(since.getAsInt());
        if (!this.bosses.hasItsOwnMomentAt(mob, tick)) {
            this.heard.addRecent(Cue.EN_SHIELD_BREAK, sourceOf(mob), tick, mob.getX());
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
