package td.enemy;

import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Cleanse;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.stat.EnemyStat;
import td.util.ThreadConfined;
import td.world.GameWorld;
import td.zone.ZoneKind;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;

/**
 * The one concrete {@link EnemyMob}: behaviour comes entirely from its {@link EnemyDefinition}'s
 * traits and abilities. Reaching the path's end charges a leak and kills the mob through the same
 * fade path as a combat kill.
 * <p>
 * Everything a mob is born with is {@code final} and set by the constructor; mutable state is
 * owned by the game-loop thread.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class DefinedEnemyMob implements EnemyMob {

    private final GameWorld gameWorld;
    private final EnemyDefinition definition;
    private final Rank rank;
    private final int price;
    private final float pay;
    private final int pathIndex;
    private final float bodyScale;
    private final MobAbilities abilities;
    private final MobEffects effects;
    private final PathMotion motion;
    private final MobMoments moments = new MobMoments();
    private final MobLife life;
    private final MobTrace trace;
    private final MobHealth health;
    private final HitLanding landing;
    private final MobRecovery recovery;
    private final MobAppearance appearance;
    private final MobStats stats;
    private final long id;
    private final OptionalLong caller;

    // Counts from spawn, so a fresh mob does not trivially satisfy an idle threshold.
    private int ticksSinceLastHit;
    private int dodges;

    public DefinedEnemyMob(EnemyDefinition definition, GameWorld gameWorld, SpawnParameters spawnParameters, Rank rank) {
        this.gameWorld = gameWorld;
        this.id = gameWorld.enemies().recordBirth();
        this.caller = spawnParameters.caller();
        this.definition = definition;
        this.rank = rank;
        this.price = spawnParameters.price();
        this.pay = spawnParameters.pay();
        // Divided after the spawn shape's multiplier, which the wave already applied to the health.
        // A share of another mob's health was scaled with that.
        int healthPoints = spawnParameters.healthIsFinal() ? spawnParameters.health()
                : Math.round(spawnParameters.health() / definition.healthDivisor() * gameWorld.playtestRules().enemyHealthScale());
        this.health = new MobHealth(DamageUnits.ofPoints(healthPoints));
        this.pathIndex = spawnParameters.pathIndex();
        this.life = new MobLife(this.id, definition, spawnParameters, gameWorld.enemies(), this.moments, this.health);
        this.abilities = new MobAbilities(definition.abilities(), this.moments.casting(), this.life.phase());
        this.stats = new MobStats(
                definition.baseStats().with(EnemyStat.MOVE_SPEED, definition.baseSpeed() * spawnParameters.speedMultiplier()),
                definition.traitsFor(gameWorld.damageTally().mix(), this.getMaxHealthPoints()), this.health, this.moments.casting(),
                this.life.phase());
        this.effects = new MobEffects(this.stats.live(), this.stats, this.health, rank);
        this.landing = new HitLanding(this.health, this.stats.live(), this.moments, this.stats, gameWorld.random(),
                gameWorld.damageTally());
        this.recovery = new MobRecovery(this.health, this.effects, this.moments, this.stats, this::kill);
        this.bodyScale = definition.archetype().radiusOn(gameWorld.getBoard().scale(), rank) * spawnParameters.sizeMultiplier();
        this.motion = new PathMotion(gameWorld.level().pathAt(this.pathIndex), spawnParameters.localOffset(), gameWorld::getBoard);
        this.trace = new MobTrace(this.id, definition, rank, this.health, this.stats, this.stats.live(), this.life);
        this.appearance = new MobAppearance(this.motion, this.life, this.effects, this.recovery, this.moments,
                this.abilities);
    }

    public <R> R accept(EnemyMobVisitor<R> visitor) {
        return visitor.visitDefined(this);
    }

    /** When each thing last happened to it, for the frame build and its own triggers to read. */
    public MobMoments moments() {
        return this.moments;
    }

    /** How it appears between the last tick and this one, for the frame build. */
    public MobAppearance appearance() {
        return this.appearance;
    }

    /** It began or stopped standing still to cast, which its speed follows. */
    void castStanceChanged() {
        this.stats.invalidate();
    }

    /** Unique among the mobs built in its world, from the moment it is built. */
    public long id() {
        return this.id;
    }

    /** The {@link #id} of the mob that called it; empty for a wave's own and for a body another broke into. */
    public OptionalLong caller() {
        return this.caller;
    }

    /** The mob that called it, dead or not; empty once that is listed no more, and for one nobody called. */
    public Optional<DefinedEnemyMob> callerMob() {
        return this.gameWorld.enemies().callerOf(this);
    }

    /** Whether the dev panel observes it: every event it goes through is written to the log. */
    public boolean isObserved() {
        return this.trace.isOn();
    }

    /** Its trace: where what happens to it is reported, and how an observation of it starts and ends. */
    MobTrace trace() {
        return this.trace;
    }

    public int getHealth() {
        return this.health.current();
    }

    /** Full health in points, after every divisor and spawn-shape multiplier. */
    @Override
    public int getMaxHealthPoints() {
        return this.health.max() / DamageUnits.PER_POINT;
    }

    public int getBounty() {
        return this.price;
    }

    @Override
    public int credits() {
        return this.life.fight().credits();
    }

    @Override
    public int score() {
        return this.life.fight().goesOn() ? 0 : this.life.fight().score().map(boss -> boss.at(this.pathShare()))
                .orElseGet(() -> this.rank.scoreFor(this.price));
    }

    /** The share of its bounty a kill pays in credits, which what it spawns inherits. */
    float pay() {
        return this.pay;
    }

    @Override
    public long entryOrdinal() {
        return this.life.entryOrdinal();
    }

    @Override
    public boolean walkedWithin(double x, double y, double radius) {
        return this.motion.walkedWithin(x, y, radius);
    }

    @Override
    public float getHealthFraction() {
        return this.health.fraction();
    }

    @Override
    public boolean isInactive() {
        return this.life.isWaiting();
    }

    public boolean isDead() {
        return this.life.isDead();
    }

    /** Inherited by an ability spawn. */
    @Override
    public Rank getRank() {
        return this.rank;
    }

    @Override
    public boolean appliesEffects() {
        return this.definition.abilities().stream().anyMatch(ability -> ability.action().appliesEffects());
    }

    @Override
    public boolean regenerates() {
        return this.recovery.restoredPerTick() > 0f;
    }

    public EnemyDefinition definition() {
        return this.definition;
    }

    @Override
    public float getBodyScale() {
        return this.bodyScale;
    }

    public double getX() {
        return this.motion.x();
    }

    public double getY() {
        return this.motion.y();
    }

    public int getProgression() {
        return this.motion.progression();
    }

    @Override
    public float pathShare() {
        return this.motion.share();
    }

    @Override
    public double distanceToExit() {
        return this.motion.distanceToEnd();
    }

    /** Places this mob anywhere along its path, so an ability spawn appears where its parent was. */
    void jumpToDistance(double distanceIntoLap) {
        this.motion.jumpTo(distanceIntoLap);
    }

    /** Moves it {@code pixels} further along its path at once, stopping short of either end: a shove, not a walk. */
    void shoveAlong(double pixels) {
        this.motion.shove(pixels);
    }

    /**
     * Places it {@code pixels} along its path from here, back along it if negative, stopping short of where the path
     * leaves the board or enters it.
     *
     * @return how far it came
     */
    double throwAlong(double pixels) {
        return this.motion.throwBy(pixels);
    }

    /** Turns health back towards what it was {@code windowTicks} ago, as {@link MobRecovery#rewind} says. */
    void rewind(int windowTicks) {
        if (!this.isDead()) {
            this.recovery.rewind(windowTicks, this.trace.observer());
        }
    }

    /** Passed on by an ability spawn so the new mob stays on its parent's path. */
    int pathIndex() {
        return this.pathIndex;
    }

    /** Places this freshly built mob where {@code other} is on the path. */
    void spawnAtSamePositionAs(DefinedEnemyMob other) {
        this.jumpToDistance(other.motion.distanceIntoLap());
    }

    /** Resolved {@link EnemyStat#MOVE_SPEED}, after traits and effects. */
    public float getSpeed() {
        return this.stats.speed();
    }

    @Override
    public Vec2 positionAfter(int ticks) {
        return this.motion.positionAfter(this.getSpeed() * ticks);
    }

    /** What its stats resolve to now, and for the inspection what they are made of. */
    public MobStats stats() {
        return this.stats;
    }

    /** The board's cell size in pixels. */
    public float cellSize() {
        return this.gameWorld.getBoard().scale();
    }

    /**
     * Every kind that is active, and a freeze while its meter runs, ordered by the tick it was last gained (oldest
     * first, ties in kind order).
     */
    List<EffectKind> effectKindsByGain() {
        Set<EffectKind> kinds = EnumSet.noneOf(EffectKind.class);
        kinds.addAll(this.stats.live().activeKinds());
        if (this.effects.freezeRunning()) {
            kinds.add(EffectKind.FREEZE);
        }
        return this.moments.inGainedOrder(kinds);
    }

    /** Applies what {@link EffectAdmission} makes of the effect; a heal it had when Backlash lands strikes at once. */
    public void applyEffect(Effect effect) {
        this.applyEffect(effect, AttackOrigin.none());
    }

    @Override
    public void applyEffect(Effect effect, AttackOrigin from) {
        if (!this.life.errand().isAway()) {
            this.effects.apply(effect, from, this.trace.observer());
        }
    }

    /** The share of its authored time the next freeze would last, while the time already spent frozen tells. */
    OptionalDouble nextFreezeShare() {
        return this.effects.nextFreezeShare();
    }

    /** Ends every effect at once, a lasting mark included. */
    public void clearEffects() {
        this.effects.clear(this.gameWorld.enemyObservation().causeOr("cleared"), this.trace.observer());
    }

    /** Back to full health at once. Nothing is credited, and a dead mob stays dead. */
    public void restoreHealth() {
        if (!this.isDead()) {
            int before = this.health.current();
            this.health.restore();
            this.stats.invalidate();
            if (this.trace.isOn()) {
                this.trace.observer().healthChanged(this.gameWorld.enemyObservation().causeOr("restored"), before,
                        this.health.current());
            }
        }
    }

    @Override
    public void lift(Cleanse cleanse) {
        this.effects.lift(cleanse, this.trace.observer());
    }

    @Override
    public boolean standsOn(ZoneKind kind) {
        return this.effects.groundReach(kind) != GroundReach.NONE;
    }

    @Override
    public boolean heldBy(ZoneKind kind) {
        return this.effects.groundReach(kind) == GroundReach.FULL;
    }

    @Override
    public void holdStacks(EffectKind kind, int ticksPerStack, int cap) {
        this.effects.holdStacks(kind, ticksPerStack, cap);
    }

    @Override
    public float armorAndPlating() {
        return this.stats.armorAndPlating();
    }

    public void breakShield(float fraction) {
        this.effects.breakShield(fraction, this.trace.observer());
    }

    public boolean hasEffect(EffectKind kind) {
        return this.stats.live().has(kind);
    }

    @Override
    public List<Effect> activeEffects() {
        return this.stats.live().effects();
    }

    @Override
    public long damageTaken() {
        return this.health.damageTaken();
    }

    @Override
    public int effectStacks(EffectKind kind) {
        return this.stats.live().stacks(kind);
    }

    @Override
    public EnemyInspection.Fate fate() {
        return this.life.fate();
    }

    @Override
    public int livesOnLeak() {
        return this.definition.livesOnLeak();
    }

    /** This mob was replaced by its own spawn: it is gone, but neither killed nor leaked. */
    void markHatched() {
        this.life.hatched();
    }

    @Override
    public EnemyInspection inspect() {
        return EnemyInspection.of(this, this.gameWorld.getEnemyCatalog());
    }

    public Set<EffectKind> activeEffectKinds() {
        return this.stats.live().activeKinds();
    }

    /** Spawned, on the board, alive and not away. */
    public boolean validTarget() {
        return this.life.isReachable();
    }

    @Override
    public boolean isHidden() {
        return this.stats.isHidden();
    }

    @Override
    public boolean taunts() {
        return this.definition.taunts();
    }

    @Override
    public boolean leadsAllies() {
        return this.definition.supportAura().isPresent() || this.definition.disruption().isPresent();
    }

    /** Whether it stands in a Beacon's daylight, where it gives its allies no aura. */
    public boolean inDaylight() {
        return this.gameWorld.daylight().covers(this.getX(), this.getY());
    }

    /**
     * Applies a hit through {@link HitResolution}, paying the bounty if it kills. A no-op on a dead
     * mob, so only the first of several same-tick hits counts as the kill. A dodged hit changes nothing
     * but the dodge count: it is not even a hit for the idle timer.
     *
     * @return what reached health, capped at remaining health so overkill is not credited, and what a
     * shield absorbed; {@link HitResult#none()} if the mob is dead or untargetable
     */
    @Override
    public HitResult takeHit(Damage damage, AttackProfile attacker) {
        if (this.validTarget() && this.landing.dodges(attacker)) {
            this.dodges++;
            this.moments.markPending(Moment.DODGE);
            this.trace.observer().dodged(attacker.origin(), damage);
            return HitResult.dodge();
        }
        this.ticksSinceLastHit = 0;
        HitResult result = this.land(damage, attacker);
        if (attacker.interrupts()) {
            this.abilities.requestBreak();
        }
        // Health-dependent traits re-derive from the new health.
        this.stats.invalidate();
        return result;
    }

    /** Lands it through {@link HitLanding} while it is a valid target; a hit that empties its health kills it. */
    private HitResult land(Damage damage, AttackProfile attacker) {
        if (this.isDead()) {
            return HitResult.none();
        }
        HitResult result = HitResult.none();
        if (this.validTarget()) {
            result = this.landing.land(damage, attacker, this.trace.observer());
            this.abilities.freezer().hurtBy(attacker, result.credited());
            this.gameWorld.hitFeed().landed(this, result, attacker.delivery(), this.health.depleted());
        }
        if (this.health.depleted()) {
            this.trace.observer().killed(attacker.origin(), result.overkill());
            this.kill();
        } else if (result.critical()) {
            this.stats.critSurvived(this.life.ticksLived());
        }
        return result;
    }

    MobAbilities abilities() {
        return this.abilities;
    }

    /** Dies with the mob that called it. */
    void fallWithCaller() {
        if (!this.isDead()) {
            this.kill();
        }
    }

    private void kill() {
        this.life.fight().killed(this);
        this.life.killed(this);
    }

    /** How many hits it has dodged. */
    int dodges() {
        return this.dodges;
    }

    int ticksSinceLastHit() {
        return this.ticksSinceLastHit;
    }

    /**
     * Counts down the spawn delay; for a live mob that is not away resolves effects, moves and evaluates abilities;
     * on the tick its death is captured, evaluates abilities once more. A damage-over-time kill
     * skips movement.
     */
    public void doTick(int gameTime) {
        // doDamage() has no game time, and a hit can land in another phase of the same tick.
        this.moments.capturePending(gameTime);
        if (this.life.isWaiting()) {
            if (this.life.countDown()) {
                this.doTick(gameTime);
            }
            return;
        }
        if (this.isDead()) {
            // Gated on the death capture, not on death: a tower can kill this mob after its own
            // doTick already ran this tick.
            boolean now = this.moments.ticksSince(Moment.DEATH, gameTime).equals(OptionalInt.of(0));
            this.life.followEnd(now, this.gameWorld.phaseTurn());
            if (now) {
                this.abilities.evaluate(this, this.gameWorld, gameTime);
                this.trace.end(this.life.fate() == EnemyInspection.Fate.LEAKED ? "leaked" : "killed");
            }
            return;
        }
        if (this.life.keepsAway(this, gameTime)) {
            return;
        }
        // Read before tick(): an effect in its last tick must still slow this tick's movement.
        float speed = this.stats.speed();
        this.effects.tickFreezeMeter();
        boolean healthChanged = this.recovery.regenerate(this.trace.observer());
        this.effects.tickTurnedHeals();
        if (healthChanged || !this.stats.live().isEmpty()) {
            this.effects.tick(speed, this.gameWorld.getBoard().scale(), this.trace.observer());
        }
        // After tick() so an expiry is seen the tick it happens; before the dead-return so a lethal
        // damage-over-time tick still records the loss.
        this.moments.observeEffects(this.stats.live(), gameTime);
        if (this.isDead()) {
            return;
        }
        if (this.life.followPhase(gameTime)) {
            this.stats.invalidate();
        }
        if (this.motion.advance(speed)) {
            this.life.leaked(this);
            return;
        }
        this.life.liveTick(this.motion.isOnBoard());
        this.jamFromTheBoard();
        this.stats.countAllies(this, this.gameWorld.enemies(), this.life.isOnBoard());
        if (this.stats.countFallen(this.life.called().killed())) {
            this.moments.record(Moment.CALLED_FELL, gameTime);
        }
        this.stats.farm((float) (this.motion.walked(1) / this.cellSize()));
        if (this.ticksSinceLastHit < Integer.MAX_VALUE) {
            this.ticksSinceLastHit++;
        }
        if (this.life.ticksLived() % MobHealth.SAMPLE_TICKS == 0) {
            this.health.record();
        }
        if (this.isSilenced()) {
            this.abilities.breakCast(this, gameTime);
            this.abilities.evaluateSilenced(this, this.gameWorld, gameTime);
        } else {
            this.abilities.evaluate(this, this.gameWorld, gameTime);
        }
        this.life.phase().followShields(this.hasEffect(EffectKind.SHIELD),
                this.moments.ticksSince(Moment.SHIELD_BROKEN, gameTime).equals(OptionalInt.of(0)));
        this.life.standStill(this.gameWorld.phaseTurn(), this.abilities, this.hasEffect(EffectKind.FREEZE));
    }

    /** What spirit makes its recovery worth: regeneration restores this many times itself, a shield holds as much. */
    float restoreFactor() {
        return this.recovery.restoreFactor();
    }

    /** Its disruption reaches the towers only from the board, and not out of daylight. */
    private void jamFromTheBoard() {
        if (this.life.isOnBoard() && !this.inDaylight()) {
            this.definition.disruption().ifPresent(aura -> this.gameWorld.disruptions().add(this.getX(), this.getY(), aura,
                    this.cellSize()));
        }
    }
}
