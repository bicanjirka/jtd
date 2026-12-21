package td.tower.burst;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.term.Term;
import td.tower.BuffEmitter;
import td.tower.FireClock;
import td.tower.PrismMark;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerFactory;
import td.tower.TowerKind;
import td.tower.TowerParts;
import td.tower.TowerSheetContent;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TowerVisitor;
import td.tower.TurnClock;
import td.tower.spell.SpellCaster;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.RandomSelector;
import td.tower.targeting.TargetSelector;
import td.tower.upgrade.OwnedMechanics;
import td.util.RandomSource;
import td.util.ThreadConfined;

import java.util.List;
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

    public static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, COOLDOWN_MAX)
            .with(TowerStat.AREA_RADIUS, CORE_CELLS).with(TowerStat.BLAST_EDGE, EDGE_CELLS)
            .with(TowerStat.ARMOR_PENETRATION_FLAT, 0f);

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final TowerStatPublisher published;
    private final OwnedMechanics<BurstMechanic> mechanics;
    private final TargetSelector randomAim;
    private final BurstParts parts;
    private final BurstScene scene;
    private final BurstSpellCaster caster;
    private final BurstSheet sheet = new BurstSheet();
    // Both threads ask for the fork, and every frame does; it follows the mechanics alone, so it is cached per mechanic
    // list, which a purchase replaces whole.
    private volatile ForkedBy forked = new ForkedBy(List.of(), Fork.NONE);
    private BurstFight fight = BurstFight.ready();

    private BurstTower(TowerParts parts, OwnedMechanics<BurstMechanic> mechanics, EnemyRegistry enemies,
                       RandomSource random) {
        this.mechanics = mechanics;
        this.site = parts.site();
        this.clock = parts.clock();
        this.published = parts.published();
        this.enemies = enemies;
        this.randomAim = PreferringSelector.priority(new RandomSelector(random));
        this.parts = BurstParts.of(parts, enemies, () -> this.spec(this.mechanics.all()));
        this.scene = new BurstScene(this.site, this.published, enemies, this.parts, () -> this.spec(this.mechanics.all()));
        this.caster = new BurstSpellCaster(mechanics, () -> this.spec(this.mechanics.all()), enemies, this.parts);
    }

    /**
     * Its behaviour from {@code parts}, holding {@code mechanics}: it blasts {@code enemies} and rolls on {@code random}.
     */
    public static BurstTower of(TowerParts parts, OwnedMechanics<BurstMechanic> mechanics, EnemyRegistry enemies,
                                RandomSource random) {
        return new BurstTower(parts, mechanics, enemies, random);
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

    @Override
    public Optional<SpellCaster> spellCaster() {
        return this.caster.owned() ? Optional.of(this.caster) : Optional.empty();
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
        this.parts.blasts().forgetOld();
        this.parts.lightning().forgetOldBolts();
        this.parts.passive().settle(spec);
        this.parts.hexes().keep(spec.hexes());
        this.parts.hexes().forkClouds(spec.hexes());
        this.landArrived(spec);
        this.parts.clouds().drift(spec);
        this.parts.effigies().pass();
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
                this.parts.casts().castReady(owned, spec, inReach);
                if (ready) {
                    this.randomAim.selectFrom(inReach).ifPresent(target -> {
                        this.parts.blasts().throwAt(target);
                        this.fight.clock.spend();
                    });
                }
            }
        }
        this.fight.clock.advance(this.published.stats().attackRate());
    }

    @Override
    public void standDown(int gameTime) {
        // It holds nothing: all it sends is on its own way.
    }

    /** A wave's end: nothing of the fight is left, and with Full Bars every spell bar is full for the next wave. */
    @Override
    public void endFight() {
        this.fight = BurstFight.ready();
        this.parts.blasts().endFight();
        this.parts.lightning().endFight();
        this.parts.passive().endFight();
        this.parts.hexes().endFight();
        this.parts.clouds().endFight();
        this.parts.effigies().endFight();
        this.parts.casts().endFight(this.spec(this.mechanics.all()).barsStartFull());
    }

    /** Lands every stone, jump, curse and soul or spark whose flight ends now. */
    private void landArrived(BurstSpec spec) {
        this.parts.blasts().landArrived(spec);
        this.parts.lightning().landArrived(spec);
        this.parts.hexes().landArrived(spec.hexes());
        this.parts.passive().landArrived(spec);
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

    /** What a frame reads of its parts: what they have in flight, hold and struck lately. */
    public BurstScene scene() {
        return this.scene;
    }

    public float getCoolDownFraction() {
        return this.fight.clock.remaining();
    }

    /** Whether every hex it casts also Silences. */
    public boolean chokes() {
        return this.spec(this.mechanics.all()).hexes().choking();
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

    /** The ticks since its last cast, if it was no more than {@code window} ticks before {@code gameTime}. */
    public OptionalInt ticksSinceCast(int gameTime, int window) {
        return this.parts.casts().ticksSinceCast(gameTime, window);
    }

    /** The ability it cast last this fight, if any. */
    public Optional<Term> lastCast() {
        return this.parts.casts().lastCast();
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitBurstTower(tower, this);
    }

    private record ForkedBy(List<BurstMechanic> mechanics, Fork fork) {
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

        static BurstFight ready() {
            return new BurstFight();
        }
    }
}
