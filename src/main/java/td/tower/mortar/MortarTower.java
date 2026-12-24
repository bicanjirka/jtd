package td.tower.mortar;

import td.board.BoardGeometry;
import td.damage.DamageUnits;
import td.enemy.EnemyRegistry;
import td.path.Path;
import td.projectile.ProjectileRoster;
import td.tower.BuffEmitter;
import td.tower.NodeWords;
import td.tower.PrismMark;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerFactory;
import td.tower.TowerKind;
import td.tower.TowerParts;
import td.tower.TowerSheetContent;
import td.tower.TowerStat;
import td.tower.TowerVisitor;
import td.tower.spell.SpellCaster;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeNode;
import td.util.RandomSource;
import td.util.ThreadConfined;
import td.zone.ZoneRoster;

import java.util.List;
import java.util.Optional;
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
    /** A shot every 3.5 s. */
    static final int COOLDOWN_MAX = 69;

    public static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, COOLDOWN_MAX)
            .with(TowerStat.AREA_RADIUS, CORE_CELLS).with(TowerStat.BLAST_EDGE, EDGE_CELLS)
            .with(TowerStat.PROJECTILE_SPEED, SHELL_SPEED).with(TowerStat.PROJECTILE_SIZE, 1f)
            .with(TowerStat.MINIMUM_RANGE, MINIMUM_RANGE_CELLS).with(TowerStat.HEAVY_DAMAGE, DamageUnits.ofPoints(HEAVY_POINTS))
            .with(TowerStat.NORMAL_DAMAGE, 0f).with(TowerStat.HEAVY_BLAST, 0f)
            .with(TowerStat.NORMAL_LOAD, 1f).with(TowerStat.CHAIN_LOAD, 1f).with(TowerStat.PAYLOAD_LOAD, 1f).with(TowerStat.HEAVY_LOAD, 1f)
            .with(TowerStat.NUKE_LOAD, 1f);

    private final OwnedMechanics<MortarMechanic> mechanics;
    private final MortarRules rules;
    private final MortarMagazine magazine;
    private final MortarImpact impact;
    private final MortarGuns guns;
    private final AirStrike strike;
    private final MortarSpellCaster caster;
    // Asked for every tick: one kept, so asking builds nothing.
    private final Optional<SpellCaster> offered;
    private final MortarScene scene;
    private final MortarSheet sheet;
    private final MortarNodeWords words;

    private MortarTower(MortarParts parts) {
        this.mechanics = parts.mechanics();
        this.rules = parts.rules();
        this.magazine = parts.magazine();
        this.impact = parts.impact();
        this.guns = parts.guns();
        this.strike = parts.strike();
        this.caster = parts.caster();
        this.offered = Optional.of(this.caster);
        this.scene = parts.scene();
        this.sheet = parts.sheet();
        this.words = parts.words();
    }

    /**
     * Its behaviour from {@code parts}, holding {@code mechanics}: it shells {@code enemies} along {@code paths}, the
     * loaded level's, fires into {@code projectiles} and {@code zones}, and sends its Air Strike across {@code board}.
     */
    public static MortarTower of(TowerParts parts, OwnedMechanics<MortarMechanic> mechanics,
                                 EnemyRegistry enemies, RandomSource random, ProjectileRoster projectiles,
                                 ZoneRoster zones, Supplier<List<Path>> paths, Supplier<BoardGeometry> board) {
        return new MortarTower(MortarParts.of(parts, mechanics, enemies, random, projectiles, zones, paths, board));
    }

    /** What a frame, the pane and the save read of it. */
    public MortarScene scene() {
        return this.scene;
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
        this.strike.settle();
    }

    @Override
    public void standDown(int gameTime) {
        // It holds nothing: a volley's shells still in the barrel wait.
    }

    @Override
    public void act(int gameTime) {
        MortarSpec spec = this.rules.now();
        this.magazine.keepTo(spec);
        this.guns.act(spec);
    }

    @Override
    public void endFight() {
        this.guns.endFight();
        this.impact.endFight();
        this.strike.endFight();
        this.magazine.keepTo(this.rules.now());
    }

    @Override
    public Optional<SpellCaster> spellCaster() {
        return this.caster.owned() ? this.offered : Optional.empty();
    }

    @Override
    public void takeRestPose() {
        this.guns.rest();
    }

    /**
     * What {@code node} says, and, for one it doesn't own, how the share of each kind it fires would change: a node
     * taking a cluster's place leaves out what the member it replaces adds.
     */
    @Override
    public NodeWords wordsOf(UpgradeNode node, NodeWords words) {
        return this.words.of(node, words);
    }

    /** {@code tower}'s magazine as the pane shows it, when it is a Mortar. */
    public static Optional<MagazineView> magazineViewOf(Tower tower) {
        return TowerVisitor.mortarOf(tower).map(it -> it.scene.magazineView());
    }

    /** {@code tower}'s magazine, when it is a Mortar. */
    public static Optional<Magazine> magazineOf(Tower tower) {
        return TowerVisitor.mortarOf(tower).map(it -> it.magazine.magazine());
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

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitMortarTower(tower, this);
    }
}
