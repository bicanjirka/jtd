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
import td.tower.TowerSheetContent;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TowerVisitor;
import td.tower.spell.SpellCaster;
import td.tower.targeting.TargetSelector;
import td.tower.upgrade.OwnedMechanics;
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

    public static final int PRICE = 20;
    public static final float DAMAGE_POINTS = 7f;
    public static final float RANGE = 2.5f;
    public static final float CORE_CELLS = 0.75f;
    public static final float EDGE_CELLS = 1.25f;

    /** A throw a second. */
    private static final int COOLDOWN_MAX = 19;

    public static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, COOLDOWN_MAX)
            .with(TowerStat.AREA_RADIUS, CORE_CELLS).with(TowerStat.BLAST_EDGE, EDGE_CELLS)
            .with(TowerStat.ARMOR_PENETRATION_FLAT, 0f);

    private final EnemyRegistry enemies;
    private final TowerStatPublisher published;
    private final OwnedMechanics<BurstMechanic> mechanics;
    private final TargetSelector randomAim;
    private final BurstSpecs specs;
    private final BurstBlasts blasts;
    private final BurstLightning lightning;
    private final BurstPassive passive;
    private final BurstHexes hexes;
    private final BurstClouds clouds;
    private final BurstEffigies effigies;
    private final BurstCasts casts;
    private final BurstScene scene;
    private final BurstSpellCaster caster;
    private final BurstSheet sheet = new BurstSheet();
    // Both threads ask for the fork, and every frame does; it follows the mechanics alone, so it is cached per mechanic
    // list, which a purchase replaces whole.
    private volatile ForkedBy forked = new ForkedBy(List.of(), Fork.NONE);
    private BurstFight fight = BurstFight.ready();

    BurstTower(OwnedMechanics<BurstMechanic> mechanics, TowerStatPublisher published, EnemyRegistry enemies,
               TargetSelector randomAim, BurstSpecs specs, BurstBlasts blasts, BurstLightning lightning,
               BurstPassive passive, BurstHexes hexes, BurstClouds clouds, BurstEffigies effigies, BurstCasts casts,
               BurstScene scene, BurstSpellCaster caster) {
        this.mechanics = mechanics;
        this.published = published;
        this.enemies = enemies;
        this.randomAim = randomAim;
        this.specs = specs;
        this.blasts = blasts;
        this.lightning = lightning;
        this.passive = passive;
        this.hexes = hexes;
        this.clouds = clouds;
        this.effigies = effigies;
        this.casts = casts;
        this.scene = scene;
        this.caster = caster;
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
        return this.caster.now();
    }

    @Override
    public void settle(int gameTime) {
        BurstSpec spec = this.specs.now();
        this.blasts.forgetOld();
        this.lightning.forgetOldBolts();
        this.casts.forgetOld();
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
            BurstSpec spec = this.specs.of(owned);
            List<EnemyMob> inReach = spec.reach().matching(this.enemies);
            if (!inReach.isEmpty()) {
                this.casts.castReady(owned, spec, inReach);
                if (ready) {
                    this.randomAim.selectFrom(inReach).ifPresent(target -> {
                        this.blasts.throwAt(target);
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
        this.blasts.endFight();
        this.lightning.endFight();
        this.passive.endFight();
        this.hexes.endFight();
        this.clouds.endFight();
        this.effigies.endFight();
        this.casts.endFight(this.specs.now().barsStartFull());
    }

    /** Lands every stone, jump, curse and soul or spark whose flight ends now. */
    private void landArrived(BurstSpec spec) {
        this.blasts.landArrived(spec);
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
        Fork fork = switch (this.specs.of(owned).passive()) {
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
        return this.specs.now().hexes().choking();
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
        return this.casts.ticksSinceCast(gameTime, window);
    }

    /** The ability it cast last, its own or the player's, while the cast is kept. */
    public Optional<Term> lastCast() {
        return this.casts.lastCast();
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
