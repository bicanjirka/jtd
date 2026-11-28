package td.enemy;

import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.damage.Delivery;
import td.effect.ActiveEffects;
import td.effect.Effect;
import td.effect.EffectCategory;
import td.effect.EffectKind;
import td.effect.EffectStacking;
import td.effect.EffectTransitions;
import td.effect.FreezeMeter;
import td.effect.IceKind;
import td.effect.ShieldGauge;
import td.effect.TurnedHeals;
import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.stat.BaseStats;
import td.stat.EnemyStat;
import td.stat.StatAccumulator;
import td.stat.StatBreakdown;
import td.stat.StatCurves;
import td.stat.StatModifier;
import td.stat.StatPart;
import td.stat.StatRecorder;
import td.stat.StatSheet;
import td.stat.StatView;
import td.term.Side;
import td.term.TermText;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;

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

    /** The board scale body radii are chosen at; a body keeps its share of a cell on any other. */
    private static final float BODY_RADIUS_BOARD_SCALE = 32f;

    private final GameWorld gameWorld;
    private final EnemyDefinition definition;
    private final List<Trait> traits;
    private final Set<EffectKind> immunities;
    /** Only the kinds a trait shortens. */
    private final Map<EffectKind, Float> durationShares;
    private final boolean readsAllies;
    private final Rank rank;
    private final int price;
    private final int pathIndex;
    private final float bodyScale;
    private final List<AbilityState> abilityStates;
    private final ActiveEffects activeEffects = new ActiveEffects();
    private final TurnedHeals turnedHeals = new TurnedHeals();
    private final EffectTransitions effectTransitions = new EffectTransitions();
    private final PathMotion motion;
    private final MobMoments moments = new MobMoments();
    private final MobHealth health;
    private final FreezeMeter freezeMeter;
    private final StatSheet stats;
    private final BaseStats<EnemyStat> base;
    private final long id;

    private EnemyInspection.Fate fate = EnemyInspection.Fate.ALIVE;
    private LifeStage stage;
    // Only meaningful while LIVE: off-board mobs walk in from and out to off-screen untargetable.
    private boolean onBoard;
    private int delay;
    private long entryOrdinal;
    // Null until the first cast; never exposed as null.
    private AbilityCast lastAbilityCast;
    private double facingRadians;
    private int ticksSinceSpawn;
    // Counts from spawn, so a fresh mob does not trivially satisfy an idle threshold.
    private int ticksSinceLastHit;
    private int dodges;
    private int alliesNearby;
    private IceKind lastIce = IceKind.FROST;
    private MobObserver observer = MobObserver.off();

    public DefinedEnemyMob(EnemyDefinition definition, GameWorld gameWorld, SpawnParameters spawnParameters, Rank rank) {
        this.gameWorld = gameWorld;
        this.id = gameWorld.enemies().recordBirth();
        this.definition = definition;
        this.traits = definition.traitsFor(gameWorld.damageTally().mix());
        this.immunities = Arrays.stream(EffectKind.values())
                .filter(kind -> this.traits.stream().anyMatch(trait -> trait.keepsOut(kind)))
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(EffectKind.class)));
        this.durationShares = durationSharesOf(this.traits);
        this.readsAllies = this.traits.stream().anyMatch(Trait::readsAllies);
        this.rank = rank;
        this.freezeMeter = new FreezeMeter(rank.freezeDrain());
        this.price = Math.round(spawnParameters.price() * gameWorld.playtestRules().bountyScale());
        // Divided after the spawn shape's multiplier, which the wave already applied to the health.
        int healthPoints = Math.round(spawnParameters.health() / definition.healthDivisor()
                * gameWorld.playtestRules().enemyHealthScale());
        this.health = new MobHealth(DamageUnits.ofPoints(healthPoints));
        this.pathIndex = spawnParameters.pathIndex();
        this.base = definition.baseStats()
                .with(EnemyStat.MOVE_SPEED, definition.baseSpeed() * spawnParameters.speedMultiplier());
        this.stats = new StatSheet(this.base, this::contributeStats);
        this.bodyScale = bodyScaleFor(definition.archetype(), gameWorld.getBoard().scale(), rank) * spawnParameters.sizeMultiplier();
        this.abilityStates = definition.abilities().stream().map(a -> AbilityState.forTrigger(a.trigger())).toList();
        this.motion = new PathMotion(gameWorld.level().pathAt(this.pathIndex), spawnParameters.localOffset(), gameWorld::getBoard);
        this.delay = spawnParameters.delayTicks();
        // From the rounded tick count, not the slot position: a fractional delay can round to zero
        // ticks, and an inactive mob with no delay to count down would never activate.
        this.stage = this.delay > 0 ? LifeStage.WAITING : LifeStage.LIVE;
        this.entryOrdinal = this.stage == LifeStage.LIVE ? gameWorld.enemies().recordEntry() : 0;
        this.onBoard = true;
    }

    private static Map<EffectKind, Float> durationSharesOf(List<Trait> traits) {
        Map<EffectKind, Float> shares = new EnumMap<>(EffectKind.class);
        for (EffectKind kind : EffectKind.values()) {
            float share = traits.stream().map(trait -> trait.durationShare(kind)).reduce(1f, (a, b) -> a * b);
            if (share != 1f) {
                shares.put(kind, share);
            }
        }
        return shares;
    }

    private static float bodyScaleFor(BodyArchetype archetype, int scale, Rank rank) {
        return bodyRadiusFor(archetype, rank) * scale / BODY_RADIUS_BOARD_SCALE;
    }

    /** The body's radius on a board of {@link #BODY_RADIUS_BOARD_SCALE}, chosen per body by eye. */
    private static float bodyRadiusFor(BodyArchetype archetype, Rank rank) {
        return switch (archetype) {
            case MITE -> 4.5f;
            case EMBER, RAINDROP, MIRROR_IMAGE, SANDLING -> 5f;
            case CIRCLE, SALAMANDER, LARVA -> 6.5f;
            case YETI, MAGMA, GOLEM, ECLIPSE -> 8f;
            case HIVE_GUARD, RAINCLOUD, GLASS_SENTINEL -> 8.5f;
            case COCOON -> 10f;
            case WARDEN_EGG -> 11f;
            case MOLTEN_CORE -> 13f;
            case COLOSSUS, TALOS, LIGHTNING -> 15f;
            case MONOLITH -> 16.5f;
            case KEEPER -> 17f;
            case THUNDER -> 18f;
            case MINOTAUR -> 19f;
            // So it always reads as the biggest thing on the board.
            case WARDEN -> 22f;
            case SQUARE, TRIANGLE, GHOST, COURIER, SKIRMISHER, RELAY, TEMPLAR, REAVER, MIRAGE, HERALD, DRONE, NURSE, MENDER ->
                    radiusAtRank(rank, 6f, 6.6f, 7.4f, 8.6f, 11f);
            case HORNET, TIMEKEEPER -> radiusAtRank(rank, 6.2f, 6.8f, 7.6f, 9.4f, 13f);
            case JUGGERNAUT, BRONZE_BULL, GALE -> radiusAtRank(rank, 7f, 7.6f, 8.6f, 11f, 16f);
        };
    }

    private static float radiusAtRank(Rank rank, float grunt, float soldier, float veteran, float elite, float boss) {
        return switch (rank) {
            case GRUNT -> grunt;
            case SOLDIER -> soldier;
            case VETERAN -> veteran;
            case ELITE -> elite;
            case BOSS -> boss;
        };
    }

    public <R> R accept(EnemyMobVisitor<R> visitor) {
        return visitor.visitDefined(this);
    }

    /** Unique among the mobs built in its world, from the moment it is built. */
    public long id() {
        return this.id;
    }

    /** Whether the dev panel observes it: every event it goes through is written to the log. */
    public boolean isObserved() {
        return this.observer.isOn();
    }

    MobLabel label() {
        return new MobLabel(this.id, this.definition.title(), this.rank, this.health.max());
    }

    /** Its health, every stat, its traits and its effects, for its trace. */
    MobSnapshot snapshot() {
        List<MobSnapshot.StatReading> readings = new ArrayList<>();
        for (EnemyStat stat : EnemyStat.values()) {
            readings.add(new MobSnapshot.StatReading(stat, this.baseStat(stat), this.stats.value(stat)));
        }
        List<String> traitTitles = this.traits.stream().map(trait -> trait.entry().term().title()).toList();
        return new MobSnapshot(this.health.current(), readings, traitTitles, this.effectStates());
    }

    private List<EffectState> effectStates() {
        return List.copyOf(EffectStates.of(this.activeEffects).values());
    }

    /** Hands its events to {@code observer} from now on, starting with a full snapshot. */
    void startObservation(MobObserver observer, String via) {
        this.observer = observer;
        observer.baseline(EffectStates.of(this.activeEffects));
        observer.report(new MobEvent.Started(via, this.snapshot()));
    }

    /** The last line of its trace, then no more; nothing if it isn't observed. */
    void endObservation(String how) {
        if (!this.observer.isOn()) {
            return;
        }
        this.observer.report(new MobEvent.Ended(how, this.ticksSinceSpawn, this.observer.totals(), this.effectStates()));
        this.observer = MobObserver.off();
    }

    void reportSnapshot() {
        if (this.observer.isOn()) {
            this.observer.report(new MobEvent.Snapshot(this.snapshot()));
        }
    }

    /** Where what its abilities do is reported. */
    MobObserver observer() {
        return this.observer;
    }

    private void reportEffects(String cause) {
        if (this.observer.isOn()) {
            this.observer.effectsNow(EffectStates.of(this.activeEffects), cause);
        }
    }

    private String nameOf(AttackOrigin origin) {
        return this.gameWorld.enemyObservation().nameOf(origin);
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
    public long entryOrdinal() {
        return this.entryOrdinal;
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
        return this.stage == LifeStage.WAITING;
    }

    public boolean isDead() {
        return this.stage == LifeStage.DEAD;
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
        return this.restoredPerTick() > 0f;
    }

    public EnemyDefinition definition() {
        return this.definition;
    }

    @Override
    public float getBodyScale() {
        return this.bodyScale;
    }

    public BodyArchetype archetype() {
        return this.definition.archetype();
    }

    public Optional<SupportAura> supportAura() {
        return this.definition.supportAura();
    }

    public List<Trait> traits() {
        return this.traits;
    }

    public double getX() {
        return this.motion.x();
    }

    public double getY() {
        return this.motion.y();
    }

    /**
     * Position as of the previous tick, the interpolation source; equal to the current position at
     * spawn.
     */
    public double getPrevX() {
        return this.motion.prevX();
    }

    public double getPrevY() {
        return this.motion.prevY();
    }

    /** The size it is drawn at: its body scale, swollen if its movement pulses. */
    public float getDrawScale() {
        return switch (this.definition.movement()) {
            case PulseMovement pulse -> this.bodyScale * pulse.scaleAt(this.ticksSinceSpawn);
            case SwingMovement _, FixedMovement _, PathDirectionalMovement _, RotorMovement _, StrideMovement _ -> this.bodyScale;
        };
    }

    public double getFacingRadians() {
        return switch (this.definition.movement()) {
            case FixedMovement ignored -> 0.0;
            case PulseMovement ignored -> 0.0;
            case SwingMovement swing -> swing.angleAt(this.ticksSinceSpawn);
            case PathDirectionalMovement ignored -> this.motion.facingRadians();
            case RotorMovement ignored -> this.facingRadians;
            case StrideMovement stride -> this.motion.facingRadians() + stride.angleAt(this.ticksSinceSpawn);
        };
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

    /** Moves it {@code pixels} further along its path at once, stopping short of the end: a shove, not a walk. */
    void shoveAlong(double pixels) {
        this.motion.shove(pixels);
    }

    /**
     * Turns health back towards what it was {@code windowTicks} ago, if that was more: a heal, so worth what spirit
     * makes it, and under Backlash what it would give back is dealt to it as magic instead.
     */
    void rewind(int windowTicks) {
        int before = this.health.current();
        int gain = Math.round((this.health.ticksAgo(windowTicks) - before) * this.restoreFactor());
        if (gain <= 0 || this.isDead()) {
            return;
        }
        Optional<Effect> backlash = this.activeEffects.find(EffectKind.BACKLASH);
        if (backlash.isPresent()) {
            this.observer.dealing(EffectKind.BACKLASH);
            backlash.get().sink().apply(Damage.magic(gain));
            this.observer.dealt();
            return;
        }
        this.health.heal(gain);
        this.moments.markPending(Moment.REWIND);
        this.stats.invalidate();
        if (this.observer.isOn()) {
            this.observer.report(new MobEvent.HealthChanged("rewind", before, this.health.current()));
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
        return this.stats.value(EnemyStat.MOVE_SPEED);
    }

    @Override
    public Vec2 positionAfter(int ticks) {
        return this.motion.positionAfter(this.getSpeed() * ticks);
    }

    /** This mob's resolved stats. */
    public StatView stats() {
        return this.stats;
    }

    /** What {@code stat} is before any trait or effect. */
    float baseStat(EnemyStat stat) {
        return this.base.value(stat);
    }

    /** The board's cell size in pixels. */
    float cellSize() {
        return this.gameWorld.getBoard().scale();
    }

    EnemyCatalog enemyCatalog() {
        return this.gameWorld.getEnemyCatalog();
    }

    /**
     * Every kind that is active, and a freeze while its meter runs, ordered by the tick it was last gained (oldest
     * first, ties in kind order).
     */
    List<EffectKind> effectKindsByGain() {
        Set<EffectKind> kinds = EnumSet.noneOf(EffectKind.class);
        kinds.addAll(this.activeEffects.activeKinds());
        if (this.freezeMeter.isRunning()) {
            kinds.add(EffectKind.FREEZE);
        }
        return this.effectTransitions.inGainedOrder(kinds);
    }

    /**
     * What {@code stat} is made of now: base, each trait and active effect that changes it, and the result; for
     * regeneration, also what spirit makes it worth, so the result is what a tick restores.
     */
    StatBreakdown breakdown(EnemyStat stat) {
        TraitContext context = this.traitContext();
        List<StatPart> parts = new ArrayList<>();
        for (Trait trait : this.traits) {
            StatModifier modifier = trait.modifiers(context).get(stat);
            if (!modifier.equals(StatModifier.none())) {
                parts.add(new StatPart(TermText.of(trait.entry().term()), 1, stat, modifier));
            }
        }
        for (EffectKind kind : this.activeEffects.activeKinds()) {
            StatModifier modifier = StatRecorder.of(stat, acc -> this.activeEffects.contributionOf(kind, acc));
            if (!modifier.equals(StatModifier.none())) {
                parts.add(new StatPart(TermText.of(kind), Math.max(1, this.activeEffects.stacks(kind)), stat,
                        modifier));
            }
        }
        float current = this.stats.value(stat);
        if (stat == EnemyStat.REGENERATION && this.restoreFactor() != 1f && current > 0f) {
            parts.add(new StatPart(TermText.of(EnemyStat.SPIRIT), 1, stat, StatModifier.times(this.restoreFactor())));
            current = this.restoredPerTick();
        }
        return StatBreakdown.resolved(stat, this.baseStat(stat), parts, current);
    }

    /** The effects on it, for the inspection to read in place of a forward per query. */
    ActiveEffects liveEffects() {
        return this.activeEffects;
    }

    private void contributeStats(StatAccumulator<EnemyStat> accumulator) {
        TraitContext context = this.traitContext();
        for (Trait trait : this.traits) {
            trait.modifiers(context).applyTo(accumulator);
        }
        this.activeEffects.contributeTo(accumulator);
    }

    /**
     * Applies the effect unless this mob is immune to its kind, with its duration scaled by this mob's tenacity and,
     * for a freeze, its meter. A freeze that would last under a tick doesn't land. Under
     * Backlash a shield or a heal comes in as one hit, and a heal it already had when the hex landed strikes at once.
     */
    public void applyEffect(Effect effect) {
        this.applyEffect(effect, AttackOrigin.none());
    }

    @Override
    public void applyEffect(Effect effect, AttackOrigin from) {
        if (this.observer.isOn()) {
            AttackOrigin origin = from == AttackOrigin.none() ? effect.origin() : from;
            this.observer.report(new MobEvent.EffectRequested(effect.kind(), this.nameOf(origin), effect.remainingTicks()));
        }
        Optional<Effect> backlash = this.activeEffects.find(EffectKind.BACKLASH);
        if (backlash.isPresent() && effect.kind() == EffectKind.SHIELD) {
            if (this.observer.isOn()) {
                this.observer.report(new MobEvent.EffectTurned(EffectKind.SHIELD,
                        "struck as " + MobEventText.number(DamageUnits.inPoints(effect.shieldRemaining())) + " magic"));
            }
            this.strikeInsteadOfShielding(effect, backlash.get());
            return;
        }
        // A pool and a kind in shares keep one share per source, so whoever renews it every tick stays one share.
        boolean perSource = effect.kind().isFuelPool() || effect.kind().rule().stacking() == EffectStacking.SHARES;
        boolean keyed = perSource && from != AttackOrigin.none() && effect.origin() == AttackOrigin.none();
        Effect incoming = keyed ? effect.from(from) : effect;
        if (backlash.isPresent() && incoming.kind() == EffectKind.HEAL) {
            if (!incoming.isKeptOffBy(this.immunities)) {
                this.strikeInsteadOfHealing(incoming, backlash.get());
            }
            return;
        }
        this.applyRetimed(incoming);
        if (incoming.kind() == EffectKind.BACKLASH) {
            this.activeEffects.find(EffectKind.BACKLASH).ifPresent(landed ->
                    this.activeEffects.find(EffectKind.HEAL).ifPresent(heal -> {
                        this.activeEffects.consume(EffectKind.HEAL);
                        this.stats.invalidate();
                        this.strikeInsteadOfHealing(heal, landed);
                        this.reportEffects(this.nameOf(from));
                    }));
        }
    }

    /**
     * An enemy under Backlash takes a heal as one hit of all it has left to give, worth what spirit makes it, credited
     * to whoever cast the hex; the heal never goes on. A source renewing its heal strikes only what the renewal adds.
     */
    private void strikeInsteadOfHealing(Effect heal, Effect backlash) {
        int units = Math.round(this.turnedHeals.turn(heal) * this.restoreFactor());
        if (this.observer.isOn()) {
            this.observer.report(new MobEvent.EffectTurned(EffectKind.HEAL,
                    "struck as " + MobEventText.number(DamageUnits.inPoints(units)) + " magic"));
        }
        if (units > 0) {
            this.observer.dealing(EffectKind.BACKLASH);
            backlash.sink().apply(Damage.magic(units));
            this.observer.dealt();
        }
    }

    /**
     * An enemy under Backlash takes a shield as one hit of its authored pool, credited to whoever cast the
     * hex; the shield itself never goes on.
     */
    private void strikeInsteadOfShielding(Effect shield, Effect backlash) {
        backlash.sink().apply(Damage.magic(Math.round(shield.shieldRemaining())));
    }

    private void applyRetimed(Effect effect) {
        if (effect.isKeptOffBy(this.immunities)) {
            if (this.observer.isOn()) {
                this.observer.report(new MobEvent.EffectBlocked(effect.kind(), "immune"));
            }
            return;
        }
        float tenacity = effect.kind().side() == Side.DEBUFF
                ? StatCurves.durationFactor(this.stats.value(EnemyStat.TENACITY)) : 1f;
        boolean freeze = effect.kind() == EffectKind.FREEZE;
        float factor = tenacity * (freeze ? this.freezeMeter.nextShare() : 1f)
                * this.durationShares.getOrDefault(effect.kind(), 1f);
        // No floor for a freeze: one-tick stops with one-tick gaps would hold any rank half the time.
        if (freeze && effect.authoredDurationTicks() * factor < 1f) {
            if (this.observer.isOn()) {
                this.observer.report(new MobEvent.EffectBlocked(effect.kind(), "would last under a tick"));
            }
            return;
        }
        Effect scaled = factor == 1f ? effect
                : effect.kind().isFuelPool() ? effect.withFuelScaledBy(factor)
                : effect.withDurationScaledBy(factor);
        if (factor != 1f && !effect.kind().isFuelPool() && this.observer.isOn()) {
            this.observer.report(new MobEvent.EffectRetimed(effect.kind(), factor, scaled.remainingTicks()));
        }
        this.activeEffects.apply(scaled);
        if (freeze) {
            this.lastIce = this.activeEffects.find(EffectKind.FREEZE).map(Effect::ice).orElse(this.lastIce);
        }
        this.stats.invalidate();
        if (this.observer.isOn()) {
            this.observer.effectApplied(EffectStates.of(this.activeEffects), effect.kind(),
                    this.activeEffects.keptOutBy(effect.kind()));
        }
    }

    /** The share of its authored time the next freeze would last, while the time already spent frozen tells. */
    OptionalDouble nextFreezeShare() {
        return this.freezeMeter.isRunning() ? OptionalDouble.of(this.freezeMeter.nextShare()) : OptionalDouble.empty();
    }

    public float reductionAgainst(DamageType type) {
        return HitResolution.reductionAgainst(type, this.stats);
    }

    /** Ends every effect at once, a lasting mark included. */
    public void clearEffects() {
        this.activeEffects.activeKinds().forEach(this.activeEffects::consume);
        this.stats.invalidate();
        this.reportEffects(this.gameWorld.enemyObservation().causeOr("cleared"));
    }

    /** Back to full health at once. Nothing is credited, and a dead mob stays dead. */
    public void restoreHealth() {
        if (!this.isDead()) {
            int before = this.health.current();
            this.health.restore();
            this.stats.invalidate();
            if (this.observer.isOn()) {
                this.observer.report(new MobEvent.HealthChanged(this.gameWorld.enemyObservation().causeOr("restored"),
                        before, this.health.current()));
            }
        }
    }

    @Override
    public void dispelRestoratives() {
        this.activeEffects.consume(EffectKind.SHIELD);
        this.activeEffects.consume(EffectKind.HEAL);
        this.stats.invalidate();
        this.reportEffects("dispelled");
    }

    @Override
    public void dispelBuffs() {
        this.activeEffects.activeKinds().stream().filter(kind -> kind.category() == EffectCategory.BUFF)
                .forEach(this.activeEffects::consume);
        this.stats.invalidate();
        this.reportEffects("dispelled");
    }

    @Override
    public void holdStacks(EffectKind kind, int ticksPerStack, int cap) {
        if (!this.immunities.contains(kind)) {
            // A holder's fade step is a length like any other: tenacity sets it on each tick it holds, never later.
            float tenacity = kind.side() == Side.DEBUFF
                    ? StatCurves.durationFactor(this.stats.value(EnemyStat.TENACITY)) : 1f;
            this.activeEffects.hold(kind, ticksPerStack, cap, Math.round(Effect.FADE_STEP_TICKS * tenacity));
        }
    }

    @Override
    public float spirit() {
        return this.stats.value(EnemyStat.SPIRIT);
    }

    @Override
    public float armorAndPlating() {
        return this.stats.value(EnemyStat.ARMOR) + DamageUnits.inPoints(this.stats.value(EnemyStat.PLATING));
    }

    public void breakShield(float fraction) {
        this.activeEffects.weakenShield(fraction);
        this.stats.invalidate();
        this.reportEffects("shield-broken");
    }

    public boolean hasEffect(EffectKind kind) {
        return this.activeEffects.has(kind);
    }

    public boolean rollsCrit(AttackProfile attacker) {
        return attacker.delivery() == Delivery.HIT
                && HitResolution.rollsCrit(attacker, this.stats, this.gameWorld.random());
    }

    public float critFactorFor(AttackProfile attacker) {
        return HitResolution.critFactor(attacker, this.stats);
    }

    /** The active shield's pool, in points. */
    public ShieldGauge shieldGauge() {
        return this.activeEffects.shieldGauge();
    }

    @Override
    public List<Effect> activeEffects() {
        return this.activeEffects.effects();
    }

    @Override
    public long damageTaken() {
        return this.health.damageTaken();
    }

    @Override
    public int effectStacks(EffectKind kind) {
        return this.activeEffects.stacks(kind);
    }

    @Override
    public EnemyInspection.Fate fate() {
        return this.fate;
    }

    @Override
    public int livesOnLeak() {
        return this.definition.livesOnLeak();
    }

    /** This mob was replaced by its own spawn: it is gone, but neither killed nor leaked. */
    void markHatched() {
        this.fate = EnemyInspection.Fate.HATCHED;
    }

    @Override
    public EnemyInspection inspect() {
        return EnemyInspection.of(this);
    }

    public Set<EffectKind> activeEffectKinds() {
        return this.activeEffects.activeKinds();
    }

    /** Empty if never gained. */
    public OptionalInt ticksSinceEffectGained(EffectKind kind, int gameTime) {
        return this.effectTransitions.ticksSinceGained(kind, gameTime);
    }

    /** What its freeze is made of, or the last one's once it thawed. */
    public IceKind lastIce() {
        return this.lastIce;
    }

    /** How long ago {@code kind} was last lost, if no more than {@code ticks} ago. */
    public OptionalInt effectLostWithin(EffectKind kind, int gameTime, int ticks) {
        return this.effectTransitions.lostWithin(kind, gameTime, ticks);
    }

    /** Spawned, on the board and alive. */
    public boolean validTarget() {
        return this.stage == LifeStage.LIVE && this.onBoard;
    }

    /**
     * Fully stealthed. The one place that reads the stat, so whatever lowers stealth (a reveal)
     * shows through to every tower and to selection at once.
     */
    @Override
    public boolean isHidden() {
        return this.stats.value(EnemyStat.STEALTH) >= 1f;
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
        AttackProfile attack = attacker;
        if (this.validTarget()) {
            attack = this.spendMark(attacker);
            if (HitResolution.dodges(attack, this.stats, this.gameWorld.random())) {
                this.dodges++;
                this.moments.markPending(Moment.DODGE);
                if (this.observer.isOn()) {
                    this.observer.report(new MobEvent.Dodged(this.nameOf(attack.origin()), damage));
                }
                return HitResult.dodge();
            }
        }
        this.ticksSinceLastHit = 0;
        HitResult result = this.land(damage, attack, attack != attacker);
        this.discharge(attack, result.landed());
        // Health-dependent traits re-derive from the new health.
        this.stats.invalidate();
        return result;
    }

    /**
     * The crit first, then the shields, each worth what spirit makes it, then armor and the rest of the hit formula on
     * what got past them, then the cap at health. Damage over time goes past the shields.
     */
    private HitResult land(Damage damage, AttackProfile attacker, boolean markSpent) {
        if (this.isDead()) {
            return HitResult.none();
        }
        HitResult result = HitResult.none();
        if (this.validTarget()) {
            int healthBefore = this.health.current();
            Damage raw = HitResolution.raw(damage, attacker, this.stats, this.gameWorld.random());
            boolean meetsShields = attacker.delivery() == Delivery.HIT && !attacker.piercesShields(raw.critical());
            boolean shielded = meetsShields && this.activeEffects.has(EffectKind.SHIELD);
            int absorbed = meetsShields ? this.activeEffects.absorb(raw.type(), raw.amount(),
                    this.restoreFactor()) : 0;
            if (absorbed > 0) {
                this.moments.markPending(Moment.SHIELD_HIT);
            }
            if (shielded && !this.activeEffects.has(EffectKind.SHIELD)) {
                this.moments.markPending(Moment.SHIELD_BROKEN);
            }
            Damage mitigated = HitResolution.pastShields(new Damage(raw.amount() - absorbed, raw.type(), raw.critical()),
                    attacker, this.stats);
            Damage landed = this.health.lose(mitigated);
            result = new HitResult(landed, absorbed).withOverkill(mitigated.amount() - landed.amount());
            if (this.observer.isOn()) {
                this.reportHit(damage, attacker, markSpent, raw,
                        new MobEvent.HitOutcome(absorbed, landed, healthBefore, this.health.current()));
            }
            this.gameWorld.damageTally().record(Damage.of(mitigated.type(), result.credited()));
            if (result.credited() > 0) {
                this.moments.markPending(Moment.DAMAGE_TAKEN);
            }
            if (landed.critical()) {
                this.moments.markPending(Moment.CRITICAL_HIT);
            }
        }
        if (this.health.depleted()) {
            if (this.observer.isOn()) {
                this.observer.report(new MobEvent.Killed(this.nameOf(attacker.origin()), result.overkill()));
            }
            this.kill();
        }
        return result;
    }

    /** Called before the hit invalidates the stats, so its steps read what it was resolved against. */
    private void reportHit(Damage arrived, AttackProfile attacker, boolean markSpent, Damage raw,
                           MobEvent.HitOutcome outcome) {
        boolean rolledCrit = raw.critical() && !arrived.critical();
        Optional<EffectKind> source = attacker.delivery() == Delivery.PERIODIC ? this.observer.periodicSource()
                : Optional.empty();
        this.observer.report(new MobEvent.Hit(new MobEvent.HitCause(this.nameOf(attacker.origin()), source, markSpent),
                HitResolution.steps(arrived, attacker, this.stats, rolledCrit, outcome.absorbed()), outcome));
        if (outcome.absorbed() > 0) {
            this.reportEffects(MobObserver.ABSORBED);
        }
    }

    /** Pays the bounty and its score, then starts the fade. */
    private void kill() {
        this.die();
        this.fate = EnemyInspection.Fate.KILLED;
        this.gameWorld.enemies().reportEnded(this);
    }

    /**
     * A hit from another attacker discharges a charge: it lands its share of the hit again as magic,
     * twice that on a crit, credited to whoever charged it. Periodic damage never discharges one.
     */
    private void discharge(AttackProfile attacker, Damage landed) {
        if (this.isDead() || attacker.delivery() != Delivery.HIT || landed.amount() == 0) {
            return;
        }
        Optional<Effect> charge = this.activeEffects.find(EffectKind.CHARGED);
        if (charge.isEmpty() || charge.get().origin() == attacker.origin()) {
            return;
        }
        this.activeEffects.consume(EffectKind.CHARGED);
        this.stats.invalidate();
        this.reportEffects("discharged");
        float share = Effect.CHARGE_DISCHARGE_SHARE * (landed.critical() ? 2f : 1f);
        charge.get().sink().apply(Damage.magic(Math.round(landed.amount() * share)));
    }

    /**
     * A hit on a marked enemy is a guaranteed crit and ends the mark. Periodic damage never spends it,
     * nor does a hit on a crit-immune enemy: the mark waits.
     */
    private AttackProfile spendMark(AttackProfile attacker) {
        boolean spent = attacker.delivery() == Delivery.HIT && this.stats.value(EnemyStat.RESILIENCE) < 100f
                && this.activeEffects.consume(EffectKind.MARKED);
        if (spent) {
            this.reportEffects("spent-by-hit");
        }
        return spent ? attacker.withGuaranteedCrit() : attacker;
    }

    private TraitContext traitContext() {
        return new TraitContext(this.getHealthFraction(), this.alliesNearby);
    }

    /**
     * Empty while alive, and after a death until the first {@code doTick} captures it, so the fade
     * follows the simulation clock rather than the repaint rate.
     */
    public OptionalInt ticksSinceDeath(int gameTime) {
        return this.moments.ticksSince(Moment.DEATH, gameTime);
    }

    /**
     * Empty if never. Captured on the next {@code doTick}, like {@link #ticksSinceDeath},
     * because {@code doDamage} has no game time.
     */
    public OptionalInt ticksSinceCriticalHit(int gameTime) {
        return this.moments.ticksSince(Moment.CRITICAL_HIT, gameTime);
    }

    /** How many hits it has dodged. */
    int dodges() {
        return this.dodges;
    }

    /** Empty if it never dodged. Captured like {@link #ticksSinceCriticalHit}. */
    public OptionalInt ticksSinceDodge(int gameTime) {
        return this.moments.ticksSince(Moment.DODGE, gameTime);
    }

    /** Empty if its health was never turned back at once. Captured like {@link #ticksSinceCriticalHit}. */
    public OptionalInt ticksSinceRewind(int gameTime) {
        return this.moments.ticksSince(Moment.REWIND, gameTime);
    }

    /** Empty if no hit ever landed on a shield. Captured like {@link #ticksSinceCriticalHit}. */
    public OptionalInt ticksSinceShieldHit(int gameTime) {
        return this.moments.ticksSince(Moment.SHIELD_HIT, gameTime);
    }

    /** Empty if a hit never broke its last shield; running out of time isn't breaking. Captured like {@link #ticksSinceCriticalHit}. */
    public OptionalInt ticksSinceShieldBroken(int gameTime) {
        return this.moments.ticksSince(Moment.SHIELD_BROKEN, gameTime);
    }

    /** Empty if never. Captured like {@link #ticksSinceCriticalHit}. */
    public OptionalInt ticksSinceDamageTaken(int gameTime) {
        return this.moments.ticksSince(Moment.DAMAGE_TAKEN, gameTime);
    }

    public void recordAbilityCast(EffectKind kind, float radius, int gameTime) {
        this.lastAbilityCast = new AbilityCast(kind, radius, gameTime);
    }

    public Optional<AbilityCast> lastAbilityCast() {
        return Optional.ofNullable(this.lastAbilityCast);
    }

    public void recordAbilitySpawn(int gameTime) {
        this.moments.record(Moment.ABILITY_SPAWN, gameTime);
    }

    int ticksSinceLastHit() {
        return this.ticksSinceLastHit;
    }

    /** Empty for a mob that came from a wave. */
    public OptionalInt ticksSinceAbilitySpawn(int gameTime) {
        return this.moments.ticksSince(Moment.ABILITY_SPAWN, gameTime);
    }

    /**
     * Counts down the spawn delay; for a live mob resolves effects, moves and evaluates abilities;
     * on the tick its death is captured, evaluates abilities once more. A damage-over-time kill
     * skips movement.
     */
    public void doTick(int gameTime) {
        // doDamage() has no game time, and a hit can land in another phase of the same tick.
        this.moments.capturePending(gameTime);
        if (this.stage == LifeStage.WAITING) {
            this.countDownSpawnDelay(gameTime);
            return;
        }
        if (this.isDead()) {
            // Gated on the death capture, not on death: a tower can kill this mob after its own
            // doTick already ran this tick.
            if (this.ticksSinceDeath(gameTime).equals(OptionalInt.of(0))) {
                this.evaluateAbilities(gameTime);
                this.endObservation(this.fate == EnemyInspection.Fate.LEAKED ? "leaked" : "killed");
            }
            return;
        }
        // Read before tick(): an effect in its last tick must still slow this tick's movement.
        float speed = this.stats.value(EnemyStat.MOVE_SPEED);
        this.freezeMeter.tick(this.activeEffects.has(EffectKind.FREEZE), !this.activeEffects.isStopped());
        boolean healthChanged = this.regenerate();
        this.turnedHeals.tick();
        if (healthChanged || !this.activeEffects.isEmpty()) {
            this.tickEffects(speed);
        }
        // After tick() so an expiry is seen the tick it happens; before the dead-return so a lethal
        // damage-over-time tick still records the loss.
        this.effectTransitions.observe(this.activeEffects.activeKinds(), gameTime);
        if (this.isDead()) {
            return;
        }
        if (this.motion.advance(speed)) {
            this.leak();
            return;
        }
        this.trackBoardPresence();
        this.countAlliesNearby();
        this.countLiveTick();
        if (this.ticksSinceSpawn % MobHealth.SAMPLE_TICKS == 0) {
            this.health.record();
        }
        this.turn();
        if (!this.isSilenced()) {
            this.evaluateAbilities(gameTime);
        }
    }

    /**
     * A tick of regeneration, worth what spirit makes it. Under Backlash it lands as magic damage over time instead,
     * credited to whoever cast the hex.
     *
     * @return whether health changed
     */
    private boolean regenerate() {
        float perTick = this.stats.value(EnemyStat.REGENERATION);
        if (perTick < 0f) {
            return this.crumble(perTick);
        }
        int units = this.health.regenerationDue(this.restoredPerTick());
        if (units <= 0) {
            return false;
        }
        int healthBefore = this.health.current();
        Optional<Effect> backlash = this.activeEffects.find(EffectKind.BACKLASH);
        if (backlash.isPresent()) {
            this.observer.dealing(EffectKind.BACKLASH);
            backlash.get().sink().apply(Damage.magic(units));
            this.observer.dealt();
            return this.health.current() != healthBefore;
        }
        this.health.heal(units);
        boolean changed = this.health.current() != healthBefore;
        if (changed && this.observer.isOn()) {
            this.observer.report(new MobEvent.HealthChanged("regen", healthBefore, this.health.current()));
        }
        return changed;
    }

    /**
     * Regeneration below zero: health lost with no hit behind it, spirit or no spirit. A crumble that takes the last of
     * it is a kill like any other.
     */
    private boolean crumble(float perTick) {
        int units = -this.health.regenerationDue(perTick);
        if (units <= 0) {
            return false;
        }
        int before = this.health.current();
        this.health.decay(units);
        if (this.observer.isOn()) {
            this.observer.report(new MobEvent.HealthChanged("crumble", before, this.health.current()));
        }
        if (this.health.depleted()) {
            this.kill();
        }
        return true;
    }

    /**
     * The share of its full health coming back each second, whatever the source. Steady between the whole units it
     * lands in, and {@code 0} whenever nothing comes back: at full health, while it crumbles, at no worth, or under
     * Backlash, where regeneration lands as damage.
     */
    public float healingPerSecond() {
        float perTick = this.restoredPerTick();
        if (perTick <= 0f || this.isDead() || this.health.current() >= this.health.max()
                || this.activeEffects.has(EffectKind.BACKLASH)) {
            return 0f;
        }
        return perTick * TickRate.TICKS_PER_SECOND / this.health.max();
    }

    /** How full a fading level or pool is, from 0 to 1; empty for any other kind, or when it isn't active. */
    public OptionalDouble effectFullness(EffectKind kind) {
        return this.activeEffects.fullness(kind);
    }

    /** What a tick of regeneration restores: the stat, worth what spirit makes it. */
    private float restoredPerTick() {
        return this.stats.value(EnemyStat.REGENERATION) * this.restoreFactor();
    }

    /** What spirit makes its recovery worth: regeneration restores this many times itself, a shield holds as much. */
    private float restoreFactor() {
        return StatCurves.restoreFactor(this.stats.value(EnemyStat.SPIRIT));
    }

    private void countDownSpawnDelay(int gameTime) {
        this.delay--;
        if (this.delay == 0) {
            this.stage = LifeStage.LIVE;
            this.entryOrdinal = this.gameWorld.enemies().recordEntry();
            this.doTick(gameTime);
        }
    }

    private void tickEffects(float speed) {
        int cellSize = this.gameWorld.getBoard().scale();
        this.activeEffects.tick(cellSize > 0 ? speed / cellSize : 0f, this.observer);
        this.observer.dealt();
        this.stats.invalidate();
        this.reportEffects(EffectDiff.TICK);
    }

    private void trackBoardPresence() {
        this.onBoard = this.motion.isOnBoard();
        if (this.onBoard) {
            if (!this.inDaylight()) {
                this.definition.disruption().ifPresent(aura -> this.gameWorld.disruptions().add(this.getX(), this.getY(), aura));
            }
        }
    }

    /** Only for a mob whose traits read it; a change re-derives the stats that follow it. */
    private void countAlliesNearby() {
        if (!this.readsAllies) {
            return;
        }
        int near = this.onBoard
                ? this.gameWorld.enemies().liveNear(this, TraitContext.ALLY_REACH_CELLS * this.gameWorld.getBoard().scale())
                : 0;
        if (near != this.alliesNearby) {
            this.alliesNearby = near;
            this.stats.invalidate();
        }
    }

    private void countLiveTick() {
        this.ticksSinceSpawn++;
        if (this.ticksSinceLastHit < Integer.MAX_VALUE) {
            this.ticksSinceLastHit++;
        }
    }

    private void turn() {
        switch (this.definition.movement()) {
            case RotorMovement rotor -> this.facingRadians += rotor.radiansPerTick();
            case FixedMovement ignored -> {
            }
            case PathDirectionalMovement ignored -> {
            }
            case PulseMovement ignored -> {
            }
            case SwingMovement ignored -> {
            }
            case StrideMovement ignored -> {
            }
        }
    }

    /**
     * Costs a life and the score this mob's bounty would have paid, then kills it through the
     * normal fade path. It does not loop back, so no tower gets a second chance at its bounty.
     */
    private void leak() {
        this.die();
        this.fate = EnemyInspection.Fate.LEAKED;
        this.gameWorld.enemies().reportEnded(this);
    }

    private void die() {
        this.stage = LifeStage.DEAD;
        this.moments.markPending(Moment.DEATH);
    }

    /** An effect its abilities put on others is named after it, while anything is observed. */
    private void evaluateAbilities(int gameTime) {
        EnemyObservation observation = this.gameWorld.enemyObservation();
        if (observation.anyObserved() && !this.definition.abilities().isEmpty()) {
            observation.during("#" + this.id, () -> this.evaluateEachAbility(gameTime));
        } else {
            this.evaluateEachAbility(gameTime);
        }
    }

    private void evaluateEachAbility(int gameTime) {
        List<Ability> abilities = this.definition.abilities();
        for (int i = 0; i < abilities.size(); i++) {
            Ability ability = abilities.get(i);
            AbilityState state = this.abilityStates.get(i);
            state.drawMoment(ability.trigger(), this.gameWorld.random());
            AbilityContext context = new MobAbilityContext(this, this.gameWorld, gameTime, state.source());
            if (AbilityEvaluator.shouldFire(ability.trigger(), state, context)) {
                AbilityEvaluator.execute(ability.action(), context);
            }
        }
    }

    private enum LifeStage {
        /** Counting down its spawn delay: not on the board yet. */
        WAITING,
        LIVE,
        /** Fading out; stays in the roster until the fade completes. */
        DEAD
    }
}
