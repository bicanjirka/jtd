package td.ui.tower;

import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.Tower;
import td.tower.TowerVisitor;
import td.tower.aerie.AerieTower;
import td.tower.beacon.BeaconTower;
import td.tower.burst.BurstTower;
import td.tower.burst.HexHold;
import td.tower.mortar.MortarTower;
import td.tower.obelisk.ObeliskTower;
import td.tower.scorcher.ScorcherTower;
import td.tower.sniper.SniperTower;
import td.ui.being.BeingPoint;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.render.PlacedDraw;
import td.ui.render.RefundMarkDraw;
import td.ui.render.RuneMark;
import td.ui.render.TowerGaugeDraw;
import td.ui.render.Underpasses;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.List;
import java.util.Map;

/**
 * Describes each tower's transient effects as draw commands: it hands every tower to the builder of its kind, made once
 * a frame, and adds the marks every tower wears itself.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class TowerEffectFrameBuilder implements TowerVisitor<Void> {

    /** The refund coin: its height as a share of a cell, the least it may be, and its place on the cell. */
    private static final float REFUND_MARK_SCALE_FRACTION = 0.18f;
    private static final float REFUND_MARK_LEAST = 4.5f;
    private static final float REFUND_MARK_X = 0.84f;
    private static final float REFUND_MARK_Y = 0.78f;

    private final GameWorld world;
    private final SharedEffectFrameBuilder frame;
    private final ObeliskEffectFrameBuilder obelisk;
    private final BeaconEffectFrameBuilder beacon;
    private final ScorcherEffectFrameBuilder scorcher;
    private final AerieEffectFrameBuilder aerie;
    private final MortarEffectFrameBuilder mortar;
    private final SniperEffectFrameBuilder sniper;
    private final BurstEffectFrameBuilder burst;
    private final TowerGaugeFrameBuilder gauges;
    private final EnemyFrameBuilder.HeatSources heat = new EnemyFrameBuilder.HeatSources();
    private final EnemyFrameBuilder.HexMarks hexMarks = new EnemyFrameBuilder.HexMarks();

    /** What it draws on an enemy that is under what stands on the level's place, by {@code underpasses}, is hidden with it. */
    public TowerEffectFrameBuilder(GameWorld world, int gameTime, double interpolationAlpha,
            double animationSeconds, Underpasses underpasses) {
        this.world = world;
        this.frame = new SharedEffectFrameBuilder(world.level().board().scale(), gameTime, interpolationAlpha,
                animationSeconds, underpasses);
        this.gauges = new TowerGaugeFrameBuilder(gameTime);
        this.obelisk = new ObeliskEffectFrameBuilder(this.frame, new TowerCalm(world, gameTime, interpolationAlpha));
        this.beacon = new BeaconEffectFrameBuilder(this.frame, world);
        this.scorcher = new ScorcherEffectFrameBuilder(this.frame, world, this.heat);
        this.aerie = new AerieEffectFrameBuilder(this.frame, world);
        this.mortar = new MortarEffectFrameBuilder(this.frame, world, this.heat);
        this.sniper = new SniperEffectFrameBuilder(this.frame, world);
        this.burst = new BurstEffectFrameBuilder(this.frame, world, this.hexMarks);
    }

    /** The refund coin at the tower's foot while some of it still sells back in full; a jam shows as its glow. */
    public void addStatus(Tower tower) {
        if (tower.use().anyUnused()) {
            this.frame.add(new RefundMarkDraw(tower.getBoardX() + this.frame.scale() * REFUND_MARK_X,
                    tower.getBoardY() + this.frame.scale() * REFUND_MARK_Y,
                    Math.max(REFUND_MARK_LEAST, this.frame.scale() * REFUND_MARK_SCALE_FRACTION)));
        }
    }

    /** The gauges at {@code tower}'s foot, while they have something to tell. */
    public void addGauge(Tower tower) {
        List<TowerGaugeDraw.Row> rows = tower.accept(this.gauges);
        if (!rows.isEmpty()) {
            this.frame.footAt((float) tower.getY());
            this.frame.add(new TowerGaugeDraw((float) tower.getX(),
                    (float) tower.getY() + this.frame.scale() * TowerGaugeDraw.TOP_CELLS, rows));
        }
    }

    /** What {@code tower} shows round itself and its marks. */
    public void add(Tower tower) {
        this.frame.footAt((float) tower.getY());
        tower.accept(this);
        this.addStatus(tower);
    }

    /** The hexes laid with no Hexer behind them, shown as a Hexer's are; added with the towers. */
    public void addTowerlessHexes(List<HexHold> holds) {
        this.burst.addTowerless(holds);
    }

    public List<PlacedDraw> build() {
        this.obelisk.finish();
        this.scorcher.finish();
        this.burst.finish();
        this.aerie.finish();
        HexReleaseFrameBuilder.add(this.frame, this.world);
        FrostFrameBuilder.add(this.frame, this.world);
        return this.frame.draws();
    }

    public Void visitSniperTower(Tower tower, SniperTower sniper) {
        this.sniper.add(tower, sniper);
        return null;
    }

    public Void visitBurstTower(Tower tower, BurstTower burst) {
        this.burst.add(tower, burst);
        return null;
    }

    public Void visitObeliskTower(Tower tower, ObeliskTower obelisk) {
        if (!this.isIced(tower)) {
            this.obelisk.add(tower, obelisk);
        }
        return null;
    }

    public Void visitBeaconTower(Tower tower, BeaconTower beacon) {
        if (!this.isIced(tower)) {
            this.beacon.add(tower, beacon);
        }
        return null;
    }

    public Void visitMortarTower(Tower tower, MortarTower mortar) {
        this.mortar.add(tower, mortar);
        return null;
    }

    /**
     * The enemies set burning this frame: in a stream, in a blast, or standing on burning ground. Read
     * once every tower is added, before the enemies are visited.
     */
    public EnemyFrameBuilder.HeatSources heat() {
        this.scorcher.feed();
        for (EnemyMob enemy : this.world.enemies().getEnemies()) {
            if (ZoneFrameBuilder.burningAt(this.world.zones(), enemy.getX(), enemy.getY())) {
                this.heat.onBurningGround(enemy);
            }
        }
        return this.heat;
    }

    /** How far each enemy a rune reaches has counted toward its next strike, known once every tower is added. */
    public Map<EnemyMob, RuneMark> runeMarks() {
        return this.obelisk.runeMarks();
    }

    /** Where a Doom's bite covers a shield's egg and what each enemy's Dooms will take, known once every tower is added. */
    public EnemyFrameBuilder.HexMarks hexMarks() {
        return this.hexMarks;
    }

    /** The Nukes showing this frame, which may light the board. */
    public List<NukeFlash> nukeFlashes() {
        return this.mortar.nukeFlashes();
    }

    /** How many pixels down the board a stone that just struck it throws it, up when negative. */
    public float thump() {
        return this.obelisk.thump();
    }

    /** Whether any Aerie's Alarm sounds in this frame, known once every tower is added. */
    public boolean alarmSounds() {
        return this.aerie.alarmSounds();
    }

    /** Where each Aerie's missiles leave its spire, in board pixels, keyed by the Aerie's centre. */
    public Map<Vec2, Vec2> launches() {
        return this.aerie.launches();
    }

    /**
     * How far ahead of its centre, aside and up each Mortar's mouths lie, in board pixels and the order they fire, by the
     * Mortar's centre.
     */
    public Map<Vec2, List<BeingPoint>> mouths() {
        return this.mortar.mouths();
    }

    public Void visitAerieTower(Tower tower, AerieTower aerie) {
        this.aerie.add(tower, aerie);
        return null;
    }

    public Void visitScorcherTower(Tower tower, ScorcherTower scorcher) {
        if (!this.isIced(tower)) {
            this.scorcher.add(tower, scorcher);
        }
        return null;
    }

    /** Whether ice puts out what {@code tower} gives off without a shot: a field, a light, a flame. */
    private boolean isIced(Tower tower) {
        return TowerFrost.grown(this.world, tower, this.frame.gameTime(), this.frame.interpolationAlpha()) > 0f;
    }
}
