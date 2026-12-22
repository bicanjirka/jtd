package td.enemy;

import td.effect.EffectKind;
import td.stat.EnemyStat;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * One mob's abilities and the state each keeps between ticks: each tick it draws each one's moment, then, in the order
 * the definition lists them, fires each instant one whose trigger holds and lines up the rest to be cast one at a
 * time. While anything is observed, what they put on others is named after the mob. On a tick another mob turns time
 * back, what fires waits for its next tick and no cast starts or lands.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobAbilities {

    private final List<Ability> abilities;
    private final List<AbilityState> states;
    private final MobCasting casting;
    // What fired on a tick another mob turned time back, by place in the list, in the order it fired.
    private final List<Integer> heldBack = new ArrayList<>(0);

    /** {@code casting} is the mob's own, which the frame build reads. */
    MobAbilities(List<Ability> abilities, MobCasting casting) {
        this.abilities = abilities;
        this.casting = casting;
        this.states = abilities.stream().map(a -> AbilityState.forTrigger(a.trigger())).toList();
    }

    /** How near the first told as {@code term} that counts in phase {@code reached} is to firing, 0 to 1; 0 if none does. */
    float waited(AbilityTerm term, int reached) {
        for (int i = 0; i < this.abilities.size(); i++) {
            Ability ability = this.abilities.get(i);
            if (ability.term() == term && ability.phases().holds(reached)) {
                return this.states.get(i).waited(ability.trigger());
            }
        }
        return 0f;
    }

    /** Whether something that comes as phase {@code reached} begins has yet to. */
    boolean waitsToBegin(int reached) {
        for (int i = 0; i < this.abilities.size(); i++) {
            if (this.abilities.get(i).trigger().equals(new PhaseBeganTrigger(reached)) && !this.states.get(i).isFired()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Every ability that winds up and counts in phase {@code reached}, in the definition's order, as it stands for a
     * caster at {@code healthFraction} of its health.
     */
    List<CastState> casts(int reached, float healthFraction, AbilityText.Words words) {
        List<CastState> casts = new ArrayList<>();
        for (int i = 0; i < this.abilities.size(); i++) {
            Ability ability = this.abilities.get(i);
            if (!ability.cast().isInstant() && ability.phases().holds(reached)) {
                casts.add(CastState.idle(ability.term(), AbilityText.of(ability, words), ability.cast(),
                                ability.startsOverWhenBroken())
                        .withStage(this.stageOf(i), (float) this.casting.woundTicks(i).orElse(0))
                        .withNextTicks(this.states.get(i).dueIn(ability.trigger(), healthFraction)));
            }
        }
        return casts;
    }

    private CastState.Stage stageOf(int index) {
        if (this.casting.woundTicks(index).isPresent()) {
            return CastState.Stage.CASTING;
        }
        if (this.casting.holds(index)) {
            return CastState.Stage.WAITING;
        }
        boolean once = this.abilities.get(index).trigger().occasion() == AbilityTrigger.Occasion.ONCE;
        return once && this.states.get(index).isFired() ? CastState.Stage.SPENT : CastState.Stage.IDLE;
    }

    /** Whether it stands still to cast. */
    boolean isFocused() {
        return this.casting.isFocused();
    }

    /** Breaks what it is casting on its next tick, as a hit that interrupts does. */
    void requestBreak() {
        this.casting.requestBreak();
    }

    /**
     * Once per live tick of {@code caster}: what it does, all of it or what a Silence leaves. Its disruption reaches the
     * towers only from the board, and not out of daylight.
     */
    void tick(DefinedEnemyMob caster, GameWorld world, int gameTime) {
        this.releaseHeldBack(caster, world, gameTime);
        if (caster.validTarget() && !caster.inDaylight()) {
            caster.definition().disruption().ifPresent(aura ->
                    world.disruptions().add(caster.getX(), caster.getY(), aura, caster.cellSize()));
        }
        if (caster.isSilenced()) {
            this.breakCast(caster, gameTime);
            this.evaluateSilenced(caster, world, gameTime);
        } else {
            this.evaluateAll(caster, world, gameTime);
        }
    }

    /** {@code caster} died: fires what answers its death, unless it fell with its caller, and its casts are lost. */
    void evaluateDeath(DefinedEnemyMob caster, GameWorld world, int gameTime) {
        this.casting.drop(gameTime);
        this.heldBack.clear();
        if (caster.life().answersItsDeath()) {
            this.evaluateAll(caster, world, gameTime);
        }
    }

    /** Does what fired while time turned back, once time no longer does. */
    void releaseHeldBack(DefinedEnemyMob caster, GameWorld world, int gameTime) {
        if (this.heldBack.isEmpty() || world.enemies().holdsBack(caster.id(), gameTime)) {
            return;
        }
        List<Integer> due = List.copyOf(this.heldBack);
        this.heldBack.clear();
        for (int index : due) {
            AbilityExecutor.execute(this.abilities.get(index).action(),
                    new MobAbilityContext(caster, world, gameTime, this.states.get(index).source()));
        }
    }

    /** Executes ability {@code index} now, or once time no longer turns back. */
    private void execute(int index, MobAbilityContext context, GameWorld world, int gameTime) {
        if (world.enemies().holdsBack(context.caster().id(), gameTime)) {
            this.heldBack.add(index);
        } else {
            AbilityExecutor.execute(this.abilities.get(index).action(), context);
        }
    }

    /** Evaluates every ability of {@code caster} at {@code gameTime}, then winds up what it casts. */
    private void evaluateAll(DefinedEnemyMob caster, GameWorld world, int gameTime) {
        EnemyObservation observation = world.enemyObservation();
        if (observation.anyObserved() && !this.abilities.isEmpty()) {
            observation.during("#" + caster.id(), () -> this.evaluateEach(caster, world, gameTime));
        } else {
            this.evaluateEach(caster, world, gameTime);
        }
    }

    /**
     * Evaluates only what nothing that stops or silences {@code caster} keeps from firing.
     */
    private void evaluateSilenced(DefinedEnemyMob caster, GameWorld world, int gameTime) {
        EnemyObservation observation = world.enemyObservation();
        if (observation.anyObserved() && !this.abilities.isEmpty()) {
            observation.during("#" + caster.id(), () -> this.fireNeverHeldBack(caster, world, gameTime));
        } else {
            this.fireNeverHeldBack(caster, world, gameTime);
        }
    }

    private void fireNeverHeldBack(DefinedEnemyMob caster, GameWorld world, int gameTime) {
        for (int i = 0; i < this.abilities.size(); i++) {
            Ability ability = this.abilities.get(i);
            if (ability.neverHeldBack()) {
                MobAbilityContext context = new MobAbilityContext(caster, world, gameTime, this.states.get(i).source());
                if (fires(ability, this.states.get(i), context, gameTime)) {
                    this.execute(i, context, world, gameTime);
                }
            }
        }
    }

    /**
     * Breaks what {@code caster} is casting, as a Freeze, a Daze or a Silence does. A periodic ability waits a full
     * interval again; one that fires only once, or {@link Ability#waitsOutHolds}, starts its wind-up over once the caster
     * is free; one that waits on the caster being left alone waits for that again.
     */
    private void breakCast(DefinedEnemyMob caster, int gameTime) {
        OptionalInt broken = this.casting.breakRunning(gameTime);
        if (broken.isEmpty()) {
            return;
        }
        int index = broken.getAsInt();
        Ability ability = this.abilities.get(index);
        if (ability.cast().stance() == CastStance.FOCUSED) {
            caster.castStanceChanged();
        }
        if (this.states.get(index).castsAgainFirst(ability)) {
            this.casting.awaitFirst(index);
        }
        MobObserver observer = caster.trace().observer();
        if (observer.isOn()) {
            observer.report(new MobEvent.CastBroken(ability.term(), breaker(caster)));
        }
    }

    /** What broke a cast, for a trace: what stops or silences the caster, else a hit. */
    private static String breaker(DefinedEnemyMob caster) {
        for (EffectKind kind : EffectKind.stopping()) {
            if (caster.hasEffect(kind)) {
                return kind.title();
            }
        }
        return caster.hasEffect(EffectKind.SILENCED) ? EffectKind.SILENCED.title() : "a hit";
    }

    /**
     * Whether {@code ability} fires this tick: its trigger fires and it is not resting from its last answer. The
     * trigger is asked even while it rests, so what it keeps track of stays current, but not outside the ability's phases.
     */
    private static boolean fires(Ability ability, AbilityState state, MobAbilityContext context, int gameTime) {
        if (!ability.phases().holds(context.phaseReached())
                || !AbilityEvaluator.shouldFire(ability.trigger(), state, context) || state.isResting(gameTime)) {
            return false;
        }
        state.restUntil(gameTime + ability.cooldownTicks());
        return true;
    }

    private void evaluateEach(DefinedEnemyMob caster, GameWorld world, int gameTime) {
        if (this.casting.isBreakPending()) {
            this.breakCast(caster, gameTime);
        }
        boolean alive = !caster.isDead();
        for (int i = 0; i < this.abilities.size(); i++) {
            Ability ability = this.abilities.get(i);
            if (!alive && ability.trigger().occasion() != AbilityTrigger.Occasion.DEATH) {
                continue;
            }
            AbilityState state = this.states.get(i);
            state.drawMoment(ability.trigger(), world.random());
            MobAbilityContext context = new MobAbilityContext(caster, world, gameTime, state.source());
            if (fires(ability, state, context, gameTime)) {
                if (ability.cast().isInstant()) {
                    this.execute(i, context, world, gameTime);
                } else if (alive && !this.casting.holds(i)) {
                    ability.action().calledFor(caster);
                    this.casting.await(i);
                }
            }
        }
        if (alive) {
            this.cast(caster, world, gameTime);
        }
    }

    /**
     * Forgets what it would cast out of the ability's phases, starts the next cast if it is free to, and releases the
     * running one once it is wound up; neither of those as time turns.
     */
    private void cast(DefinedEnemyMob caster, GameWorld world, int gameTime) {
        boolean wasFocused = this.casting.isFocused();
        if (this.casting.forgetLapsed(this.abilities, caster.life().phase().reached(), gameTime) && wasFocused) {
            caster.castStanceChanged();
        }
        if (world.enemies().isTimeTurning(gameTime)) {
            return;
        }
        OptionalInt started = this.casting.startNext(this.abilities);
        if (started.isPresent()) {
            Ability ability = this.abilities.get(started.getAsInt());
            if (ability.cast().stance() == CastStance.FOCUSED) {
                caster.castStanceChanged();
            }
            MobObserver observer = caster.trace().observer();
            if (observer.isOn()) {
                observer.report(new MobEvent.CastStarted(ability.term(), ability.cast()));
            }
        }
        if (this.casting.windUp(caster.stats().value(EnemyStat.CAST_SPEED), gameTime)) {
            int index = this.casting.release(gameTime);
            Ability ability = this.abilities.get(index);
            if (ability.cast().stance() == CastStance.FOCUSED) {
                caster.castStanceChanged();
            }
            AbilityExecutor.execute(ability.action(),
                    new MobAbilityContext(caster, world, gameTime, this.states.get(index).source()));
        }
    }
}
