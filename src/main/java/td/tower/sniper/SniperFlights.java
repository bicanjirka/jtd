package td.tower.sniper;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.Effect;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HitResult;
import td.tower.Arrivals;
import td.tower.ShotArming;
import td.tower.ShotFlight;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStats;
import td.tower.TurnClock;
import td.tower.proc.HitKind;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.upgrade.OwnedMechanics;
import td.util.RandomSource;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What the Sniper has in flight: its bullets and ricochet hops, each landed as it arrives, settled by the owned
 * mechanics, reported, and reacted to through {@link ShotActions}. What is in flight is fight state, which
 * {@link #endFight()} replaces whole; the last shot that landed is kept past it for the look.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SniperFlights {

    /** More damage than any enemy has health, so that no reduction leaves an executed enemy alive. */
    private static final int EXECUTION_DAMAGE = 1_000_000_000;
    /** How far a bullet flies in a tick, in cells: fast, yet its travel is seen. */
    private static final float BULLET_CELLS_PER_TICK = 2f;
    private static final int MIN_FLIGHT_TICKS = 2;

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final RandomSource random;
    private final ShotArming arming;
    private final TowerHits hits;
    private final OwnedMechanics<SniperMechanic> mechanics;
    private InFlight inFlight = new InFlight();
    // The last shot as it landed, kept past a wave's end for the look.
    private Optional<ShotTrace> lastShot = Optional.empty();

    SniperFlights(TowerSite site, TurnClock clock, EnemyRegistry enemies, RandomSource random, ShotArming arming,
                  TowerHits hits, OwnedMechanics<SniperMechanic> mechanics) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.random = random;
        this.arming = arming;
        this.hits = hits;
        this.mechanics = mechanics;
    }

    /** Sends {@code shot}, the start of {@code chain}, from the tower at {@code target} with the {@code stats} it was fired with. */
    void send(SniperShot shot, TowerStats stats, EnemyMob target, ShotChain chain) {
        this.inFlight.bullets.add(new Fired(new Bullet(shot, stats, target,
                this.flightFrom(this.site.centerX(), this.site.centerY(), target)), chain));
    }

    /** A flight from {@code x, y} to {@code target}, starting now. */
    private ShotFlight flightFrom(double x, double y, EnemyMob target) {
        return ShotFlight.across(this.clock.now(), Math.hypot(target.getX() - x, target.getY() - y),
                BULLET_CELLS_PER_TICK * this.site.cellPixels(), MIN_FLIGHT_TICKS);
    }

    /** Lands every hop and every bullet whose flight ends now. */
    void landArrived() {
        Arrivals.takeDue(this.inFlight.hops, hopping -> hopping.hop().bullet().landsAt(), this.clock.now())
                .forEach(hopping -> this.land(hopping.hop().bullet(), hopping.chain()));
        Arrivals.takeDue(this.inFlight.bullets, fired -> fired.bullet().landsAt(), this.clock.now())
                .forEach(fired -> this.lastShot = Optional.of(this.land(fired.bullet(), fired.chain())));
    }

    /**
     * A bullet or a hop arrives with the stats it was fired with: it hits its target, or is lost when the target is
     * gone; then what landed is settled and reacted to. Tells how it went, for drawing its trace.
     */
    private ShotTrace land(Bullet bullet, ShotChain chain) {
        EnemyMob target = bullet.target();
        if (target.isDead()) {
            return this.traceOf(bullet, false);
        }
        HitResult hit = this.strike(bullet);
        if (hit.dodged()) {
            return this.traceOf(bullet, false);
        }
        boolean critical = this.settle(new ShotResult(target, hit.critical(), target.isDead()),
                new Actions(bullet, hit, chain.landedOn(target)), this.mechanics.all());
        return this.traceOf(bullet, critical);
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
        this.arming.report(result.target(), HitKind.DIRECT, result.critical(), result.killed());
        for (SniperMechanic mechanic : owned) {
            mechanic.react(result, actions);
        }
        return result.critical();
    }

    private ShotTrace traceOf(Bullet bullet, boolean critical) {
        return new ShotTrace(bullet.target().position(), critical, bullet.shot(), this.clock.now());
    }

    /** The bullet's hit on its target, with the stats it was fired with. */
    private HitResult strike(Bullet bullet) {
        SniperShot shot = bullet.shot().aimed();
        return this.hits.land(bullet.target(), Damage.of(shot.type(), shot.amountOn(bullet.stats().damage())),
                shot.attack());
    }

    /** The last shot that arrived, for drawing its trace; empty before the first. */
    Optional<ShotTrace> lastShot() {
        return this.lastShot;
    }

    /** The last enemy an execution killed, for drawing its moment; empty before the first. */
    Optional<Execution> lastExecution() {
        return this.inFlight.lastExecution;
    }

    /** The bullets on their way, oldest first. */
    List<Bullet> bullets() {
        return this.inFlight.bullets.stream().map(Fired::bullet).toList();
    }

    /** The ricochets on their way, oldest first. */
    List<Hop> hops() {
        return this.inFlight.hops.stream().map(Hopping::hop).toList();
    }

    /** A wave's end: nothing in flight and no execution to draw. */
    void endFight() {
        this.inFlight = new InFlight();
    }

    /** A bullet on its way, with the shot it starts. */
    private record Fired(Bullet bullet, ShotChain chain) {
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
            AttackProfile finisher = AttackProfile.none().pastArmorAndPlating().asPeriodic();
            SniperFlights.this.hits.deal(target, Damage.physical(EXECUTION_DAMAGE), finisher);
            if (target.isDead()) {
                SniperFlights.this.inFlight.lastExecution = Optional.of(new Execution(target.position(),
                        SniperFlights.this.clock.now(), target));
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
        public void ricochet(EnemyMob from, float reachCells, int maxHops) {
            float reach = reachCells * SniperFlights.this.site.cellPixels();
            List<EnemyMob> others = this.chain.hopTargets(InRangeTargetQuery.visible(from.position(), reach)
                    .matching(SniperFlights.this.enemies), maxHops);
            if (others.isEmpty()) {
                return;
            }
            EnemyMob next = others.get(SniperFlights.this.random.nextIndex(others.size()));
            SniperShot hop = this.chain.shapedFor(next, SniperFlights.this.mechanics.all()).asRounds(List.of());
            SniperFlights.this.inFlight.hops.add(new Hopping(new Hop(from.position(), new Bullet(hop,
                    this.landed.stats(), next, SniperFlights.this.flightFrom(from.getX(), from.getY(), next)),
                    this.chain.unshaped().rounds()), this.chain));
        }
    }

    /** What is in flight, and the last execution; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class InFlight {
        private final List<Fired> bullets = new ArrayList<>();
        private final List<Hopping> hops = new ArrayList<>();
        private Optional<Execution> lastExecution = Optional.empty();
    }
}
