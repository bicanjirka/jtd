package td.tower.sniper;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.effect.Effect;
import td.enemy.CastClaim;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HitResult;
import td.path.Vec2;
import td.tower.AbilityBars;
import td.tower.Arrivals;
import td.tower.MomentMemory;
import td.tower.ShotArming;
import td.tower.ShotFlight;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStats;
import td.tower.TurnClock;
import td.tower.ability.AbilityUnits;
import td.tower.proc.HitKind;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.upgrade.OwnedMechanics;
import td.util.RandomSource;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;

/**
 * What the Sniper has in flight: its bullets and ricochet hops, each landed as it arrives, settled by the owned
 * mechanics, reported, and reacted to through {@link ShotActions}. What is in flight is fight state, which
 * {@link #endFight()} replaces whole; the shots that just landed are kept past it for the look.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class SniperFlights {

    /** How far a bullet flies in a tick, in cells: fast, yet its travel is seen. */
    private static final float BULLET_CELLS_PER_TICK = 2f;
    private static final int MIN_FLIGHT_TICKS = 2;
    /** What each hit that lands puts into the bar of every ability the Sniper owns. */
    private static final AbilityUnits HIT_UNITS = AbilityUnits.of(0.2f);
    /** How many hits that land earn one unit of the bar, as the texts say it. */
    public static final int HITS_PER_UNIT = Math.toIntExact(AbilityUnits.whole(1).parts() / HIT_UNITS.parts());

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final RandomSource random;
    private final ShotArming arming;
    private final TowerHits hits;
    private final OwnedMechanics<SniperMechanic> mechanics;
    private final AbilityBars bars;
    private InFlight inFlight = new InFlight();
    // The shots that just landed, the newest last, kept past a wave's end for the look.
    private final List<ShotTrace> landed = new ArrayList<>();
    private final List<StruckLine> lines = new ArrayList<>();
    private final List<Execution> executions = new ArrayList<>();

    SniperFlights(TowerSite site, TurnClock clock, EnemyRegistry enemies, RandomSource random, ShotArming arming,
                  TowerHits hits, OwnedMechanics<SniperMechanic> mechanics, AbilityBars bars) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.random = random;
        this.arming = arming;
        this.hits = hits;
        this.mechanics = mechanics;
        this.bars = bars;
    }

    /**
     * Sends the shot {@code chain} starts with from the tower at {@code target} with the {@code stats} it was fired
     * with, holding {@code claim} until it arrives.
     */
    void send(ShotChain chain, TowerStats stats, EnemyMob target, CastClaim claim) {
        this.inFlight.bullets.add(new Fired(new Bullet(chain.leg(), stats, target,
                this.flightFrom(this.site.centerX(), this.site.centerY(), target)), chain, claim));
    }

    /** A flight from {@code x, y} to {@code target}, starting now. */
    private ShotFlight flightFrom(double x, double y, EnemyMob target) {
        return ShotFlight.across(this.clock.now(), Math.hypot(target.getX() - x, target.getY() - y),
                BULLET_CELLS_PER_TICK * this.site.cellPixels(), MIN_FLIGHT_TICKS);
    }

    /** Lands every hop and every bullet whose flight ends now. */
    void landArrived() {
        this.landed.removeIf(trace -> MomentMemory.forgets(trace.landedAt(), this.clock.now()));
        this.lines.removeIf(line -> MomentMemory.forgets(line.tick(), this.clock.now()));
        this.executions.removeIf(execution -> MomentMemory.forgets(execution.tick(), this.clock.now()));
        Arrivals.takeDue(this.inFlight.hops, hopping -> hopping.hop().bullet().landsAt(), this.clock.now())
                .forEach(hopping -> this.landed.add(this.land(hopping.hop().bullet(), hopping.chain()).withHop(hopping.hop())));
        Arrivals.takeDue(this.inFlight.bullets, fired -> fired.bullet().landsAt(), this.clock.now())
                .forEach(fired -> {
                    this.landed.add(this.land(fired.bullet(), fired.chain()));
                    fired.claim().release();
                });
    }

    /** {@code bullet} arrives; tells what it was, how it struck and where, for drawing its trace. */
    private ShotTrace land(Bullet bullet, ShotChain chain) {
        ShotTrace.Strike strike = this.strikeOf(bullet, chain);
        return ShotTrace.of(bullet, bullet.target().position(), strike, this.clock.now());
    }

    /**
     * A bullet or a hop arrives with the stats it was fired with: it hits its target, or is lost when the target is
     * gone; then what landed earns the bars, unless a spell cast it, and is settled and reacted to. Tells how it went.
     */
    private ShotTrace.Strike strikeOf(Bullet bullet, ShotChain chain) {
        EnemyMob target = bullet.target();
        if (!target.validTarget()) {
            return ShotTrace.Strike.MISSED;
        }
        HitResult hit = this.strike(bullet);
        if (hit.dodged()) {
            return ShotTrace.Strike.MISSED;
        }
        if (!bullet.shot().cast()) {
            this.bars.earn(HIT_UNITS);
        }
        ShotResult landed = ShotResult.of(target, hit.critical(), target.isDead(), bullet.shot().rounds());
        boolean critical = this.settle(chain.isHopping() ? landed.asHop() : landed,
                new Actions(bullet, hit, chain.landedOn(target)), this.mechanics.all());
        return critical ? ShotTrace.Strike.CRIT : ShotTrace.Strike.HIT;
    }

    /**
     * A shot that landed: the mechanics decide what it counts as, the procs hear of it, then the mechanics react.
     * Tells whether it counted as a crit.
     */
    private boolean settle(ShotResult landed, ShotActions actions, List<SniperMechanic> owned) {
        ShotResult result = landed;
        for (SniperMechanic mechanic : owned) {
            result = mechanic.settle(result, actions);
        }
        this.arming.report(result.target(), HitKind.DIRECT, result.killed());
        for (SniperMechanic mechanic : owned) {
            mechanic.react(result, actions);
        }
        return result.critical();
    }

    /** The bullet's hit on its target, with the stats it was fired with. */
    private HitResult strike(Bullet bullet) {
        SniperShot shot = bullet.shot().aimed();
        return this.hits.land(bullet.target(), Damage.of(shot.type(), shot.amountOn(bullet.stats().damage())),
                shot.attack());
    }

    /** The shots and hops that arrived in the last moments, for drawing their traces, the newest last. */
    List<ShotTrace> recentShots() {
        return List.copyOf(this.landed);
    }

    /** The lines a shot struck along in the last moments, for drawing. */
    List<StruckLine> recentLines() {
        return List.copyOf(this.lines);
    }

    /** The enemies executed in the last moments, for drawing, the newest last. */
    List<Execution> recentExecutions() {
        return List.copyOf(this.executions);
    }

    /** The bullets on their way, oldest first. */
    List<Bullet> bullets() {
        return this.inFlight.bullets.isEmpty() ? List.of() : this.inFlight.bullets.stream().map(Fired::bullet).toList();
    }

    /** The ricochets on their way, oldest first. */
    List<Hop> hops() {
        return this.inFlight.hops.stream().map(Hopping::hop).toList();
    }

    /** A wave's end: nothing in flight and no execution to draw. */
    void endFight() {
        this.inFlight = new InFlight();
    }

    /** A bullet on its way, with the shot it starts and the cast it holds for itself to break. */
    private record Fired(Bullet bullet, ShotChain chain, CastClaim claim) {
    }

    /** A hop on its way, with the shot it belongs to. */
    private record Hopping(Hop hop, ShotChain chain) {
    }

    /** What the mechanics may make the tower do about the bullet or hop that just landed. */
    private final class Actions implements ShotActions {

        private final Bullet landed;
        private final HitResult hit;
        private final ShotChain chain;

        private Actions(Bullet landed, HitResult hit, ShotChain chain) {
            this.landed = landed;
            this.hit = hit;
            this.chain = chain;
        }

        @Override
        public boolean execute(EnemyMob target) {
            AttackProfile finisher = AttackProfile.none().asPeriodic();
            SniperFlights.this.hits.deal(target, Damage.lethal(DamageType.PHYSICAL), finisher);
            if (target.isDead()) {
                SniperFlights.this.executions.add(new Execution(target.position(), SniperFlights.this.clock.now(), target));
            }
            return target.isDead();
        }

        @Override
        public void bleed(EnemyMob target, float sharePerCell, int ticks) {
            int perCell = Math.round(this.hit.credited() * sharePerCell);
            AttackProfile bleed = this.landed.stats().attack().pastArmorAndPlating().asPeriodic();
            SniperFlights.this.hits.apply(target, _ -> Effect.bleeding(perCell, ticks,
                    bled -> SniperFlights.this.hits.deal(target, bled, bleed)));
        }

        @Override
        public void expose(EnemyMob target, int ticks) {
            SniperFlights.this.hits.apply(target, sink -> Effect.exposed(ticks, sink));
        }

        @Override
        public void ricochet(EnemyMob from, Ricochet ricochet) {
            // A spell's shot is whole in itself: what it deals beyond its target is the spell's own rule.
            if (this.landed.shot().cast()) {
                return;
            }
            float reach = ricochet.reachCells() * SniperFlights.this.site.cellPixels();
            List<EnemyMob> others = this.chain.hopTargets(InRangeTargetQuery.visible(from.position(), reach)
                    .matching(SniperFlights.this.enemies), ricochet.mostHops());
            if (others.isEmpty()) {
                return;
            }
            EnemyMob next = others.get(SniperFlights.this.random.nextIndex(others.size()));
            ShotChain hopped = this.chain.hoppedOn(ricochet.share());
            SniperFlights.this.inFlight.hops.add(new Hopping(new Hop(from.position(), from, new Bullet(hopped.leg(),
                    this.landed.stats(), next, SniperFlights.this.flightFrom(from.getX(), from.getY(), next))), hopped));
        }

        @Override
        public void strikeAlong(float share, float widthCells) {
            SniperShot shot = this.landed.shot();
            EnemyMob target = this.landed.target();
            Damage damage = Damage.of(shot.type(), Math.round(shot.amountOn(this.landed.stats().damage()) * share));
            AttackProfile attack = shot.attack().withoutCrits();
            TowerSite site = SniperFlights.this.site;
            LineReach line = new LineReach(new Vec2(site.centerX(), site.centerY()), target.position(),
                    widthCells * site.cellPixels());
            SniperFlights.this.lines.add(new StruckLine(line.from(), line.to(), line.width(), SniperFlights.this.clock.now()));
            List<SniperMechanic> owned = SniperFlights.this.mechanics.all();
            for (EnemyMob other : line.matching(SniperFlights.this.enemies)) {
                if (other != target && !SniperFlights.this.hits.land(other, damage, attack).dodged()) {
                    SniperFlights.this.settle(ShotResult.inPassing(other, other.isDead()), this, owned);
                }
            }
        }
    }

    /** What is in flight; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class InFlight {
        private final List<Fired> bullets = new ArrayList<>();
        private final List<Hopping> hops = new ArrayList<>();
    }
}
