package td.ui.tower;

import td.tower.Departure;
import td.tower.TierRise;
import td.tower.Tower;
import td.tower.TowerVisitor;
import td.tower.aerie.AerieTower;
import td.tower.beacon.BeaconTower;
import td.tower.burst.BurstTower;
import td.tower.mortar.MortarTower;
import td.tower.obelisk.ObeliskTower;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.StreamLook;
import td.tower.sniper.SniperTower;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.PlacedDraw;
import td.ui.render.TowerDepartDraw;
import td.ui.render.TowerLife;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;

/**
 * Describes each tower: its look, the tier its footing shows, the pose its moving part is in, where its head aims,
 * whether it can upgrade, and its life (awake or asleep, jammed, a node's glint, a pick's change); and each tower sold
 * as it sinks away. A tower's pose is built by its family's poses ({@code SniperPoses}, ...) and its look by
 * {@link TowerBodyLooks}, from what that tower publishes; its visit method sends them on.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class TowerSpriteFrameBuilder implements TowerVisitor<TowerSpriteDraw> {

    /** A tier's rise takes half a second on the tick clock, so it pauses and speeds with the game. */
    private static final int RISE_TICKS = MomentLength.BEAT.ticks();
    /** A placed tower settles onto its cell a little faster than a tier rises. */
    private static final int SETTLE_TICKS = MomentLength.SHORT.ticks();
    /** A tower sold sinks away over this long, on the wall clock, so a sale while paused reads at once. */
    private static final double DEPART_SECONDS = MomentLength.BEAT.seconds();
    /** Neighbours' lights run this far apart, a cell to the next, so a row of towers never breathes as one. */
    private static final float LIFE_OFFSET_SECONDS = 0.83f;
    /** The life clock starts over this often, so it keeps its precision in a float through a long game. */
    private static final double LIFE_WRAP_SECONDS = 3600.0;
    /**
     * Between waves a head looks from one side of where it rests to the other and back once in this long, this far out,
     * turning over this share of each half and holding still for the rest.
     */
    private static final double SCAN_RADIANS = Math.toRadians(14);
    private static final double SCAN_SECONDS = 14;
    private static final double SCAN_TURN = 0.4;
    /** A lighthouse looks round wider and more slowly, but never so far that its lit side turns edge-on. */
    private static final double LOOK_RADIANS = Math.toRadians(35);
    private static final double LOOK_SECONDS = 20;
    /** Back to front: the northern rows first, so a tower covers the foot of nothing in front of it. */
    private static final Comparator<TowerSpriteDraw> BACK_TO_FRONT = Comparator.comparingDouble(TowerSpriteDraw::centerY)
            .thenComparingDouble(TowerSpriteDraw::centerX);

    private final List<TowerSpriteDraw> draws = new ArrayList<>();
    private final List<PlacedDraw> worn = new ArrayList<>();
    private final GameWorld world;
    private final TowerSelection selection;
    private final int gameTime;
    private final double animationSeconds;
    /** The moment the tower being described is read at. */
    private TowerLives lives;
    /** Whether it is a sold one, which is neither selected nor listed with those that stand. */
    private boolean sold;

    public TowerSpriteFrameBuilder(GameWorld world, TowerSelection selection, int gameTime, double interpolationAlpha,
            double animationSeconds) {
        this.world = world;
        this.selection = selection;
        this.gameTime = gameTime;
        this.animationSeconds = animationSeconds;
        this.lives = new TowerLives(world, gameTime, interpolationAlpha, animationSeconds,
                BeaconPoses.litAmong(world.towers().all(), gameTime, interpolationAlpha));
    }

    /** Whether a tower {@code offered} these upgrades can buy one now. */
    private boolean upgradeReady(List<UpgradeNode> offered) {
        for (int i = 0; i < offered.size(); i++) {
            if (this.world.economy().canPay(offered.get(i).price())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a tier above the first that {@code tower}'s XP has opened, up to {@code tier}, holds upgrades while the
     * tower has bought none of them: money aside, which the upgrade arrow says.
     */
    static boolean tierWaiting(Tower tower, int tier) {
        List<UpgradeNode> nodes = tower.upgradeTree().nodes();
        List<UpgradeNode> owned = tower.upgrades().owned();
        for (int open = 1; open <= tier; open++) {
            if (holdsTier(nodes, open) && !holdsTier(owned, open)) {
                return true;
            }
        }
        return false;
    }

    /** Whether one of {@code nodes} lies in {@code tier}. */
    private static boolean holdsTier(List<UpgradeNode> nodes, int tier) {
        for (int i = 0; i < nodes.size(); i++) {
            if (nodes.get(i).tier() == tier) {
                return true;
            }
        }
        return false;
    }

    public List<TowerSpriteDraw> build() {
        this.draws.sort(BACK_TO_FRONT);
        return this.draws;
    }

    /** A tower that does not aim. */
    private TowerSpriteDraw sprite(Tower tower, TowerLook body, TowerPose pose) {
        return this.sprite(tower, body, pose, 0.0);
    }

    private TowerSpriteDraw sprite(Tower tower, TowerLook body, TowerPose pose, double headingRadians) {
        return this.sprite(tower, body, pose, headingRadians, false);
    }

    /** Where a scan {@code turns} round its course looks: -1 one side, 1 the other. */
    private static double scan(double turns) {
        double at = 2 * (turns - Math.floor(turns));
        double across = Easing.inOut(0, SCAN_TURN, at % 1);
        return at < 1 ? 2 * across - 1 : 1 - 2 * across;
    }

    /** {@code scanning}: a head with nothing to aim at, which looks round slowly in the calm between waves. */
    private TowerSpriteDraw sprite(Tower tower, TowerLook body, TowerPose pose, double headingRadians, boolean scanning) {
        UpgradeTree tree = tower.upgradeTree();
        TierRise rise = tower.tierRise();
        float lifeSeconds = this.lifeSeconds(tower);
        int tier = tree.highestOpenTier(tower, this.world);
        List<UpgradeNode> offered = tower.offeredUpgrades();
        TowerLife life = this.lives.of(tower, body, tier, tierWaiting(tower, tier));
        double heading = scanning
                ? headingRadians + this.lives.calmOf(tower) * SCAN_RADIANS * scan(lifeSeconds / SCAN_SECONDS)
                : headingRadians;
        TowerSpriteDraw sprite = new TowerSpriteDraw(body, tier, pose, tower.getBoardX(),
                tower.getBoardY(), !this.sold && this.selection.isOn(tower), tower.getX(), tower.getY(), tower.getRangeReal(), tower.getMinimumRangeReal(),
                (float) heading, this.upgradeReady(offered),
                this.lives.progress(rise.ticksSince(this.gameTime, RISE_TICKS), RISE_TICKS),
                this.lives.progress(tower.ticksSincePlaced(this.gameTime, SETTLE_TICKS), SETTLE_TICKS), lifeSeconds, life);
        if (this.sold) {
            return sprite;
        }
        this.draws.add(sprite);
        TowerCutFrameBuilder.add(this.world, tower, sprite, this.gameTime, this.lives.alpha(), this.worn);
        BlackoutTowersFrameBuilder.add(this.world, tower, sprite, this.gameTime, this.lives.alpha(), this.worn);
        return sprite;
    }

    /** What enemies have done to the towers, each at its tower: a cut through it, the dark a blackout keeps it in. */
    public List<PlacedDraw> worn() {
        return this.worn;
    }

    /** Each tower sold whose cell is still empty, sinking into its footing; one not yet seen by a render pulse has not begun to sink. */
    public List<PlacedDraw> departures() {
        List<Departure> departed = this.world.towers().departed();
        if (departed.isEmpty()) {
            return List.of();
        }
        List<PlacedDraw> going = new ArrayList<>(departed.size());
        for (Departure departure : departed) {
            OptionalDouble at = departure.atSeconds();
            float gone = at.isPresent()
                    ? (float) Math.clamp((this.animationSeconds - at.getAsDouble()) / DEPART_SECONDS, 0.0, 1.0)
                    : 0f;
            Tower tower = departure.tower();
            if (gone < 1f && !this.isBuiltOver(tower)) {
                going.add(PlacedDraw.of(new TowerDepartDraw(this.soldSprite(tower), gone), tower.getY()));
            }
        }
        return going;
    }

    /** The sprite of a sold {@code tower}: it turns no more, so it stands at the end of its last turn. */
    private TowerSpriteDraw soldSprite(Tower tower) {
        TowerLives onBoard = this.lives;
        this.lives = onBoard.atTurnsEnd();
        this.sold = true;
        TowerSpriteDraw sprite = tower.accept(this);
        this.sold = false;
        this.lives = onBoard;
        return sprite;
    }

    /** Whether a tower drawn in this frame stands where {@code left} stood. */
    private boolean isBuiltOver(Tower left) {
        for (TowerSpriteDraw standing : this.draws) {
            if (standing.centerX() == left.getX() && standing.centerY() == left.getY()) {
                return true;
            }
        }
        return false;
    }

    /** The wall clock {@code tower}'s own lights and idle motion run on, which a frozen tower's do not. */
    private float lifeSeconds(Tower tower) {
        return lifeSeconds(tower, tower.isFrozen() ? 0.0 : this.animationSeconds);
    }

    /** How far {@code tower} is between its last two turns: a frozen one takes none, so it stays as it stood. */
    private double turned(Tower tower) {
        return tower.isFrozen() ? 1.0 : this.lives.alpha();
    }

    /** The wall clock {@code tower}'s own lights and idle motion run on, at {@code animationSeconds}. */
    static float lifeSeconds(Tower tower, double animationSeconds) {
        return (float) ((animationSeconds
                + (tower.getBoardX() * 7 + tower.getBoardY() * 13) * LIFE_OFFSET_SECONDS) % LIFE_WRAP_SECONDS);
    }

    /** What a tower's live paint draws its own pattern from, the same every frame. */
    static int seedOf(Tower tower) {
        return tower.getBoardX() * 31 + tower.getBoardY();
    }

    public TowerSpriteDraw visitSniperTower(Tower tower, SniperTower sniper) {
        double heading = SniperPoses.headingOf(tower, sniper, this.gameTime, this.turned(tower));
        return this.sprite(tower, TowerBodyLooks.bodyLookOf(tower), SniperPoses.poseOf(sniper, this.gameTime), heading, sniper.getCurrentTarget().isEmpty());
    }

    /** The body takes the look of what the fork made it. */
    public TowerSpriteDraw visitBurstTower(Tower tower, BurstTower burst) {
        return this.sprite(tower, TowerBodyLooks.kindLookOf(burst), BurstPoses.poseOf(tower, burst, this.gameTime, this.lifeSeconds(tower),
                this.lives.calmOf(tower)));
    }

    /** A stone with a shadow faces where the shadow falls; between waves its own shadow tells the hour. */
    public TowerSpriteDraw visitObeliskTower(Tower tower, ObeliskTower obelisk) {
        return this.sprite(tower, TowerBodyLooks.kindLookOf(obelisk),
                ObeliskPoses.poseOf(obelisk, this.gameTime, this.animationSeconds, this.lives.calmOf(tower)),
                obelisk.castsShadow() ? obelisk.shadowRadians(this.gameTime, this.lives.alpha()) : 0.0);
    }

    /** The lantern's lit side turns to the enemy its Spotlight holds, and looks round wide between waves. */
    public TowerSpriteDraw visitBeaconTower(Tower tower, BeaconTower beacon) {
        TowerPose pose = BeaconPoses.poseOf(tower, beacon, this.gameTime, this.lives.alpha());
        OptionalDouble aim = BeaconPoses.headingOf(tower, beacon, this.lives.alpha());
        float calm = this.lives.calmOf(tower);
        double heading = aim.isPresent() ? turnedToRest(aim.getAsDouble(), calm) + calm * LOOK_RADIANS
                * scan(this.lifeSeconds(tower) / LOOK_SECONDS) : 0.0;
        return this.sprite(tower, TowerLook.BEACON, pose, heading);
    }

    /** {@code heading} turned the short way toward the viewer, all the way once {@code calm} is whole. */
    private static double turnedToRest(double heading, float calm) {
        double away = Math.PI / 2 - heading;
        return heading + Easing.inOut(calm) * Math.atan2(Math.sin(away), Math.cos(away));
    }

    /** Between waves it stands straight up and faces the viewer, so all that sleep alike share one picture. */
    public TowerSpriteDraw visitMortarTower(Tower tower, MortarTower mortar) {
        TowerPose pose = MortarPoses.poseOf(mortar.scene(), this.gameTime, this.lives.alpha());
        float calm = this.lives.calmOf(tower);
        return this.sprite(tower, TowerBodyLooks.bodyLookOf(tower),
                pose.withBeat(MortarGear.stepAt(seedOf(tower), this.lifeSeconds(tower), calm)),
                turnedToRest(mortar.scene().getTurretAim().radiansAt(this.turned(tower)), calm));
    }

    public TowerSpriteDraw visitAerieTower(Tower tower, AerieTower aerie) {
        return this.sprite(tower, TowerBodyLooks.kindLookOf(aerie), AeriePoses.poseOf(aerie));
    }

    /** The nozzle is drawn where it is turned, which aimed up the screen is aside from where its stream goes. */
    public TowerSpriteDraw visitScorcherTower(Tower tower, ScorcherTower scorcher) {
        StreamLook look = scorcher.streamLook();
        double heading = scorcher.getTurretAim().radiansAt(this.turned(tower));
        return this.sprite(tower, TowerBodyLooks.kindLookOf(look),
                // A captive goes on while its tower is frozen.
                ScorcherPoses.poseOf(scorcher, look, heading, this.gameTime, this.lives.alpha()),
                ScorcherPoses.drawnHeading(heading));
    }
}
