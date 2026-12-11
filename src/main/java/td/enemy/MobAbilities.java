package td.enemy;

import td.effect.EffectKind;
import td.stat.EnemyStat;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.List;
import java.util.OptionalInt;

/**
 * One mob's abilities and the state each keeps between ticks: each tick it draws each one's moment, then, in the order
 * the definition lists them, fires each instant one whose trigger holds and lines up the rest to be cast one at a
 * time. While anything is observed, what they put on others is named after the mob.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobAbilities {

    private final List<Ability> abilities;
    private final List<AbilityState> states;
    private final MobCasting casting;
    private final MobFreezer freezer;
    private final MobCandles candles;
    private final MobPurges purges = new MobPurges();
    private final RunShadow shadow;
    private final MobHaunt haunt;
    private final MobSignals signals;

    /** {@code casting} and {@code phase} are the mob's own, which the frame build reads; {@code stretches} is what it may haunt. */
    MobAbilities(List<Ability> abilities, MobCasting casting, MobPhase phase, List<HauntedStretch> stretches) {
        this.abilities = abilities;
        this.casting = casting;
        this.freezer = new MobFreezer(abilities, casting, phase);
        this.candles = MobCandles.of(abilities);
        this.shadow = RunShadow.of(abilities);
        this.haunt = MobHaunt.of(stretches, abilities);
        this.signals = MobSignals.of(abilities);
        this.states = abilities.stream().map(a -> AbilityState.forTrigger(a.trigger())).toList();
    }

    /** How the mob freezes towers, if it freezes any. */
    MobFreezer freezer() {
        return this.freezer;
    }

    /** The stretches it haunts, if any. */
    MobHaunt haunt() {
        return this.haunt;
    }

    /** The candles it keeps, if any. */
    MobCandles candles() {
        return this.candles;
    }

    /** What it has purged itself of, if it ever does. */
    MobPurges purges() {
        return this.purges;
    }

    /** The shadow it chases, if it chases one. */
    RunShadow shadow() {
        return this.shadow;
    }

    /** The signals it sends, if any. */
    MobSignals signals() {
        return this.signals;
    }

    /** How near the one that sends others in its mob's place in {@code phase} is to it, 0 to 1; 0 if none does. */
    float leaving(int phase) {
        for (int i = 0; i < this.abilities.size(); i++) {
            Ability ability = this.abilities.get(i);
            float waited = ability.action().sendsInPlace() ? this.states.get(i).waited(ability.trigger(), phase) : 0f;
            if (waited > 0f) {
                return waited;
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
        this.freezer.keepDark(world, caster, gameTime);
        if (caster.validTarget() && !caster.inDaylight()) {
            caster.definition().disruption().ifPresent(aura ->
                    world.disruptions().add(caster.getX(), caster.getY(), aura, caster.cellSize()));
        }
        if (caster.isSilenced()) {
            this.breakCast(caster, gameTime);
            this.evaluateSilenced(caster, world, gameTime);
        } else {
            this.evaluate(caster, world, gameTime);
        }
    }

    /**
     * Evaluates every ability of {@code caster} at {@code gameTime}, then winds up what it casts.
     */
    private void evaluate(DefinedEnemyMob caster, GameWorld world, int gameTime) {
        this.candles.follow(caster, gameTime);
        this.shadow.follow(caster, gameTime);
        this.signals.follow(caster, gameTime);
        this.evaluateAll(caster, world, gameTime);
    }

    /** {@code caster} died: fires what answers its death, and its casts are lost. */
    void evaluateDeath(DefinedEnemyMob caster, GameWorld world, int gameTime) {
        this.casting.drop();
        this.evaluateAll(caster, world, gameTime);
    }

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
        this.candles.follow(caster, gameTime);
        this.shadow.follow(caster, gameTime);
        this.signals.follow(caster, gameTime);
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
                    AbilityExecutor.execute(ability.action(), context);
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
     * trigger is asked even while it rests, so what it keeps track of stays current.
     */
    private static boolean fires(Ability ability, AbilityState state, MobAbilityContext context, int gameTime) {
        if (!AbilityEvaluator.shouldFire(ability.trigger(), state, context) || state.isResting(gameTime)) {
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
            if (!alive && !ability.trigger().answersDeath()) {
                continue;
            }
            AbilityState state = this.states.get(i);
            state.drawMoment(ability.trigger(), world.random());
            MobAbilityContext context = new MobAbilityContext(caster, world, gameTime, state.source());
            if (fires(ability, state, context, gameTime)) {
                if (ability.cast().isInstant()) {
                    AbilityExecutor.execute(ability.action(), context);
                } else if (alive && !this.casting.holds(i)) {
                    this.signals.calledFor(ability.action());
                    this.casting.await(i);
                }
            }
        }
        if (alive) {
            this.cast(caster, world, gameTime);
        }
    }

    /** Starts the next cast if it is free to, and releases the running one once it is wound up. */
    private void cast(DefinedEnemyMob caster, GameWorld world, int gameTime) {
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
        if (this.casting.windUp(caster.stats().value(EnemyStat.CAST_SPEED))) {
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
