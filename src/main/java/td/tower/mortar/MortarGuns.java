package td.tower.mortar;

import td.enemy.EnemyMob;
import td.path.Vec2;
import td.projectile.CannonballProjectile;
import td.projectile.ProjectileRoster;
import td.projectile.ShellLaunch;
import td.tower.FireClock;
import td.tower.MomentMemory;
import td.tower.ShotArming;
import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.TurnClock;
import td.tower.TurretAim;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * How a Mortar fires: it turns to its target, loads the front shells of its magazine and lobs them, a volley's one after
 * another, and answers a Flare that landed with the shells it calls onto it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MortarGuns {

    /** A rate below this counts as it, so a stalled tower's reload is long rather than endless. */
    private static final double MINIMUM_RATE = 1e-3;
    private static final double MAX_TURN_RADIANS_PER_TICK = 0.3;

    private final TowerSite site;
    private final TurnClock clock;
    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final ProjectileRoster projectiles;
    private final TurretAim turretAim;
    private final MortarShells shells;
    private final MortarMagazine magazine;
    private final MortarAim aim;
    private final MortarImpact impact;
    private final int cooldown;
    private GunsFight fight;
    private OptionalInt firedAt = OptionalInt.empty();
    private int firedFrom;

    /** @param cooldown the ticks a reload takes at the base rate */
    MortarGuns(TowerSite site, TurnClock clock, TowerStatPublisher published, ShotArming arming,
               ProjectileRoster projectiles, MortarShells shells, MortarMagazine magazine, MortarAim aim,
               MortarImpact impact, int cooldown) {
        this.site = site;
        this.clock = clock;
        this.published = published;
        this.arming = arming;
        this.projectiles = projectiles;
        this.turretAim = new TurretAim(MAX_TURN_RADIANS_PER_TICK, site.restHeading());
        this.shells = shells;
        this.magazine = magazine;
        this.aim = aim;
        this.impact = impact;
        this.cooldown = cooldown;
        this.fight = new GunsFight(cooldown);
    }

    /** Its turn as {@code spec} makes it: what was called, the target, the volley's shells due, a firing when ready. */
    void act(MortarSpec spec) {
        this.callFire(spec);
        boolean ready = this.fight.clock.isReady() && this.fight.volleyLeft.isEmpty();
        Optional<EnemyMob> found = ready || this.livingTarget().isEmpty() ? this.aim.findTarget(spec) : Optional.empty();
        this.fight.target = found.or(() -> this.fight.target);
        this.site.turn(this.turretAim, this.fight.target);
        this.fireVolleyLeft(spec);
        this.fireCalledLeft();
        if (ready) {
            found.filter(target -> this.site.faces(this.turretAim, target)).ifPresent(target -> {
                this.load(target, spec);
                this.fight.clock.spend(this.fight.reloadPeriods);
            });
        }
        this.fight.clock.advance(this.published.stats().attackRate());
    }

    void endFight() {
        this.fight = new GunsFight(this.cooldown);
    }

    void rest() {
        this.turretAim.rest();
    }

    /**
     * Takes the front shells off the magazine, as many as a firing loads, and fires the first at {@code target}; a
     * volley's others wait their turn, laid along the path behind it with Carpet Bombing, Normals sneaked between.
     */
    private void load(EnemyMob target, MortarSpec spec) {
        VolleySpec volley = spec.volley();
        List<HeldShell> held = this.magazine.magazine().held();
        List<HeldShell> front = held.subList(0, Math.min(volley.shells(), held.size()));
        this.fight.reloadPeriods = this.magazine.take(front, spec, this.published.stats());
        List<HeldShell> loaded = volley.sequence(front).stream()
                .map(shell -> MortarShells.asFired(shell.shell(), spec)).toList();
        List<Optional<Vec2>> laid = this.aim.laidAlongThePath(target, volley, loaded.size());
        HeldShell first = loaded.getFirst();
        this.fireAt(first, laid.getFirst().orElseGet(() -> this.aim.aimPoint(target, spec, first.kind())), 0);
        for (int i = 1; i < loaded.size(); i++) {
            this.fight.volleyLeft.add(new VolleyShell(loaded.get(i), volley.barrelOf(i), laid.get(i),
                    this.clock.now() + i * volley.gapTicks()));
        }
    }

    private Optional<EnemyMob> livingTarget() {
        return this.fight.target.filter(EnemyMob::validTarget);
    }

    /**
     * Fires the volley's shells whose turn has come: a Barrage's at its target, or at a new one once that one is gone and
     * the barrel has turned to it.
     */
    private void fireVolleyLeft(MortarSpec spec) {
        while (!this.fight.volleyLeft.isEmpty() && this.fight.volleyLeft.getFirst().firesAt() <= this.clock.now()) {
            VolleyShell next = this.fight.volleyLeft.getFirst();
            if (next.laidAt().isEmpty()) {
                this.fight.target = this.livingTarget().or(() -> this.aim.findTarget(spec));
                if (this.fight.target.filter(enemy -> !this.site.faces(this.turretAim, enemy)).isPresent()) {
                    return;
                }
            }
            this.fight.volleyLeft.removeFirst();
            next.laidAt().ifPresentOrElse(laid -> this.fireAt(next.shell(), laid, next.barrel()), () -> {
                this.fight.target.ifPresent(enemy -> this.fireAt(next.shell(), this.aim.aimPoint(enemy, spec, next.shell().kind()),
                        next.barrel()));
            });
        }
    }

    /**
     * Answers each Flare that landed since its last turn, never from inside the landing: the front shells of the
     * magazine, called onto the flare one after another, at no reload.
     */
    private void callFire(MortarSpec spec) {
        for (MortarImpact.FlareCall flare : this.impact.takeCalls()) {
            int gap = spec.landing().callGapTicks();
            int first = this.fight.calledLeft.isEmpty() ? this.clock.now()
                    : Math.max(this.clock.now(), this.fight.calledLeft.getLast().firesAt() + gap);
            List<HeldShell> called = this.magazine.call(spec.landing().calledShells(), spec);
            for (int i = 0; i < called.size(); i++) {
                this.fight.calledLeft.add(new CalledShell(MortarShells.asFired(called.get(i), spec), flare, first + i * gap));
            }
        }
    }

    /** Fires the called shells whose turn has come, each where its flare lies. */
    private void fireCalledLeft() {
        while (!this.fight.calledLeft.isEmpty() && this.fight.calledLeft.getFirst().firesAt() <= this.clock.now()) {
            CalledShell next = this.fight.calledLeft.removeFirst();
            this.launch(FiredShell.called(next.shell(), this.arming.beginShot(), next.flare().answer()), next.flare().at(), 0);
        }
    }

    /** Fires {@code held} out of {@code barrel} at {@code aim}, at its own aim. */
    private void fireAt(HeldShell held, Vec2 aim, int barrel) {
        this.launch(FiredShell.aimed(held, this.arming.beginShot()), aim, barrel);
    }

    /** Sends {@code shell} off to {@code aim}; a Normal that carries a payload shows it. */
    private void launch(FiredShell shell, Vec2 aim, int barrel) {
        this.firedAt = OptionalInt.of(this.clock.now());
        this.firedFrom = barrel;
        this.projectiles.add(new CannonballProjectile(this.site.centerX(), this.site.centerY(), aim.x(), aim.y(),
                this.shells.flight(shell), shell.kind().look(), shell.carried().map(ShellKind::look),
                ShellLaunch.barrel(barrel), (x, y, gameTime) -> this.impact.land(x, y, shell, gameTime)));
    }

    /** How much of the reload under way is still to run, however long: 1 as a shell leaves, 0 once the next is ready. */
    float coolDownFraction() {
        return this.fight.clock.remaining(this.fight.reloadPeriods);
    }

    /**
     * The shells of a volley under way that are still to leave, the next one of each barrel, the barrel that fires first
     * in front; empty between volleys.
     */
    List<ShellKind> stillInTheBarrels() {
        Map<Integer, ShellKind> next = new LinkedHashMap<>();
        this.fight.volleyLeft.forEach(shell -> next.putIfAbsent(shell.barrel(), shell.shell().kind()));
        return List.copyOf(next.values());
    }

    /** Which of its barrels its last shell left, counted in the order they fire. */
    int firedFrom() {
        return this.firedFrom;
    }

    /** The ticks since its last shell left, a volley's included, while they are within {@code window}. */
    OptionalInt ticksSinceFired(int gameTime, int window) {
        return MomentMemory.ticksSince(this.firedAt, gameTime, window);
    }

    /** How many ticks the reload under way takes at its rate now: the cooldown fraction falls by one over that many. */
    double reloadTicks() {
        return this.fight.clock.period() * this.fight.reloadPeriods / Math.max(MINIMUM_RATE, this.published.stats().attackRate());
    }

    TurretAim turretAim() {
        return this.turretAim;
    }

    /** A shell of a volley still to fire: the shell, the barrel it is in, where it is laid, the tick it fires. */
    private record VolleyShell(HeldShell shell, int barrel, Optional<Vec2> laidAt, int firesAt) {
    }

    /** A shell called onto a flare, still to fire: the shell, the call, the tick it fires. */
    private record CalledShell(HeldShell shell, MortarImpact.FlareCall flare, int firesAt) {
    }

    /** What a fight changes; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class GunsFight {
        private final List<VolleyShell> volleyLeft = new ArrayList<>();
        /** Shells called onto a flare, still to fire, in the order they fire. */
        private final List<CalledShell> calledLeft = new ArrayList<>();
        private final FireClock clock;
        /** How many periods the reload under way takes: the volley's factor times the load time of what it loads. */
        private double reloadPeriods = 1.0;
        private Optional<EnemyMob> target = Optional.empty();

        GunsFight(int cooldown) {
            this.clock = new FireClock(cooldown);
        }
    }
}
