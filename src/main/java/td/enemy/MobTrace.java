package td.enemy;

import td.effect.ActiveEffects;
import td.util.ThreadConfined;

/**
 * One mob's trace as the mob holds it: the observer its parts report to, which is off until an observation starts
 * and off again after its last line, and what a trace says of the whole mob: who it is, and all of it at once.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobTrace {

    private final long id;
    private final EnemyDefinition definition;
    private final Rank rank;
    private final MobHealth health;
    private final MobStats stats;
    private final ActiveEffects effects;
    private final MobLife life;

    private MobObserver observer = MobObserver.off();

    MobTrace(long id, EnemyDefinition definition, Rank rank, MobHealth health, MobStats stats, ActiveEffects effects,
             MobLife life) {
        this.id = id;
        this.definition = definition;
        this.rank = rank;
        this.health = health;
        this.stats = stats;
        this.effects = effects;
        this.life = life;
    }

    boolean isOn() {
        return this.observer.isOn();
    }

    /** Where what happens to the mob, and what its abilities do, is reported. */
    MobObserver observer() {
        return this.observer;
    }

    MobLabel label() {
        return new MobLabel(this.id, this.definition.title(), this.rank, this.health.max());
    }

    /** Hands its events to {@code observer} from now on, starting with a full snapshot. */
    void start(MobObserver observer, String via) {
        this.observer = observer;
        observer.start(via, this.snapshot(), this.effects);
    }

    /** The last line of its trace, then no more; nothing if it isn't observed. */
    void end(String how) {
        this.observer = this.observer.end(how, this.life.ticksLived(), this.effects);
    }

    void reportSnapshot() {
        if (this.observer.isOn()) {
            this.observer.snapshot(this.snapshot());
        }
    }

    /** Its health, every stat, its traits and its effects. */
    private MobSnapshot snapshot() {
        return MobSnapshot.of(this.health.current(), this.stats.base(), this.stats, this.stats.traits(), this.effects);
    }
}
