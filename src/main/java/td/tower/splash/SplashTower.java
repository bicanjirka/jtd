package td.tower.splash;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HitResult;
import td.path.Vec2;
import td.stat.StatBreakdown;
import td.stat.StatModifiers;
import td.stat.StatPart;
import td.tower.AbilityBars;
import td.tower.AppliedEffect;
import td.tower.Arrivals;
import td.tower.AttackRows;
import td.tower.BuffEmitter;
import td.tower.FightReadout;
import td.tower.FireClock;
import td.tower.MomentMemory;
import td.tower.PrismMark;
import td.tower.SheetHeading;
import td.tower.ShotArming;
import td.tower.ShotFlight;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerBlueprint;
import td.tower.TowerFactory;
import td.tower.TowerHits;
import td.tower.TowerKind;
import td.tower.TowerSheetContent;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStatPublisher;
import td.tower.TowerStats;
import td.tower.TowerStatus;
import td.tower.TowerStatuses;
import td.tower.TowerTerm;
import td.tower.TowerVisitor;
import td.tower.TurnClock;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityUnits;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.tower.targeting.HighestHealthSelector;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.NearestSelector;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.RandomSelector;
import td.tower.targeting.SoonestOutSelector;
import td.tower.targeting.TargetSelector;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeNode;
import td.util.RandomSource;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;


/**
 * The cheap area tower: it throws a stone at a random visible enemy in range, at where the enemy stands, and the stone
 * bursts where it lands, at full damage in its core and less at its edge, hidden enemies included. Forked, it earns a
 * currency by fighting and spends it on abilities: Sparks for the Stormcaller's lightning, Souls for the Hexer's hexes.
 * <p>
 * What each owned node does lives in its data or in a {@link SplashMechanic}: the tower reads one spec from them and
 * lets the ones that bring an ability cast it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class SplashTower implements TowerKind, TowerSheetContent {

    public static final int PRICE = 15;
    public static final float DAMAGE_POINTS = 7f;
    public static final float RANGE = 2.5f;
    public static final float CORE_CELLS = 0.75f;
    public static final float EDGE_CELLS = 1.25f;
    /** What the edge of a blast deals, a share of its core's damage. */
    public static final float EDGE_SHARE = 0.5f;

    /** A throw a second. */
    private static final int COOLDOWN_MAX = 19;
    private static final SheetHeading HEADING = SheetHeading.of(
            "A stone lands where its target stood when it was thrown, and bursts there.", "random");
    /** How far a stone flies over the ground in a tick, in cells: a walking enemy is still in the core when it lands. */
    private static final float STONE_CELLS_PER_TICK = 0.2f;
    private static final float WISP_CELLS_PER_TICK = 0.3f;
    private static final float CURSE_CELLS_PER_TICK = 0.35f;
    private static final int MIN_FLIGHT_TICKS = 2;
    /** The pause between two jumps of an Arc, so each reads on its own. */
    private static final int HOP_TICKS = 4;
    /** How far above its target a Thunderstrike's bolt starts, in cells. */
    private static final float THUNDERSTRIKE_HEIGHT_CELLS = 2f;
    private static final TargetSelector THUNDERSTRIKE_AIM = PreferringSelector.priority(new HighestHealthSelector());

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
    private final OwnedMechanics<SplashMechanic> mechanics = new OwnedMechanics<>(SplashUpgrades.MECHANICS);
    private final TargetSelector randomAim;
    private final Hexing hexing = new Hexing();
    // Both threads ask for the fork, and every frame does; it follows the mechanics alone, so it is cached per mechanic
    // list, which a purchase replaces whole.
    private volatile ForkedBy forked = new ForkedBy(List.of(), Fork.NONE);
    private SplashFight fight = SplashFight.ready(this.hexing);

    SplashTower(TowerSite site, TurnClock clock, TowerStatPublisher published, ShotArming arming, TowerHits hits,
                TowerStatuses statuses, AbilityBars abilityBars, EnemyRegistry enemies, RandomSource random) {
        this.site = site;
        this.clock = clock;
        this.published = published;
        this.arming = arming;
        this.hits = hits;
        this.statuses = statuses;
        this.abilityBars = abilityBars;
        this.enemies = enemies;
        this.randomAim = PreferringSelector.priority(new RandomSelector(random));
    }

    /** What it is built from: it blasts {@code enemies} and rolls on {@code random}. */
    public static TowerBlueprint<SplashTower> blueprint(EnemyRegistry enemies, RandomSource random) {
        return new TowerBlueprint<>(TowerFactory.Type.SPLASH, SplashUpgrades.TREE, BASE,
                parts -> new SplashTower(parts.site(), parts.clock(), parts.published(), parts.arming(), parts.hits(), parts.statuses(), parts.abilityBars(), enemies, random));
    }

    @Override
    public OwnedMechanics<SplashMechanic> ownedMechanics() {
        return this.mechanics;
    }

    @Override
    public TowerSheetContent sheet() {
        return this;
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
    public boolean isPassive() {
        return false;
    }


    /** What its fork, Arc and hexes are like, as the mechanics in {@code owned} make them. */
    private SplashSpec spec(List<SplashMechanic> owned) {
        SplashSpec spec = SplashSpec.from(this.site.viewpoint(this.published.stats().rangeReal()));
        for (SplashMechanic mechanic : owned) {
            spec = mechanic.refineSpec(spec);
        }
        return spec;
    }

    private Vec2 center() {
        return new Vec2(this.site.centerX(), this.site.centerY());
    }

    @Override
    public void act(int gameTime) {
        List<SplashMechanic> owned = this.mechanics.all();
        SplashSpec spec = this.spec(owned);
        this.forgetOldTraces();
        this.settlePassive(spec);
        this.fight.hexKeeper.doTick(spec.hexes());
        this.forkClouds(spec);
        this.landArrived(spec);
        boolean ready = this.fight.clock.isReady();
        boolean casting = owned.stream().flatMap(mechanic -> mechanic.ability().stream()).anyMatch(AbilityCharge::isReady);
        if (ready || casting) {
            List<EnemyMob> inReach = spec.reach().matching(this.enemies);
            if (!inReach.isEmpty()) {
                this.abilityBars.castReady(owned, mechanic -> mechanic.cast(new Casting(spec, inReach,
                        spec.spellsMark() && mechanic.ability().map(AbilityCharge::ability)
                                .filter(SpellMarkMechanic::isSpell).isPresent())));
                if (ready) {
                    this.randomAim.selectFrom(inReach).ifPresent(this::throwAt);
                }
            }
        }
        this.fight.clock.advance(this.published.stats().attackRate());
    }

    @Override
    public void endFight() {
        this.fight = SplashFight.ready(this.hexing);
    }

    private void forgetOldTraces() {
        this.fight.blasts.removeIf(blast -> MomentMemory.forgets(blast.tick(), this.clock.now()));
        this.fight.bolts.removeIf(bolt -> MomentMemory.forgets(bolt.tick(), this.clock.now()));
    }

    /** Throws a stone at where {@code target} stands: it flies with the stats it was thrown with, charged or not. */
    private void throwAt(EnemyMob target) {
        boolean charged = this.statuses.holds(TowerTerm.ARC);
        TowerStats stats = this.arming.beginShot();
        Vec2 to = target.position();
        this.fight.stones.add(new Stone(to, stats, charged, this.flightOver(this.center(), to, STONE_CELLS_PER_TICK)));
        this.fight.clock.spend();
    }

    /** A flight from {@code from} to {@code to} at {@code cellsPerTick}, starting now. */
    private ShotFlight flightOver(Vec2 from, Vec2 to, float cellsPerTick) {
        return ShotFlight.across(this.clock.now(), Math.hypot(to.x() - from.x(), to.y() - from.y()),
                cellsPerTick * this.site.cellPixels(), MIN_FLIGHT_TICKS);
    }

    /** Lands every stone, jump, curse and soul or spark whose flight ends now. */
    private void landArrived(SplashSpec spec) {
        int now = this.clock.now();
        Arrivals.takeDue(this.fight.stones, stone -> stone.flight().landsAt(), now).forEach(stone -> this.land(stone, spec));
        Arrivals.takeDue(this.fight.hops, hop -> hop.hop().flight().landsAt(), now).forEach(hop -> this.landHop(hop, spec));
        Arrivals.takeDue(this.fight.curses, curse -> curse.curse().flight().landsAt(), now)
                .forEach(curse -> this.landCurse(curse, spec));
        Arrivals.takeDue(this.fight.wisps, wisp -> wisp.wisp().flight().landsAt(), now)
                .forEach(wisp -> this.abilityBars.earn(wisp.pays()));
    }

    /**
     * A stone lands with the stats it was thrown with: everything within its edge takes a hit, the core at full damage;
     * what it damaged carries the passive's stack, and what it dealt earns the currency. A charged stone starts its Arc
     * from there.
     */
    private void land(Stone stone, SplashSpec spec) {
        TowerStats stats = stone.stats();
        float core = stats.value(TowerStat.AREA_RADIUS) * this.site.cellPixels();
        float edge = Math.max(core, stats.value(TowerStat.BLAST_EDGE) * this.site.cellPixels());
        Vec2 at = stone.to();
        List<EnemyMob> caught = InRangeTargetQuery.everyone(at, edge).matching(this.enemies);
        float core2 = core * core;
        long credited = 0L;
        for (EnemyMob enemy : caught) {
            double dx = enemy.getX() - at.x();
            double dy = enemy.getY() - at.y();
            float share = dx * dx + dy * dy <= core2 ? 1f : EDGE_SHARE;
            HitAdjustment adjustment = this.arming.adjustment(enemy, HitKind.BLAST, 0f, stats);
            int amount = Math.round(stats.damage() * share * adjustment.damageFactor());
            HitResult hit = this.hits.land(enemy, Damage.physical(amount), adjustment.applyTo(stats.attack()));
            if (hit.dodged()) {
                continue;
            }
            this.arming.report(enemy, HitKind.BLAST, hit.critical(), enemy.isDead());
            credited += hit.credited();
            this.tag(enemy, hit, spec);
        }
        if (spec.passive() != Passive.NONE && credited > 0L) {
            this.abilityBars.earn(AbilityUnits.forDamage((int) Math.min(Integer.MAX_VALUE, credited), spec.damagePerUnit()));
        }
        this.fight.blasts.add(new Blast(at, core, edge, this.clock.now()));
        if (stone.charged()) {
            ArcRun run = new ArcRun(stats, spec.arc());
            this.jumpOn(at, Optional.empty(), run);
        }
    }

    /** {@code enemy} carries the passive's stack once a hit reached its health. */
    private void tag(EnemyMob enemy, HitResult hit, SplashSpec spec) {
        if (spec.passive() != Passive.NONE && hit.landed().amount() > 0) {
            this.fight.tags.tag(enemy);
        }
    }

    /**
     * Sends the Arc on from {@code from}, off {@code current}, to the nearest enemy it may strike, if it has a jump
     * left; one that may revisit stays on {@code current} when no other is near.
     */
    private void jumpOn(Vec2 from, Optional<EnemyMob> current, ArcRun run) {
        if (run.jumpsLeft() <= 0) {
            return;
        }
        List<EnemyMob> near = InRangeTargetQuery.everyone(from, ArcSpec.REACH_CELLS * this.site.cellPixels())
                .matching(this.enemies).stream()
                .filter(enemy -> current.stream().noneMatch(off -> off == enemy) && enemy.validTarget()
                        && (run.spec().revisits() || !run.struck(enemy)))
                .toList();
        Optional<EnemyMob> next = new NearestSelector(from.x(), from.y()).selectFrom(near)
                .or(() -> current.filter(stay -> run.spec().revisits() && !stay.isDead()));
        next.ifPresent(to -> this.fight.hops.add(new PendingHop(new Hop(from, to, ShotFlight.lasting(this.clock.now(), HOP_TICKS)),
                run)));
    }

    /** One jump of an Arc lands as magic, unable to crit unless the Arc can, then the Arc jumps on. */
    private void landHop(PendingHop pending, SplashSpec spec) {
        Hop hop = pending.hop();
        EnemyMob target = hop.to();
        ArcRun run = pending.run();
        if (target.isDead()) {
            return;
        }
        TowerStats stats = run.stats();
        ArcSpec arc = run.spec();
        HitAdjustment adjustment = this.arming.adjustment(target, HitKind.ARC, 0f, stats);
        int amount = DamageUnits.ofPoints(arc.points() * adjustment.damageFactor());
        AttackProfile attack = adjustment.applyTo(stats.attack()).withCritChance(arc.critChance());
        attack = attack.withCritMultiplier(Math.max(attack.critMultiplier(), arc.critMultiplier()));
        Vec2 at = target.position();
        HitResult hit = this.hits.land(target, Damage.magic(amount), attack);
        run.spend(target);
        if (!hit.dodged()) {
            this.arming.report(target, HitKind.ARC, hit.critical(), target.isDead());
            if (hit.critical()) {
                this.abilityBars.earn(arc.critRefund());
            }
            this.fight.bolts.add(Bolt.jump(hop.from(), target, this.clock.now(), hit.critical()));
            if (arc.spell() && spec.spellsMark()) {
                this.leaveJolted(target);
            }
        }
        this.jumpOn(at, Optional.of(target), run);
    }

    /** Static discharges what it tagged once badly hurt; Soulbrand bursts what it tagged once killed. */
    private void settlePassive(SplashSpec spec) {
        if (this.fight.tags.isEmpty()) {
            return;
        }
        switch (spec.passive()) {
            case STATIC -> this.fight.tags.settleStatic(this::discharge);
            case SOULBRAND -> this.fight.tags.settleSoulbrand(this::burstSoul);
            case NONE -> this.fight.tags.clear();
        }
    }

    /** Static: this tower's stack discharges into the enemy alone, and a spark runs home with Sparks. */
    private void discharge(EnemyMob enemy) {
        this.hits.deal(enemy, StaticMechanic.discharge(), this.published.stats().attack().withoutCrits());
        this.sendHome(enemy, Passive.STATIC);
    }

    /** Soulbrand: this tower's stack bursts around where the enemy died, tagging nothing, and its soul flies home. */
    private void burstSoul(EnemyMob dead) {
        InRangeTargetQuery.around(dead, SoulbrandMechanic.BURST_CELLS * this.site.cellPixels())
                .matching(this.enemies).stream()
                .filter(enemy -> !enemy.isDead())
                .forEach(enemy -> this.hits.deal(enemy, SoulbrandMechanic.burst(), this.published.stats().attack().withoutCrits()));
        this.sendHome(dead, Passive.SOULBRAND);
    }

    private void sendHome(EnemyMob enemy, Passive passive) {
        Vec2 from = enemy.position();
        this.fight.wisps.add(new PendingWisp(new Wisp(from, passive, this.flightOver(from, this.center(), WISP_CELLS_PER_TICK)),
                PassivePayout.forMaxHealth(enemy.getMaxHealthPoints())));
    }

    /** Sends {@code hex} from {@code from} to {@code target}; it takes hold when it arrives. */
    private void sendCurse(Hex hex, Vec2 from, EnemyMob target, Dose dose) {
        Curse curse = new Curse(hex.kind(), from, target, this.flightOver(from, target.position(), CURSE_CELLS_PER_TICK));
        PendingCurse pending = PendingCurse.of(curse, hex, dose);
        this.fight.curses.add(hex.kind() == EffectKind.BLIGHT
                ? pending.withForkAt(Math.max(curse.flight().firedAt(), curse.flight().landsAt()
                        - (int) Math.ceil(HexSpec.CLOUD_FORK_CELLS / CURSE_CELLS_PER_TICK)))
                : pending);
    }

    /**
     * With Blight Cloud, a Blight curse that is {@code CLOUD_FORK_CELLS} short of its enemy forks: it picks the enemies
     * around its target that would leave soonest, and a curse of its own leaves the fork point for each, while it flies
     * on to its target.
     */
    private void forkClouds(SplashSpec spec) {
        if (!spec.hexes().cloud()) {
            return;
        }
        int now = this.clock.now();
        for (int i = 0; i < this.fight.curses.size(); i++) {
            PendingCurse pending = this.fight.curses.get(i);
            if (pending.forkAt() > now) {
                continue;
            }
            this.fight.curses.set(i, pending.unforking());
            EnemyMob target = pending.curse().target();
            if (target.isDead()) {
                continue;
            }
            ShotFlight flight = pending.curse().flight();
            double flown = Math.min(1d, (double) (now - flight.firedAt()) / Math.max(1, flight.landsAt() - flight.firedAt()));
            Vec2 from = pending.curse().from();
            Vec2 at = new Vec2(from.x() + (target.getX() - from.x()) * flown, from.y() + (target.getY() - from.y()) * flown);
            List<EnemyMob> around = new ArrayList<>(InRangeTargetQuery.around(target, HexSpec.CLOUD_CELLS * this.site.cellPixels())
                    .matching(this.enemies).stream()
                    .filter(enemy -> enemy != target && !enemy.isDead())
                    .toList());
            for (int taken = 0; taken < HexSpec.CLOUD_TARGETS; taken++) {
                Optional<EnemyMob> next = new SoonestOutSelector().selectFrom(around);
                next.ifPresent(enemy -> this.fight.curses.add(PendingCurse.of(new Curse(pending.curse().kind(), at, enemy,
                        this.flightOver(at, enemy.position(), CURSE_CELLS_PER_TICK)), pending.hex(), pending.dose())));
                next.ifPresent(around::remove);
            }
        }
    }

    /** A curse that arrives takes hold; one whose enemy died is lost. */
    private void landCurse(PendingCurse pending, SplashSpec spec) {
        EnemyMob target = pending.curse().target();
        if (target.isDead()) {
            return;
        }
        HexSpec hexes = spec.hexes();
        this.lay(pending, target, hexes);
    }

    private void lay(PendingCurse pending, EnemyMob target, HexSpec hexes) {
        Hex hex = pending.hex();
        int ticks = pending.dose().ticks();
        hex.lay(target, ticks, pending.dose().grownSlow(), new Laying());
        if (!target.hasEffect(hex.kind())) {
            return;
        }
        if (pending.dose().jumped()) {
            this.fight.hexKeeper.recordJump(target, hex.kind(), ticks, pending.dose().stored());
        } else {
            this.fight.hexKeeper.record(target, hex.kind(), ticks);
        }
        if (pending.dose().marks()) {
            this.hits.apply(target, sink -> Effect.vulnerable(1, ticks, sink));
        }
        if (hexes.choking()) {
            this.hits.apply(target, sink -> Effect.silenced(ticks, sink));
        }
    }

    /** What the fork has made it: the Stormcaller on Static, the Hexer on Soulbrand. */
    public Fork fork() {
        List<SplashMechanic> owned = this.mechanics.all();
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

    /** The side of the fork {@code node} belongs to: none for a node either side may buy. */
    public static Fork forkOf(UpgradeNode node) {
        List<UpgradeNode> path = SplashUpgrades.TREE.pathTo(node);
        if (path.contains(SplashUpgrades.STORMCALLER)) {
            return Fork.STORMCALLER;
        }
        return path.contains(SplashUpgrades.HEXER) ? Fork.HEXER : Fork.NONE;
    }

    @Override
    public String displayName() {
        return switch (this.fork()) {
            case NONE -> TowerFactory.Type.SPLASH.displayName();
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
        return this.fight.curses.stream().map(PendingCurse::curse).toList();
    }

    /** The souls and sparks flying home. */
    public List<Wisp> wispsInFlight() {
        return this.fight.wisps.stream().map(PendingWisp::wisp).toList();
    }

    /** The blasts that landed in the last few ticks. */
    public List<Blast> recentBlasts() {
        return List.copyOf(this.fight.blasts);
    }

    /** The bolts that struck in the last few ticks: the Arc's jumps and the casts. */
    public List<Bolt> recentBolts() {
        return List.copyOf(this.fight.bolts);
    }

    public float getCoolDownFraction() {
        return this.fight.clock.remaining();
    }

    /** Whether an ability it owns is full and waits for a target. */
    public boolean holdsAFullAbility() {
        // Asked of every Burst in every frame, so it reads the bars in place rather than listing their states.
        for (SplashMechanic mechanic : this.mechanics.all()) {
            if (mechanic.ability().filter(AbilityCharge::isReady).isPresent()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        return rows.byHit(DamageType.PHYSICAL, stats, parts);
    }

    @Override
    public Set<TowerStat> unlistedRows() {
        return Set.of();
    }

    @Override
    public SheetHeading heading() {
        return HEADING;
    }

    @Override
    public List<AppliedEffect> baseApplies() {
        return List.of();
    }

    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        return FightReadout.none();
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitSplashTower(tower, this);
    }

    /** What the abilities may make the tower do, on the enemies in range this tick. */
    private final class Casting implements CastActions {

        private final SplashSpec spec;
        private final List<EnemyMob> inReach;
        // Whether the ability casting is a spell while spells mark what they reach.
        private final boolean marks;

        private Casting(SplashSpec spec, List<EnemyMob> inReach, boolean marks) {
            this.spec = spec;
            this.inReach = inReach;
            this.marks = marks;
        }

        /** A spell's lightning struck {@code enemy} with {@code hit}: one that landed leaves it Vulnerable. */
        private void marked(EnemyMob enemy, HitResult hit) {
            if (this.marks && !hit.dodged()) {
                SplashTower.this.leaveJolted(enemy);
            }
        }

        @Override
        public boolean primeArc() {
            SplashTower.this.statuses.grant(TowerStatus.primedShot(TowerTerm.ARC, StatModifiers.none()));
            return true;
        }

        @Override
        public boolean shockwave(float points) {
            TowerStats stats = SplashTower.this.published.stats();
            Vec2 from = SplashTower.this.center();
            for (EnemyMob enemy : this.inReach) {
                this.marked(enemy, SplashTower.this.strike(enemy, from, DamageUnits.ofPoints(points), stats,
                        BoltKind.SHOCKWAVE));
            }
            return true;
        }

        @Override
        public boolean thunderstrike(float points, float dazeSeconds) {
            return THUNDERSTRIKE_AIM.selectFrom(this.inReach).map(enemy -> {
                TowerStats stats = SplashTower.this.published.stats();
                Vec2 above = new Vec2(enemy.getX(), enemy.getY() - THUNDERSTRIKE_HEIGHT_CELLS * SplashTower.this.site.cellPixels());
                this.marked(enemy, SplashTower.this.strike(enemy, above, DamageUnits.ofPoints(points), stats,
                        BoltKind.THUNDERSTRIKE));
                if (!enemy.isDead()) {
                    SplashTower.this.hits.apply(enemy,
                            sink -> Effect.dazed(Math.round(dazeSeconds * TickRate.TICKS_PER_SECOND), sink));
                }
                return true;
            }).orElse(false);
        }

        @Override
        public boolean hex(Hex hex) {
            List<EnemyMob> left = new ArrayList<>(this.inReach);
            List<EnemyMob> cursed = new ArrayList<>();
            for (int i = 0; i < this.spec.hexes().cursesPerCast(); i++) {
                Optional<EnemyMob> target = hex.target(left);
                if (target.isEmpty()) {
                    break;
                }
                cursed.add(target.get());
                left.remove(target.get());
            }
            Vec2 from = SplashTower.this.center();
            int ticks = Math.round(hex.seconds() * TickRate.TICKS_PER_SECOND);
            cursed.forEach(target -> SplashTower.this.sendCurse(hex, from, target, Dose.cast(ticks, this.marks)));
            return !cursed.isEmpty();
        }
    }

    /** A cast's bolt: magic that never crits, and tags nothing. */
    private HitResult strike(EnemyMob enemy, Vec2 from, int amount, TowerStats stats, BoltKind kind) {
        HitResult hit = this.hits.land(enemy, Damage.magic(amount), stats.attack().withoutCrits());
        if (!hit.dodged()) {
            this.arming.report(enemy, HitKind.ARC, false, enemy.isDead());
        }
        Bolt bolt = Bolt.cast(from, enemy, this.clock.now(), kind);
        this.fight.bolts.add(hit.dodged() ? bolt.missed() : bolt);
        return hit;
    }

    /** A spell's lightning leaves {@code enemy} Vulnerable for a while. */
    private void leaveJolted(EnemyMob enemy) {
        this.hits.apply(enemy, sink -> Effect.vulnerable(1,
                Math.round(SpellMarkMechanic.JOLT_SECONDS * TickRate.TICKS_PER_SECOND), sink));
    }

    // A hex starts only from a cast that costs Souls, so one jumping on is still a spell's.
    private boolean hexesMark() {
        return this.spec(this.mechanics.all()).spellsMark();
    }

    /** What a hex puts on an enemy as it lands. */
    private final class Laying implements HexHand {

        @Override
        public void curse(EnemyMob target, EffectKind kind, int ticks) {
            SplashTower.this.hits.apply(target, sink -> Effect.hex(kind, ticks, sink));
        }

        @Override
        public void blight(EnemyMob target, int ticks, float slowPerTick, float start) {
            float held = target.activeEffect(EffectKind.BLIGHT).map(Effect::grownSlow).orElse(0f);
            SplashTower.this.hits.apply(target, sink -> Effect.blight(ticks, slowPerTick, start, held, sink));
        }

        @Override
        public void poison(EnemyMob target, float points) {
            Damage fuel = Damage.magic(DamageUnits.ofPoints(points));
            SplashTower.this.hits.apply(target, sink -> Effect.poison(fuel, sink));
        }
    }

    /** What its hexes may make it do as they pay out. */
    private final class Hexing implements HexCaster {

        @Override
        public void dealShadowHit(EnemyMob target, Damage damage) {
            SplashTower.this.hits.land(target, damage, SplashTower.this.published.stats().attack().withoutCrits().asShadow());
        }

        @Override
        public float distance(float cells) {
            return cells * SplashTower.this.site.cellPixels();
        }

        @Override
        public EnemyRegistry enemies() {
            return SplashTower.this.enemies;
        }

        @Override
        public void jump(HexJump jump) {
            SplashUpgrades.HEXES.stream().filter(hex -> hex.kind() == jump.hex().kind()).findFirst().ifPresent(hex ->
                    SplashTower.this.sendCurse(hex, jump.from(), jump.to(), Dose.jumped(jump.hex().castTicks(),
                            jump.grownSlow(), jump.hex().stored(), SplashTower.this.hexesMark())));
        }
    }

    /** One Arc on its way: what it was thrown with, how many jumps it has left and whom it has hit. */
    private static final class ArcRun {

        private final TowerStats stats;
        private final ArcSpec spec;
        /** Membership only: who the Arc has hit. */
        private final Set<EnemyMob> struck = Collections.newSetFromMap(new IdentityHashMap<>());
        private int jumpsLeft;

        private ArcRun(TowerStats stats, ArcSpec spec) {
            this.stats = stats;
            this.spec = spec;
            this.jumpsLeft = spec.jumps();
        }

        TowerStats stats() {
            return this.stats;
        }

        ArcSpec spec() {
            return this.spec;
        }

        int jumpsLeft() {
            return this.jumpsLeft;
        }

        boolean struck(EnemyMob enemy) {
            return this.struck.contains(enemy);
        }

        void spend(EnemyMob hit) {
            this.struck.add(hit);
            this.jumpsLeft--;
        }
    }

    /** A jump of an Arc on its way, from where it is to the enemy it strikes. */
    private record Hop(Vec2 from, EnemyMob to, ShotFlight flight) {
    }

    private record PendingHop(Hop hop, ArcRun run) {
    }

    /** A curse on its way, and the tick it forks on, for a Blight that a cloud may fork. */
    private record PendingCurse(Curse curse, Hex hex, Dose dose, int forkAt) {

        static final int NEVER = Integer.MAX_VALUE;

        static PendingCurse of(Curse curse, Hex hex, Dose dose) {
            return new PendingCurse(curse, hex, dose, NEVER);
        }

        PendingCurse withForkAt(int tick) {
            return new PendingCurse(this.curse, this.hex, this.dose, tick);
        }

        PendingCurse unforking() {
            return this.withForkAt(NEVER);
        }
    }

    /**
     * How long a hex lasts as cast, the slow it starts from, for one that jumped on from a dead carrier the damage it
     * recorded there, and whether it leaves its carrier Vulnerable while it lasts.
     */
    private record Dose(int ticks, float grownSlow, boolean jumped, long stored, boolean marks) {

        static Dose cast(int ticks, boolean marks) {
            return new Dose(ticks, 0f, false, 0, marks);
        }

        static Dose jumped(int ticks, float grownSlow, long stored, boolean marks) {
            return new Dose(ticks, grownSlow, true, stored, marks);
        }
    }

    private record PendingWisp(Wisp wisp, AbilityUnits pays) {
    }

    private record ForkedBy(List<SplashMechanic> mechanics, Fork fork) {
    }

    /** What the fork has made the Burst. */
    public enum Fork {
        NONE,
        STORMCALLER,
        HEXER
    }

    /** What a fight changes, as {@link #ready} builds it; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class SplashFight {
        private final FireClock clock = new FireClock(COOLDOWN_MAX);
        private final TagLedger tags = new TagLedger();
        private final HexKeeper hexKeeper;
        private final List<Stone> stones = new ArrayList<>();
        private final List<PendingHop> hops = new ArrayList<>();
        private final List<PendingCurse> curses = new ArrayList<>();
        private final List<PendingWisp> wisps = new ArrayList<>();
        private final List<Blast> blasts = new ArrayList<>();
        private final List<Bolt> bolts = new ArrayList<>();

        private SplashFight(HexCaster caster) {
            this.hexKeeper = new HexKeeper(caster);
        }

        /** A fight whose hexes pay out to {@code caster}. */
        static SplashFight ready(HexCaster caster) {
            return new SplashFight(caster);
        }
    }
}
