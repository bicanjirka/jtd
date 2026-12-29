package td.enemy;

import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Cleanse;
import td.effect.Effect;
import td.effect.EffectKind;
import td.path.Vec2;
import td.stat.EnemyStat;
import td.util.ThreadConfined;
import td.world.GameWorld;
import td.zone.ZoneKind;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

/**
 * The one concrete {@link EnemyMob}: behaviour comes entirely from its {@link EnemyDefinition}'s traits and abilities.
 * Reaching the path's end charges a leak and kills the mob through the same fade path as a combat kill.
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
    private final int pathIndex;
    private final float bodyScale;
    private final MobAbilities abilities;
    private final MobMechanics mechanics;
    private final MobEffects effects;
    private final PathMotion motion;
    private final MobLead lead;
    private final MobMoments moments;
    private final MobLife life;
    private final MobTrace trace;
    private final MobHitTaker hits;
    private final MobRecovery recovery;
    private final MobAppearance appearance;
    private final MobStats stats;
    private final long id;
    private final OptionalLong caller;
    private final SpawnParameters birth;

    public DefinedEnemyMob(EnemyDefinition definition, GameWorld gameWorld, SpawnParameters spawnParameters, Rank rank) {
        this.gameWorld = gameWorld;
        this.id = gameWorld.enemies().recordBirth();
        this.caller = spawnParameters.caller();
        this.birth = spawnParameters;
        this.definition = definition;
        this.rank = rank;
        this.price = spawnParameters.price();
        int healthPoints = spawnParameters.healthPoints(definition, gameWorld.playtestRules().enemyHealthScale());
        this.pathIndex = spawnParameters.pathIndex();
        this.moments = new MobMoments(definition.fight().phases().isFight() ? MobPast.told() : MobPast.untold());
        this.life = new MobLife(this.id, definition, spawnParameters, gameWorld.enemies(), this.moments, healthPoints);
        this.abilities = new MobAbilities(definition.abilities(), this.moments.casting());
        this.mechanics = MobMechanics.of(definition, gameWorld.level(), this.pathIndex);
        this.stats = new MobStats(
                definition.baseStats().with(EnemyStat.MOVE_SPEED, definition.baseSpeed() * spawnParameters.speedMultiplier()),
                definition.traitsFor(gameWorld.damageTally().mix(), this.getMaxHealthPoints()), this.life.health(), this.moments.casting(),
                this.life.phase());
        this.effects = new MobEffects(this.stats.live(), this.stats, rank);
        this.hits = new MobHitTaker(this, gameWorld.random(), gameWorld.damageTally(), gameWorld.hitFeed(), this::kill);
        this.recovery = new MobRecovery(this.life.health(), this.effects, this.moments, this.stats, this::kill);
        this.bodyScale = definition.archetype().radiusOn(gameWorld.getBoard().scale(), rank) * spawnParameters.sizeMultiplier();
        this.motion = new PathMotion(definition.fight().way(), gameWorld.level(), this.pathIndex, spawnParameters.localOffset(),
                gameWorld::getBoard);
        this.lead = new MobLead(spawnParameters.line());
        this.trace = new MobTrace(this.id, definition, rank, this.life.health(), this.stats, this.stats.live(), this.life);
        this.appearance = new MobAppearance(this.motion, this.life, this.effects, this.recovery, this.moments,
                this.abilities, this.mechanics);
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

    /** Whether it died only because the mob that called it did. */
    public boolean fellWithItsCaller() {
        return !this.life.answersItsDeath();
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
        return this.life.health().current();
    }

    /** Full health, in units. */
    int getMaxHealth() {
        return this.life.health().max();
    }

    /** Full health in points, after every divisor and spawn-shape multiplier. */
    @Override
    public int getMaxHealthPoints() {
        return this.life.health().max() / DamageUnits.PER_POINT;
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
        return this.life.fight().goesOn() ? 0 : this.life.fight().scoreAt(this.pathShare())
                .orElseGet(() -> this.rank.scoreFor(this.price));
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
        return this.life.health().fraction();
    }

    @Override
    public boolean isInactive() {
        return this.life.isWaiting();
    }

    /** Whether it is still to enter, and will within {@code ticks}. */
    public boolean entersWithin(int ticks) {
        return this.life.entersWithin(ticks);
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
    void jumpToDistance(double distanceAlong) {
        this.motion.jumpTo(distanceAlong);
    }

    /** Moves it {@code pixels} further along its path at once, stopping short of either end: a shove, not a walk. */
    void shoveAlong(double pixels) {
        this.motion.shove(pixels);
    }

    @Override
    public void carryBack(int afterTicks, double pixels, double pixelsPerTick) {
        this.motion.carryBack(afterTicks, pixels, pixelsPerTick);
    }

    @Override
    public void holdUp() {
        this.motion.holdUp();
    }

    @Override
    public boolean isCarried() {
        return this.motion.isCarried();
    }

    @Override
    public boolean wasCarried() {
        return this.motion.wasCarried();
    }

    /**
     * Whether the lane it came by is still in play. A body may lie on past the round it fell in, and the lanes follow the
     * round: once its own are gone it does nothing more, as its lane's number then means another lane or none.
     */
    boolean lanePlayed() {
        return this.gameWorld.level().plays(this.pathIndex, this.motion.lane());
    }

    /** It walks in again from the start of its lane, as that runs now. */
    void entersAgain() {
        this.motion.enterBy(this.gameWorld.level().laneAt(this.pathIndex));
    }

    /** Where it would walk in again now: the start of its lane as that runs now, its formation standing there. */
    Vec2 entryAt() {
        return this.gameWorld.level().laneAt(this.pathIndex).course()
                .map(course -> this.motion.standingAt(course.poseAt(0).position())).orElse(this.position());
    }

    /** Where it is on its course. */
    PathMotion motion() {
        return this.motion;
    }

    /** Whom it keeps its place behind. */
    MobLead lead() {
        return this.lead;
    }

    /** Whether a rewind another enemy casts turns its health back: as its rank says, unless a rule of its fight lets it. */
    boolean letsOthersRestoreIt() {
        return this.rank.swayedByOthers() || this.mechanics.letOthersRestore();
    }

    /** Turns health back towards what it was {@code windowTicks} ago, as {@link MobRecovery#rewind} says. */
    void rewind(int windowTicks) {
        if (!this.isDead()) {
            this.recovery.rewind(windowTicks, this.trace.observer());
        }
    }

    /** Heals {@code share} of its full health at once, as {@link MobRecovery#mend} says. */
    void mend(float share, String cause) {
        if (!this.isDead()) {
            this.recovery.mend(share, cause, this.trace.observer());
        }
    }

    /** How it was born, which a body standing again in its place is born as too. */
    SpawnParameters birth() {
        return this.birth;
    }

    /** The lane it came down; passed on by an ability spawn, so the new mob stays on its parent's. */
    public int pathIndex() {
        return this.pathIndex;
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

    /** Applies the effect as {@link MobEffects#apply} says. */
    public void applyEffect(Effect effect) {
        this.applyEffect(effect, AttackOrigin.none());
    }

    @Override
    public void applyEffect(Effect effect, AttackOrigin from) {
        if (!this.life.errand().isAway()) {
            this.effects.apply(effect, from, this.trace.observer());
        }
    }

    @Override
    public void impose(Effect effect) {
        if (!this.life.errand().isAway()) {
            this.effects.impose(effect, this.trace.observer());
        }
    }

    @Override
    public void release(EffectKind kind) {
        this.effects.release(kind, this.trace.observer());
    }

    /**
     * Lays {@code own}, a debuff a rule of its fight gives it, at its full length whatever its tenacity; what its traits
     * keep out they keep out of this too.
     */
    void applyOwnEffect(Effect own) {
        this.effects.applyOwn(own, this.trace.observer());
    }

    /** Ends every effect at once, a lasting mark included. */
    public void clearEffects() {
        this.effects.clear(this.gameWorld.enemyObservation().causeOr("cleared"), this.trace.observer());
    }

    /** Back to full health at once. Nothing is credited, and a dead mob stays dead. */
    public void restoreHealth() {
        if (!this.isDead()) {
            int before = this.life.health().current();
            this.life.health().restore();
            this.stats.invalidate();
            if (this.trace.isOn()) {
                this.trace.observer().healthChanged(this.gameWorld.enemyObservation().causeOr("restored"), before,
                        this.life.health().current());
            }
        }
    }

    @Override
    public void lift(Cleanse cleanse) {
        if (!this.life.errand().isAway()) {
            this.effects.lift(cleanse, this.trace.observer());
        }
    }

    @Override
    public boolean standsOn(ZoneKind kind) {
        return this.motion.groundReach(kind, this.effects.groundReach(kind)) != GroundReach.NONE;
    }

    @Override
    public boolean heldBy(ZoneKind kind) {
        return this.motion.groundReach(kind, this.effects.groundReach(kind)) == GroundReach.FULL;
    }

    /**
     * It flies straight to {@code distance} further along its lane at {@code speed} pixels a tick, or what its own speed's
     * share now makes of that, Airborne until it lands; it walks on from there. Only one that walks its lane once flies.
     */
    void flyTo(double distance, float speed) {
        float walk = this.definition.baseSpeed() * this.birth.speedMultiplier();
        if (walk > 0f && this.motion.flyTo(distance)) {
            this.stats.lifted(speed / walk);
        }
    }

    @Override
    public void holdStacks(EffectKind kind, int ticksPerStack, int cap, int fadeTicks) {
        if (!this.life.errand().isAway()) {
            this.effects.holdStacks(kind, ticksPerStack, cap, fadeTicks);
        }
    }

    @Override
    public float armorAndPlating() {
        return this.stats.armorAndPlating();
    }

    @Override
    public float trueDamageShare() {
        return this.stats.value(EnemyStat.TRUE_DAMAGE_TAKEN);
    }

    @Override
    public float burningShare(EffectKind pool, AttackProfile attacker) {
        return this.effects.admittedShare(pool) * this.stats.magicShare(attacker);
    }

    public void breakShield(float fraction) {
        if (!this.life.errand().isAway()) {
            this.effects.breakShield(fraction, this.trace.observer());
        }
    }

    public boolean hasEffect(EffectKind kind) {
        return this.stats.live().has(kind);
    }

    @Override
    public List<Effect> activeEffects() {
        return this.stats.live().effects();
    }

    /** One kind found without copying every effect: what a tower watching its own freeze asks every tick. */
    @Override
    public Optional<Effect> activeEffect(EffectKind kind) {
        return this.stats.live().find(kind);
    }

    @Override
    public long damageTaken() {
        return this.life.health().damageTaken();
    }

    @Override
    public int effectStacks(EffectKind kind) {
        return this.stats.live().stacks(kind);
    }

    @Override
    public int tally(EffectKind kind) {
        return this.stats.live().tallies().count(kind);
    }

    @Override
    public int raiseTally(EffectKind kind, int by) {
        return this.stats.live().tallies().raise(kind, by);
    }

    @Override
    public void setBack(int ticks) {
        this.motion.throwBy(-this.motion.stepsBack(ticks));
    }

    @Override
    public EnemyInspection.Fate fate() {
        return this.life.fate();
    }

    @Override
    public int livesOnLeak() {
        return this.definition.leakCost().lives();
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
    public boolean waitsForSent() {
        return this.life.errand().waitsForSent();
    }

    @Override
    public boolean isHidden() {
        return this.stats.isHidden();
    }

    @Override
    public boolean hides() {
        return this.stats.hides();
    }

    @Override
    public boolean castsUnclaimed() {
        return this.moments.casting().castsUnclaimed();
    }

    @Override
    public Optional<CastClaim> claimCast() {
        return this.moments.casting().claim();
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

    /** Applies a hit through {@link HitResolution}, as {@link MobHitTaker#take} says. */
    @Override
    public HitResult takeHit(Damage damage, AttackProfile attacker) {
        return this.hits.take(damage, attacker);
    }

    MobLife life() {
        return this.life;
    }

    MobEffects effects() {
        return this.effects;
    }

    MobRecovery recovery() {
        return this.recovery;
    }

    MobMechanics mechanics() {
        return this.mechanics;
    }

    MobAbilities abilities() {
        return this.abilities;
    }

    /** Dies with the mob that called it, and leaves nothing behind. */
    void fallWithCaller() {
        if (!this.isDead()) {
            this.life.fellWithCaller();
            this.kill();
        }
    }

    /** Dies where it stands though no hit did it, a kill like any other: it pays, scores and answers its death. */
    void fallUnhit() {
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
        return this.hits.dodges();
    }

    int ticksSinceLastHit() {
        return this.life.ticksSinceLastHit();
    }

    public void doTick(int gameTime) {
        MobTick.run(this, this.gameWorld, gameTime);
    }

    /** What spirit makes its recovery worth: regeneration restores this many times itself, a shield holds as much. */
    float restoreFactor() {
        return this.recovery.restoreFactor();
    }
}
