package td.sound.listen;

import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection.Fate;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPhase;
import td.enemy.PhaseTurn;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.util.TickRate;

import java.util.Optional;
import java.util.OptionalInt;

/**
 * What the bosses let be heard: what the fight of every boss has, its arrival, its phases and its end, by the boss's own
 * cues or by those for all, and what only one has, by its own reader. The storm's twins have a reader of their own.
 */
final class BossSoundings {

    /** For how long before it enters one that is heard to come near is. */
    private static final int APPROACH_TICKS = Math.round(TickRate.TICKS_PER_SECOND * 2.7f);

    private final EnemyMob[] enemies;
    private final BossCues cues;
    private final BossReaders readers;
    private final double standstill;
    private final SoundingList heard;

    /** @param standstill how long the standstill the game is in lasts, in seconds; 0 for none */
    BossSoundings(EnemyMob[] enemies, BossCues cues, BossReaders readers, double standstill, SoundingList heard) {
        this.enemies = enemies;
        this.cues = cues;
        this.readers = readers;
        this.standstill = standstill;
        this.heard = heard;
    }

    void list() {
        for (EnemyMob enemy : this.enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (EnemySoundings.isShown(mob)) {
                this.list(mob);
            } else if (mob.entersWithin(APPROACH_TICKS) && isToldHere(mob)) {
                this.listApproach(mob);
            }
        }
    }

    private void list(DefinedEnemyMob mob) {
        if (isToldHere(mob)) {
            this.listArrival(mob);
            this.listPhase(mob);
            this.listEnd(mob);
        }
        Optional<BossReader> own = this.readers.of(mob.definition().archetype());
        if (own.isPresent()) {
            own.get().list(mob, this.heard);
        }
    }

    /** The one thing heard of a body that the board does not show yet: the player has seen it in the wave to come. */
    private void listApproach(DefinedEnemyMob mob) {
        Optional<Cue> own = this.ownCue(mob, BossMoment.APPROACH);
        if (own.isPresent()) {
            this.heard.addStanding(own.get(), new SoundSource.Enemy(mob.id()), mob.getX());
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
     * Stands for as long as it lives, wherever it is meanwhile, so that it is heard once. What broke off a boss was there
     * all along.
     */
    private void listArrival(DefinedEnemyMob mob) {
        Optional<Cue> own = this.ownCue(mob, BossMoment.ARRIVAL);
        if (own.isPresent() && !mob.isDead() && mob.appearance().fight().brokeOffAt().isEmpty()) {
            this.heard.addStanding(own.get(), new SoundSource.Enemy(mob.id()), mob.getX());
        }
    }

    /**
     * Numbered by the phase, so that each is heard once. One the game stands still for is the game's own sound, since the
     * pieces a boss breaks into share one standstill, and is heard for every boss, its blow as the boss is seen to break; one that begins in play only by its own cue.
     */
    private void listPhase(DefinedEnemyMob mob) {
        MobPhase phase = mob.appearance().phase();
        if (mob.isDead() || phase.reached() == 0) {
            return;
        }
        Optional<Cue> own = this.ownCue(mob, BossMoment.phase(phase.reached()));
        if (phase.turnShare() < 1f) {
            Cue cue = own.orElse(Cue.BOSS_PHASE);
            if ((PhaseTurn.BREAK_SHARE - phase.turnShare()) * this.standstill <= BossCues.leads(cue)) {
                this.heard.addKept(cue, SoundSource.game(), phase.reached(), mob.getX());
            }
        } else if (own.isPresent() && this.beganInPlay(mob)) {
            this.heard.addKept(own.get(), new SoundSource.Enemy(mob.id()), phase.reached(), mob.getX());
        }
    }

    /** Whether the phase it has come to began lately and shows, and the game did not stand still for it. */
    private boolean beganInPlay(DefinedEnemyMob mob) {
        MobPhase phase = mob.appearance().phase();
        OptionalInt since = mob.moments().ticksSince(Moment.PHASE_BEGAN, this.heard.time());
        return since.isPresent() && this.heard.isRecent(this.heard.tickOf(since.getAsInt()))
                && phase.shown() == phase.reached() && (phase.brokeInPlay() || phase.cameQuietly());
    }

    private void listEnd(DefinedEnemyMob mob) {
        OptionalInt since = mob.moments().ticksSince(Moment.DEATH, this.heard.time());
        if (since.isPresent() && endsAFight(mob)) {
            this.heard.addKept(this.ownCue(mob, BossMoment.END).orElse(Cue.BOSS_DOWN), new SoundSource.Enemy(mob.id()),
                    this.heard.tickOf(since.getAsInt()), mob.getX());
        }
    }

    /** Whether a phase of {@code mob} began at {@code tick}, or its fight ended with it then, that has a cue of its own. */
    boolean hasItsOwnMomentAt(DefinedEnemyMob mob, long tick) {
        return isToldHere(mob) && (this.came(mob, Moment.PHASE_BEGAN, tick)
                && this.ownCue(mob, BossMoment.phase(mob.appearance().phase().reached())).isPresent()
                || endsAFight(mob) && this.came(mob, Moment.DEATH, tick) && this.ownCue(mob, BossMoment.END).isPresent());
    }

    private boolean came(DefinedEnemyMob mob, Moment moment, long tick) {
        OptionalInt since = mob.moments().ticksSince(moment, this.heard.time());
        return since.isPresent() && this.heard.tickOf(since.getAsInt()) == tick;
    }

    private Optional<Cue> ownCue(DefinedEnemyMob mob, BossMoment moment) {
        return this.cues.of(mob.definition().archetype(), moment);
    }
}
