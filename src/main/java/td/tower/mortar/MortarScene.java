package td.tower.mortar;

import td.tower.CastMark;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TurretAim;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * What a frame, the pane and the save read of a Mortar: its magazine, its barrels and reload, and the blasts it set
 * off lately. Answers marked "any thread" may be read off the game loop.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MortarScene {

    private final TowerStatPublisher published;
    private final OwnedMechanics<MortarMechanic> mechanics;
    private final MortarMagazine magazine;
    private final MortarProfiles profiles;
    private final MortarGuns guns;
    private final MortarImpact impact;
    private final AirStrike strike;

    MortarScene(TowerStatPublisher published, OwnedMechanics<MortarMechanic> mechanics, MortarMagazine magazine,
                MortarProfiles profiles, MortarGuns guns, MortarImpact impact, AirStrike strike) {
        this.published = published;
        this.mechanics = mechanics;
        this.magazine = magazine;
        this.profiles = profiles;
        this.guns = guns;
        this.impact = impact;
        this.strike = strike;
    }

    /** Whether a range upgrade carries it past its base range, which a longer barrel shows. */
    public boolean reachesPastItsBase() {
        return this.published.reachesPastItsBase();
    }

    /** The shells it has ready, front first. Any thread. */
    public Magazine magazine() {
        return this.magazine.magazine();
    }

    /** How many front shells one firing loads: one, or a volley's. Any thread. */
    public int loadingCount() {
        return this.magazine.loadingCount();
    }

    /** Whether the shells one firing loads are laid along the path rather than at one target. Any thread. */
    public boolean laysAlongPath() {
        return this.magazine.laysAlongPath();
    }

    /** Whether a Nuke is among the shells its next firing loads. Any thread. */
    public boolean nukeLoaded() {
        return this.magazine().front(this.loadingCount()).contains(ShellKind.NUKE);
    }

    /** Whether it loads a Normal faster than a bare Mortar does. */
    public boolean quickLoads() {
        return this.published.stats().value(TowerStat.NORMAL_LOAD) < MortarTower.BASE.value(TowerStat.NORMAL_LOAD);
    }

    /** Every kind of shell it can load, in the kinds' order: each kind it draws, and the Nuke while Heavies fuse. */
    public List<ShellKind> loadableKinds() {
        return this.magazine.loadableKinds(this.mechanics.all());
    }

    /** What share of the shells it fires are each kind, over a long run of draws; worked out again only as it changes. */
    public Map<ShellKind, Float> shellChances() {
        return this.magazine.chances();
    }

    /** Its magazine as the pane shows it. */
    public MagazineView magazineView() {
        return this.profiles.view();
    }

    /** What each kind it can load does as it would fire it now; worked out again only as its stats or nodes change. */
    public List<ShellProfile> shellProfiles() {
        return this.profiles.profiles();
    }

    /** How much of the reload under way is still to run, however long: 1 as a shell leaves, 0 once the next is ready. */
    public float getCoolDownFraction() {
        return this.guns.coolDownFraction();
    }

    /**
     * The shells of a volley under way that are still to leave, the next one of each barrel, the barrel that fires first
     * in front; empty between volleys. Only on the game loop.
     */
    public List<ShellKind> stillInTheBarrels() {
        return this.guns.stillInTheBarrels();
    }

    /** Which of its barrels its last shell left, counted in the order they fire. Only on the game loop. */
    public int firedFrom() {
        return this.guns.firedFrom();
    }

    /** The ticks since its last shell left, a volley's included, while they are within {@code window}. */
    public OptionalInt ticksSinceFired(int gameTime, int window) {
        return this.guns.ticksSinceFired(gameTime, window);
    }

    /** How many ticks the reload under way takes at its rate now: the cooldown fraction falls by one over that many. */
    public double reloadTicks() {
        return this.guns.reloadTicks();
    }

    public TurretAim getTurretAim() {
        return this.guns.turretAim();
    }

    /** Blasts that went off in the last few ticks, for the detonation the board draws. */
    public List<BlastMark> getBlastMarks() {
        return this.impact.blastMarks();
    }

    /** Its Air Strike's plane, while one is in the air. */
    public Optional<PlaneMark> plane() {
        return this.strike.mark();
    }

    /**
     * Its last Air Strike, where the plane came in, while it was called within {@code window} ticks of {@code gameTime},
     * the plane in the air or not.
     */
    public Optional<CastMark> lastStrike(int gameTime, int window) {
        return this.strike.lastCalled(gameTime, window);
    }
}
