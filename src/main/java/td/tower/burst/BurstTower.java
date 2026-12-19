package td.tower.burst;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.term.Term;
import td.tower.AbilityBars;
import td.tower.Arrivals;
import td.tower.BuffEmitter;
import td.tower.FireClock;
import td.tower.MomentMemory;
import td.tower.PrismMark;
import td.tower.ShotArming;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerFactory;
import td.tower.TowerHits;
import td.tower.TowerKind;
import td.tower.TowerParts;
import td.tower.TowerSheetContent;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TowerStats;
import td.tower.TowerStatuses;
import td.tower.TowerTerm;
import td.tower.TowerVisitor;
import td.tower.TurnClock;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityUnits;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.RandomSelector;
import td.tower.targeting.TargetSelector;
import td.tower.upgrade.OwnedMechanics;
import td.util.RandomSource;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;


/**
 * The cheap area tower: it throws a stone at a random visible enemy in range, at where the enemy stands, and the stone
 * bursts where it lands, at full damage in its core and less at its edge, hidden enemies included. Forked, it earns a
 * currency by fighting and spends it on abilities: Sparks for the Stormcaller's lightning, Souls for the Hexer's hexes.
 * <p>
 * What each owned node does lives in its data or in a {@link BurstMechanic}: the tower reads one spec from them and
 * lets the ones that bring an ability cast it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class BurstTower implements TowerKind {

    public static final int PRICE = 15;
    public static final float DAMAGE_POINTS = 7f;
    public static final float RANGE = 2.5f;
    public static final float CORE_CELLS = 0.75f;
    public static final float EDGE_CELLS = 1.25f;

    /** A throw a second. */
    private static final int COOLDOWN_MAX = 19;
    /** How far a stone flies over the ground in a tick, in cells: a walking enemy is still in the core when it lands. */
    private static final float STONE_CELLS_PER_TICK = 0.2f;

    public static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, COOLDOWN_MAX)
            .with(TowerStat.AREA_RADIUS, CORE_CELLS).with(TowerStat.BLAST_EDGE, EDGE_CELLS)
            .with(TowerStat.ARMOR_PENETRATION_FLAT, 0f);

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final TowerHits hits;
    private final TowerStatuses statuses;
    private final AbilityBars abilityBars;
    private final OwnedMechanics<BurstMechanic> mechanics;
    private final Map<String, StoneKind> stones;
    private final TargetSelector randomAim;
    private final BurstLightning lightning;
    private final BurstPassive passive;
    private final BurstHexes hexes;
    private final BurstClouds clouds;
    private final BurstEffigies effigies;
    private final BurstBlasts blasts;
    private final BurstCasts casts;
    private final BurstSheet sheet = new BurstSheet();
    // Both threads ask for the fork, and every frame does; it follows the mechanics alone, so it is cached per mechanic
    // list, which a purchase replaces whole.
    private volatile ForkedBy forked = new ForkedBy(List.of(), Fork.NONE);
    private BurstFight fight = BurstFight.ready();

    BurstTower(TowerSite site, TurnClock clock, TowerStatPublisher published, ShotArming arming, TowerHits hits,
               TowerStatuses statuses, AbilityBars abilityBars, EnemyRegistry enemies, RandomSource random,
               OwnedMechanics<BurstMechanic> mechanics, Map<String, StoneKind> stones) {
        this.mechanics = mechanics;
        this.stones = stones;
        this.site = site;
        this.clock = clock;
        this.published = published;
        this.arming = arming;
        this.hits = hits;
        this.statuses = statuses;
        this.abilityBars = abilityBars;
        this.enemies = enemies;
        this.randomAim = PreferringSelector.priority(new RandomSelector(random));
        this.passive = new BurstPassive(site, clock, enemies, published, hits, abilityBars);
        this.lightning = new BurstLightning(site, clock, enemies, arming, hits, abilityBars, this.passive);
        this.blasts = new BurstBlasts(site, clock, enemies, arming, hits, this.passive, this.lightning);
        this.hexes = new BurstHexes(site, clock, enemies, published, hits, () -> this.spec(this.mechanics.all()));
        this.clouds = new BurstClouds(site, clock, enemies, published, this.lightning);
        this.effigies = new BurstEffigies(site, enemies, published, hits);
        this.casts = new BurstCasts(published, statuses, abilityBars, this.lightning, this.hexes, this.clouds,
                this.effigies);
    }

    /**
     * Its behaviour from {@code parts}, holding {@code mechanics} and throwing the stone {@code stones} names for the
     * stone node it bought last: it blasts {@code enemies} and rolls on {@code random}.
     */
    public static BurstTower of(TowerParts parts, OwnedMechanics<BurstMechanic> mechanics, Map<String, StoneKind> stones,
                                EnemyRegistry enemies, RandomSource random) {
        return new BurstTower(parts.site(), parts.clock(), parts.published(), parts.arming(), parts.hits(),
                parts.statuses(), parts.abilityBars(), enemies, random, mechanics, stones);
    }

    @Override
    public OwnedMechanics<BurstMechanic> ownedMechanics() {
        return this.mechanics;
    }

    @Override
    public TowerSheetContent sheet() {
        return this.sheet;
    }

    @Override
    public BuffEmitter emitter() {
        return BuffEmitter.none();
    }

    @Override
    public Optional<PrismMark> prismMark() {
        return Optional.of(PrismMark.VULNERABLE);
    }

    @Override
    public boolean aimsSingleShots() {
        return false;
    }

    @Override
    public boolean isPassive() {
        return false;
    }


    /** What its fork, Arc and hexes are like, as the mechanics in {@code owned} make them. */
    private BurstSpec spec(List<BurstMechanic> owned) {
        BurstSpec spec = BurstSpec.from(this.site.viewpoint(this.published.stats().rangeReal()));
        for (BurstMechanic mechanic : owned) {
            spec = mechanic.refineSpec(spec);
        }
        return spec;
    }

    @Override
    public void settle(int gameTime) {
        BurstSpec spec = this.spec(this.mechanics.all());
        this.blasts.forgetOld();
        this.lightning.forgetOldBolts();
        this.passive.settle(spec);
        this.hexes.keep(spec.hexes());
        this.hexes.forkClouds(spec.hexes());
        this.landArrived(spec);
        this.clouds.drift(spec);
        this.effigies.pass();
    }

    @Override
    public void act(int gameTime) {
        List<BurstMechanic> owned = this.mechanics.all();
        boolean ready = this.fight.clock.isReady();
        boolean casting = BurstCasts.anyReady(owned);
        if (ready || casting) {
            BurstSpec spec = this.spec(owned);
            List<EnemyMob> inReach = spec.reach().matching(this.enemies);
            if (!inReach.isEmpty()) {
                this.casts.castReady(owned, spec, inReach)
                        .ifPresent(cast -> this.fight.lastCast = Optional.of(new CastMoment(cast, this.clock.now())));
                if (ready) {
                    this.randomAim.selectFrom(inReach).ifPresent(this::throwAt);
                }
            }
        }
        this.fight.clock.advance(this.published.stats().attackRate());
    }

    @Override
    public void standFrozen(int gameTime) {
        // It holds nothing: all it sends is on its own way.
    }

    /** A wave's end: nothing of the fight is left, and with Full Bars every spell bar is full for the next wave. */
    @Override
    public void endFight() {
        this.fight = BurstFight.ready();
        this.blasts.endFight();
        this.lightning.endFight();
        this.passive.endFight();
        this.hexes.endFight();
        this.clouds.endFight();
        this.effigies.endFight();
        if (this.spec(this.mechanics.all()).barsStartFull()) {
            this.abilityBars.earn(AbilityUnits.whole(AbilityBar.CAPACITY));
        }
    }

    /** Throws a stone at where {@code target} stands: it flies with the stats it was thrown with, charged or not. */
    private void throwAt(EnemyMob target) {
        boolean charged = this.statuses.holds(TowerTerm.ARC);
        TowerStats stats = this.arming.beginShot();
        Vec2 to = target.position();
        this.fight.stones.add(new Stone(to, stats, charged, BurstFlight.over(this.clock, this.site,
                BurstFlight.centerOf(this.site), to, STONE_CELLS_PER_TICK)));
        this.fight.clock.spend();
    }

    /** Lands every stone, jump, curse and soul or spark whose flight ends now. */
    private void landArrived(BurstSpec spec) {
        int now = this.clock.now();
        Arrivals.takeDue(this.fight.stones, stone -> stone.flight().landsAt(), now).forEach(stone -> this.blasts.land(stone, spec));
        this.lightning.landArrived(spec);
        this.hexes.landArrived(spec.hexes());
        this.passive.landArrived(spec);
    }

    /** What the fork has made it: the Stormcaller on Static, the Hexer on Soulbrand. */
    public Fork fork() {
        List<BurstMechanic> owned = this.mechanics.all();
        ForkedBy last = this.forked;
        if (last.mechanics() == owned) {
            return last.fork();
        }
        Fork fork = switch (this.spec(owned).passive()) {
            case NONE -> Fork.NONE;
            case STATIC -> Fork.STORMCALLER;
            case SOULBRAND -> Fork.HEXER;
        };
        this.forked = new ForkedBy(owned, fork);
        return fork;
    }

    @Override
    public String displayName() {
        return switch (this.fork()) {
            case NONE -> TowerFactory.Type.BURST.displayName();
            case STORMCALLER -> "Stormcaller";
            case HEXER -> "Hexer";
        };
    }

    /** The stones in flight, oldest first. */
    public List<Stone> stonesInFlight() {
        return List.copyOf(this.fight.stones);
    }

    /** The curses on their way. */
    public List<Curse> cursesInFlight() {
        return this.hexes.cursesInFlight();
    }

    /** Each hex it holds on a living enemy, and how strong it is now. */
    public List<HexHold> heldHexes() {
        return this.hexes.held(this.spec(this.mechanics.all()).hexes());
    }

    /** The Dooms that paid out in the last second. */
    public List<DoomBite> recentDoomBites() {
        return this.hexes.recentBites();
    }

    /** The Backlash strikes of the last second. */
    public List<BacklashStrike> recentBacklashStrikes() {
        return this.hexes.recentStrikes();
    }

    /** The Storm Clouds overhead. */
    public List<StormCloud> cloudsOverhead() {
        return this.clouds.overhead();
    }

    /** The enemies it has bound in an Effigy. */
    public List<EffigyHold> effigies() {
        return this.effigies.held();
    }

    /** The souls and sparks flying home. */
    public List<Wisp> wispsInFlight() {
        return this.passive.wispsInFlight();
    }

    /** The blasts that landed in the last few ticks. */
    public List<Blast> recentBlasts() {
        return this.blasts.recent();
    }

    /** The bolts that struck in the last few ticks: the Arc's jumps and the casts. */
    public List<Bolt> recentBolts() {
        return this.lightning.recentBolts();
    }

    public float getCoolDownFraction() {
        return this.fight.clock.remaining();
    }

    /** Whether an ability it owns is full and waits for a target. */
    public boolean holdsAFullAbility() {
        return BurstCasts.anyReady(this.mechanics.all());
    }

    /** Whether an enemy it may aim at stands in its range. Game loop only. */
    public boolean seesAnEnemy() {
        return InRangeTargetQuery.visible(this.site.centerX(), this.site.centerY(), this.published.stats().rangeReal())
                .anyIn(this.enemies);
    }

    /** The stone the stone node it bought last makes it throw. */
    public StoneKind stoneKind() {
        return StoneKind.lastBought(this.published.upgrades().owned(), this.stones);
    }

    /** The whole Sparks the fullest of its abilities that charge with them holds; 0 with none. */
    public int sparksHeld() {
        return BurstCasts.held(this.mechanics.all(), TowerTerm.SPARK);
    }

    /** The whole Souls the fullest of its abilities that charge with them holds; 0 with none. */
    public int soulsHeld() {
        return BurstCasts.held(this.mechanics.all(), TowerTerm.SOUL);
    }

    /** Whether its next stone carries an Arc. */
    public boolean arcPrimed() {
        return this.statuses.holds(TowerTerm.ARC);
    }

    /** Whether it owns an ability that is {@code ability}: a hex, a Shockwave, a Thunderstrike. */
    public boolean casts(Term ability) {
        for (BurstMechanic mechanic : this.mechanics.all()) {
            if (mechanic.ability().filter(charge -> charge.ability().term().equals(ability)).isPresent()) {
                return true;
            }
        }
        return false;
    }

    /** Whether a range upgrade carries it past its base range, which a longer arm shows. */
    public boolean reachesPastItsBase() {
        return this.published.reachesPastItsBase();
    }

    /** The ticks since its last cast, if it was no more than {@code window} ticks before {@code gameTime}. */
    public OptionalInt ticksSinceCast(int gameTime, int window) {
        return this.fight.lastCast.map(cast -> MomentMemory.ticksSince(OptionalInt.of(cast.atTick()), gameTime, window))
                .orElse(OptionalInt.empty());
    }

    /** The ability it cast last this fight, if any. */
    public Optional<Term> lastCast() {
        return this.fight.lastCast.map(CastMoment::ability);
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitBurstTower(tower, this);
    }

    private record ForkedBy(List<BurstMechanic> mechanics, Fork fork) {
    }

    /** The ability it cast last, and the tick it cast on. */
    private record CastMoment(Term ability, int atTick) {
    }

    /** What the fork has made the Burst. */
    public enum Fork {
        NONE,
        STORMCALLER,
        HEXER
    }

    /** What a fight changes, as {@link #ready} builds it; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class BurstFight {
        private final FireClock clock = new FireClock(COOLDOWN_MAX);
        private final List<Stone> stones = new ArrayList<>();
        private Optional<CastMoment> lastCast = Optional.empty();

        static BurstFight ready() {
            return new BurstFight();
        }
    }
}
