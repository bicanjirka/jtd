package td.tower.mortar;

import td.damage.DamageUnits;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Path;
import td.path.Vec2;
import td.projectile.CannonballProjectile;
import td.projectile.ProjectileRoster;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.BuffEmitter;
import td.tower.FireClock;
import td.tower.MomentMemory;
import td.tower.NodeWords;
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
import td.tower.TowerVisitor;
import td.tower.TurnClock;
import td.tower.TurretAim;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.util.RandomSource;
import td.util.ThreadConfined;
import td.zone.ZoneRoster;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;


/**
 * The area cannon: it lobs a slow, unguided shell at the visible enemy furthest along the path, beyond its minimum
 * range, and the shell bursts where it lands, at full damage in its core and less at its edge, hidden enemies
 * included. It fires the shells of its magazine in order, each kind drawn by lot as it joins
 * the back: Normals, Heavies, and the kinds its nodes add.
 * <p>
 * What each owned node does lives in its data or in a {@link MortarMechanic}: the tower reads one spec from them
 * whenever it draws, fires or lands a shell.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MortarTower implements TowerKind {

    public static final int PRICE = 30;
    public static final float DAMAGE_POINTS = 13f;
    public static final float RANGE = 4.5f;
    public static final float CORE_CELLS = 1f;
    public static final float EDGE_CELLS = 1.75f;
    /** Cells a second: slow enough to watch a shell fly and for a fast enemy to dodge it. */
    public static final float SHELL_SPEED = 4f;

    private static final float MINIMUM_RANGE_CELLS = 1.5f;
    /** What a Heavy shell deals past the Mortar's damage, in points. */
    private static final float HEAVY_POINTS = 16f;
    /** A rate below this counts as it, so a stalled tower's reload is long rather than endless. */
    private static final double MINIMUM_RATE = 1e-3;
    /** A shot every 3.5 s. */
    private static final int COOLDOWN_MAX = 69;
    private static final double MAX_TURN_RADIANS_PER_TICK = 0.3;

    public static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, COOLDOWN_MAX)
            .with(TowerStat.AREA_RADIUS, CORE_CELLS).with(TowerStat.BLAST_EDGE, EDGE_CELLS)
            .with(TowerStat.PROJECTILE_SPEED, SHELL_SPEED).with(TowerStat.PROJECTILE_SIZE, 1f)
            .with(TowerStat.MINIMUM_RANGE, MINIMUM_RANGE_CELLS).with(TowerStat.HEAVY_DAMAGE, DamageUnits.ofPoints(HEAVY_POINTS))
            .with(TowerStat.NORMAL_DAMAGE, 0f).with(TowerStat.HEAVY_BLAST, 0f)
            .with(TowerStat.NORMAL_LOAD, 1f).with(TowerStat.CHAIN_LOAD, 1f).with(TowerStat.PAYLOAD_LOAD, 1f).with(TowerStat.HEAVY_LOAD, 1f)
            .with(TowerStat.NUKE_LOAD, 1f);

    private final TowerSite site;
    private final TurnClock clock;
    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final ProjectileRoster projectiles;
    private final TurretAim turretAim;
    private final UpgradeTree tree;
    private final OwnedMechanics<MortarMechanic> mechanics;
    private final MortarRules rules;
    private final MortarShells shells;
    private final MortarMagazine magazine;
    private final MortarAim aim;
    private final MortarImpact impact;
    private final MortarProfiles profiles;
    private final MortarSheet sheet;
    private MortarFight fight = MortarFight.ready();
    private OptionalInt firedAt = OptionalInt.empty();
    private int firedFrom;

    MortarTower(TowerSite site, TurnClock clock, TowerStatPublisher published, ShotArming arming, TowerHits hits,
                EnemyRegistry enemies, RandomSource random, ProjectileRoster projectiles, ZoneRoster zones,
                Supplier<List<Path>> paths, UpgradeTree tree, OwnedMechanics<MortarMechanic> mechanics) {
        this.mechanics = mechanics;
        this.tree = tree;
        this.site = site;
        this.clock = clock;
        this.published = published;
        this.arming = arming;
        this.projectiles = projectiles;
        this.turretAim = new TurretAim(MAX_TURN_RADIANS_PER_TICK, site.restHeading());
        this.rules = new MortarRules(site, published, this.mechanics);
        this.shells = new MortarShells(site);
        this.magazine = new MortarMagazine(this.rules, random);
        this.aim = new MortarAim(site, published, enemies, paths);
        this.impact = new MortarImpact(enemies, arming, hits, zones, this.shells, this.rules);
        this.profiles = new MortarProfiles(site, published, this.mechanics, this.rules, this.magazine, this.shells);
        this.sheet = new MortarSheet(COOLDOWN_MAX, published, this.rules, this.magazine);
    }

    /** Whether a range upgrade carries it past its base range, which a longer barrel shows. */
    public boolean reachesPastItsBase() {
        return this.published.reachesPastItsBase();
    }

    /**
     * Its behaviour from {@code parts}, holding {@code mechanics}: it shells {@code enemies} along {@code paths}, the
     * loaded level's, and fires into {@code projectiles} and {@code zones}.
     */
    public static MortarTower of(TowerParts parts, OwnedMechanics<MortarMechanic> mechanics,
                                 EnemyRegistry enemies, RandomSource random, ProjectileRoster projectiles,
                                 ZoneRoster zones, Supplier<List<Path>> paths) {
        return new MortarTower(parts.site(), parts.clock(), parts.published(), parts.arming(), parts.hits(), enemies,
                random, projectiles, zones, paths, parts.tree(), mechanics);
    }

    @Override
    public OwnedMechanics<MortarMechanic> ownedMechanics() {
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
        return Optional.of(PrismMark.CRACK);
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
    public String displayName() {
        return TowerFactory.Type.MORTAR.displayName();
    }

    @Override
    public void settle(int gameTime) {
        this.impact.settle(gameTime);
    }

    @Override
    public void standDown(int gameTime) {
        // It holds nothing: a volley's shells still in the barrel wait.
    }

    @Override
    public void act(int gameTime) {
        MortarSpec spec = this.rules.now();
        this.magazine.keepTo(spec);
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

    @Override
    public void endFight() {
        this.fight = MortarFight.ready();
        this.impact.endFight();
    }

    @Override
    public void takeRestPose() {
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
        for (Vec2 flare : this.impact.takeCalls()) {
            int gap = spec.landing().callGapTicks();
            int first = this.fight.calledLeft.isEmpty() ? this.clock.now()
                    : Math.max(this.clock.now(), this.fight.calledLeft.getLast().firesAt() + gap);
            List<HeldShell> called = this.magazine.call(spec.landing().calledShells(), spec);
            for (int i = 0; i < called.size(); i++) {
                this.fight.calledLeft.add(new VolleyShell(MortarShells.asFired(called.get(i), spec), 0, Optional.of(flare),
                        first + i * gap));
            }
        }
    }

    /** Fires the called shells whose turn has come, each where its flare lies. */
    private void fireCalledLeft() {
        while (!this.fight.calledLeft.isEmpty() && this.fight.calledLeft.getFirst().firesAt() <= this.clock.now()) {
            VolleyShell next = this.fight.calledLeft.removeFirst();
            next.laidAt().ifPresent(flare -> this.launch(FiredShell.called(next.shell(), this.arming.beginShot()), flare, next.barrel()));
        }
    }

    /** A shell of a volley or a call still to fire: the shell, the barrel it is in, where it is laid, the tick it fires. */
    private record VolleyShell(HeldShell shell, int barrel, Optional<Vec2> laidAt, int firesAt) {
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
                this.shells.flight(shell), shell.kind().look(), shell.carried().map(ShellKind::look), barrel,
                (x, y, gameTime) -> this.impact.land(x, y, shell, gameTime)));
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
        return this.published.stats().value(TowerStat.NORMAL_LOAD) < BASE.value(TowerStat.NORMAL_LOAD);
    }

    /** Every kind of shell it can load, in the kinds' order: each kind it draws, and the Nuke while Heavies fuse. */
    public List<ShellKind> loadableKinds() {
        return this.magazine.loadableKinds(this.mechanics.all());
    }

    /** What share of the shells it fires are each kind, over a long run of draws; worked out again only as it changes. */
    public Map<ShellKind, Float> shellChances() {
        return this.magazine.chances();
    }

    /**
     * What {@code node} says, and, for one it doesn't own, how the share of each kind it fires would change: a node
     * taking a cluster's place leaves out what the member it replaces adds.
     */
    @Override
    public NodeWords wordsOf(UpgradeNode node, NodeWords words) {
        List<UpgradeNode> owned = this.published.upgrades().owned();
        if (owned.stream().anyMatch(it -> it.id().equals(node.id()))) {
            return words;
        }
        Optional<UpgradeCluster> cluster = this.tree.clusterOf(node);
        List<MortarMechanic> after = new ArrayList<>();
        for (UpgradeNode kept : owned) {
            if (cluster.filter(replaced -> replaced.contains(kept.id())).isEmpty()) {
                after.addAll(this.mechanics.catalogue().mechanicsOf(kept));
            }
        }
        after.addAll(this.mechanics.catalogue().mechanicsOf(node));
        return chanceChange(this.shellChances(), this.rules.of(after).magazine().chances()).map(change -> {
            List<TermText> sentences = new ArrayList<>(words.sentences());
            sentences.add(change);
            return NodeWords.of(words.name(), words.stats(), sentences).withChosenOver(words.chosenOver());
        }).orElse(words);
    }

    /** "Heavy 18% → 31%, Normal 82% → 69%" for every kind whose shown share moves; empty when none does. */
    static Optional<TermText> chanceChange(Map<ShellKind, Float> before, Map<ShellKind, Float> after) {
        TermText text = TermText.empty();
        for (ShellKind kind : ShellKind.values()) {
            String was = TermNumbers.percent(before.getOrDefault(kind, 0f));
            String will = TermNumbers.percent(after.getOrDefault(kind, 0f));
            if (was.equals(will)) {
                continue;
            }
            if (!text.isEmpty()) {
                text = text.plus(", ");
            }
            text = text.plus(kind.mention()).plus(" " + was + " → " + will);
        }
        return Optional.of(text).filter(said -> !said.isEmpty());
    }

    /** Its magazine as the pane shows it. */
    public MagazineView magazineView() {
        return this.profiles.view();
    }

    /** What each kind it can load does as it would fire it now; worked out again only as its stats or nodes change. */
    public List<ShellProfile> shellProfiles() {
        return this.profiles.profiles();
    }

    /** {@code tower}'s magazine as the pane shows it, when it is a Mortar. */
    public static Optional<MagazineView> magazineViewOf(Tower tower) {
        return TowerVisitor.mortarOf(tower).map(MortarTower::magazineView);
    }

    /** {@code tower}'s magazine, when it is a Mortar. */
    public static Optional<Magazine> magazineOf(Tower tower) {
        return TowerVisitor.mortarOf(tower).map(MortarTower::magazine);
    }

    /**
     * Loads {@code magazine} into {@code tower}, a Mortar, as a save kept it: only while no tick runs, as a level is
     * rebuilt. A shell it no longer owns leaves, and the back is cut or drawn to as many as it holds.
     *
     * @return whether {@code tower} is a Mortar
     */
    public static boolean loadMagazine(Tower tower, Magazine magazine) {
        Optional<MortarTower> mortar = TowerVisitor.mortarOf(tower);
        mortar.ifPresent(it -> it.magazine.load(magazine, it.rules.now()));
        return mortar.isPresent();
    }

    /**
     * Draws {@code tower}'s magazine full from what it owns, when it is a Mortar, so that a fight starts with the shells
     * its build draws rather than the ones it held before its nodes: a bench fight stands for a wave long after them.
     * Only while no tick runs.
     */
    public static void drawMagazineAfresh(Tower tower) {
        TowerVisitor.mortarOf(tower).ifPresent(it -> it.magazine.drawAfresh(it.rules.now()));
    }

    /** How much of the reload under way is still to run, however long: 1 as a shell leaves, 0 once the next is ready. */
    public float getCoolDownFraction() {
        return this.fight.clock.remaining(this.fight.reloadPeriods);
    }

    /**
     * The shells of a volley under way that are still to leave, the next one of each barrel, the barrel that fires first
     * in front; empty between volleys. Only on the game loop.
     */
    public List<ShellKind> stillInTheBarrels() {
        Map<Integer, ShellKind> next = new LinkedHashMap<>();
        this.fight.volleyLeft.forEach(shell -> next.putIfAbsent(shell.barrel(), shell.shell().kind()));
        return List.copyOf(next.values());
    }

    /** Which of its barrels its last shell left, counted in the order they fire. Only on the game loop. */
    public int firedFrom() {
        return this.firedFrom;
    }

    /** The ticks since its last shell left, a volley's included, while they are within {@code window}. */
    public OptionalInt ticksSinceFired(int gameTime, int window) {
        return MomentMemory.ticksSince(this.firedAt, gameTime, window);
    }

    /** How many ticks the reload under way takes at its rate now: the cooldown fraction falls by one over that many. */
    public double reloadTicks() {
        return this.fight.clock.period() * this.fight.reloadPeriods / Math.max(MINIMUM_RATE, this.published.stats().attackRate());
    }

    public TurretAim getTurretAim() {
        return this.turretAim;
    }

    /** Blasts that went off in the last few ticks, for the detonation the board draws. */
    public List<BlastMark> getBlastMarks() {
        return this.impact.blastMarks();
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitMortarTower(tower, this);
    }

    /** What a fight changes, as {@link #ready()} builds it; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class MortarFight {
        private final List<VolleyShell> volleyLeft = new ArrayList<>();
        /** Shells called onto a flare, still to fire, in the order they fire. */
        private final List<VolleyShell> calledLeft = new ArrayList<>();
        private final FireClock clock = new FireClock(COOLDOWN_MAX);
        /** How many periods the reload under way takes: the volley's factor times the load time of what it loads. */
        private double reloadPeriods = 1.0;
        private Optional<EnemyMob> target = Optional.empty();

        static MortarFight ready() {
            return new MortarFight();
        }
    }
}
