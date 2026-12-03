package td.ui.tower;

import td.tower.Departure;
import td.tower.TierRise;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.TowerTerm;
import td.tower.TowerVisitor;
import td.tower.TurretAim;
import td.tower.aerie.AerieTower;
import td.tower.beacon.BeaconTower;
import td.tower.burst.BurstTower;
import td.tower.mortar.MortarTower;
import td.tower.mortar.ShellKind;
import td.tower.obelisk.ObeliskTower;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.StreamLook;
import td.tower.sniper.SniperTower;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.ui.paint.MomentLength;
import td.ui.render.LoadedShell;
import td.ui.render.Palette;
import td.ui.render.PlacedDraw;
import td.ui.render.TowerCue;
import td.ui.render.TowerDepartDraw;
import td.ui.render.TowerLife;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Describes each tower: its look, the tier its footing shows, the pose its moving part is in, where its head aims,
 * whether it can upgrade, and its life (awake or asleep, jammed, a node's glint, a pick's change); and each tower sold
 * as it sinks away. A tower's pose is built in its own {@code poseOf} and its look in its own {@code kindLookOf}, from
 * what that tower publishes; its visit method sends them on.
 */
public final class TowerSpriteFrameBuilder implements TowerVisitor<Void> {

    /** How long a knell throws the stone about. */
    private static final int KNELL_TICKS = MomentLength.SHORT.ticks();
    /** A tier's rise takes half a second on the tick clock, so it pauses and speeds with the game. */
    private static final int RISE_TICKS = MomentLength.BEAT.ticks();
    /** A placed tower settles onto its cell a little faster than a tier rises. */
    private static final int SETTLE_TICKS = MomentLength.SHORT.ticks();
    /** A tower sold sinks away over this long, on the wall clock, so a sale while paused reads at once. */
    private static final double DEPART_SECONDS = MomentLength.BEAT.seconds();
    /** A missile leaving throws an Aerie's tip back for this long. */
    private static final int LAUNCH_TICKS = MomentLength.BEAT.ticks();
    private static final int SNIPER_CUES = 10;
    private static final int MORTAR_CUES = 4;
    private static final int SCORCHER_CUES = 6;
    /** Neighbours' lights run this far apart, a cell to the next, so a row of towers never breathes as one. */
    private static final float LIFE_OFFSET_SECONDS = 0.83f;
    /** The life clock starts over this often, so it keeps its precision in a float through a long game. */
    private static final double LIFE_WRAP_SECONDS = 3600.0;
    /** A head with nothing to aim at scans slowly, this far to either side of where it rests. */
    private static final double SCAN_RADIANS = Math.toRadians(7);
    private static final double SCAN_SECONDS = 5.2;
    /** Back to front: the northern rows first, so a tower covers the foot of nothing in front of it. */
    private static final Comparator<TowerSpriteDraw> BACK_TO_FRONT = Comparator.comparingDouble(TowerSpriteDraw::centerY)
            .thenComparingDouble(TowerSpriteDraw::centerX);
    private static final TowerVisitor<TowerLook> BODY_LOOK = new TowerVisitor<>() {
        public TowerLook visitSniperTower(Tower tower, SniperTower sniper) {
            return TowerLook.SNIPER;
        }

        public TowerLook visitBurstTower(Tower tower, BurstTower burst) {
            return kindLookOf(burst);
        }

        public TowerLook visitObeliskTower(Tower tower, ObeliskTower obelisk) {
            return kindLookOf(obelisk);
        }

        public TowerLook visitBeaconTower(Tower tower, BeaconTower beacon) {
            return TowerLook.BEACON;
        }

        public TowerLook visitMortarTower(Tower tower, MortarTower mortar) {
            return TowerLook.MORTAR;
        }

        public TowerLook visitAerieTower(Tower tower, AerieTower aerie) {
            return kindLookOf(aerie);
        }

        public TowerLook visitScorcherTower(Tower tower, ScorcherTower scorcher) {
            return kindLookOf(scorcher.streamLook());
        }
    };
    private static final Palette[] TIER_PALETTES = {Palette.TOWER_UPGRADE_TIER_0, Palette.TOWER_UPGRADE_TIER_1,
        Palette.TOWER_UPGRADE_TIER_2, Palette.TOWER_UPGRADE_TIER_3};

    private final List<TowerSpriteDraw> draws = new ArrayList<>();
    private final GameWorld world;
    private final TowerSelection selection;
    private final int gameTime;
    private final double interpolationAlpha;
    private final double animationSeconds;
    private final TowerLives lives;

    public TowerSpriteFrameBuilder(GameWorld world, TowerSelection selection, int gameTime, double interpolationAlpha,
            double animationSeconds) {
        this.world = world;
        this.selection = selection;
        this.gameTime = gameTime;
        this.interpolationAlpha = interpolationAlpha;
        this.animationSeconds = animationSeconds;
        this.lives = new TowerLives(world, gameTime, interpolationAlpha, animationSeconds,
                BeaconPoses.litAmong(world.towers().all(), gameTime, interpolationAlpha));
    }

    /** A tower type's look. No {@code default}, so a new type fails to compile here. */
    public static TowerLook lookFor(TowerFactory.Type type) {
        return switch (type) {
            case SNIPER -> TowerLook.SNIPER;
            case BURST -> TowerLook.BURST;
            case OBELISK -> TowerLook.OBELISK;
            case BEACON -> TowerLook.BEACON;
            case MORTAR -> TowerLook.MORTAR;
            case AERIE -> TowerLook.AERIE;
            case SCORCHER -> TowerLook.SCORCHER;
        };
    }

    /**
     * The look {@code tower}'s body wears now: its type's, or what its fork made it. A kind's own look is
     * {@code kindLookOf}, named apart, since the visitor this calls would call itself through an overload.
     */
    public static TowerLook bodyLookOf(Tower tower) {
        return tower.accept(BODY_LOOK);
    }

    /** The crystal its second missile made it. */
    static TowerLook kindLookOf(AerieTower tower) {
        return tower.secondMissile().map(kind -> switch (kind) {
            case FROST -> TowerLook.AERIE;
            case RUBY -> TowerLook.RUBY;
            case SHADE -> TowerLook.SHADE;
        }).orElse(TowerLook.AERIE);
    }

    /**
     * The pose an Aerie is in: thrown back for a moment as a missile leaves, bright while the next freeze sets off a
     * Release; its tally the freezes a Release needs (none without one), its stacks those it counted toward it.
     */
    static TowerPose poseOf(AerieTower tower, int gameTime) {
        OptionalInt launch = tower.ticksSinceLaunch(gameTime, LAUNCH_TICKS);
        TowerPose moment = launch.isPresent() ? TowerPose.idle().reloading(launch.getAsInt() / (float) LAUNCH_TICKS)
                : TowerPose.idle();
        return moment.with(TowerCue.RELEASE_READY, tower.releaseReady()).withStacks(tower.freezesTowardRelease())
                .withTally(tower.releaseNeeds());
    }

    /** The stone the identity pick made it, which its rune shows. */
    static TowerLook kindLookOf(ObeliskTower tower) {
        return switch (tower.stoneLook()) {
            case PLAIN -> TowerLook.OBELISK;
            case BURDEN -> TowerLook.BURDEN;
            case GRAVITY -> TowerLook.GRAVITY;
            case UMBRA -> TowerLook.UMBRA;
        };
    }

    /**
     * The pose an Obelisk is in: its rune bright while it holds an enemy at full Toll, hotter past a plain field's; its
     * beat while its shadow turns; as it rings, thrown about and settling over the knell's moment.
     */
    static TowerPose poseOf(ObeliskTower tower, int gameTime) {
        TowerPose pose = TowerPose.idle().with(TowerCue.CHARGED, tower.holdsFullToll())
                .with(TowerCue.DEEP_TOLL, tower.holdsPastPlainToll());
        if (tower.isCastingShadow()) {
            pose = pose.withBeat(ObeliskWorks.SHADOW_BEAT);
        }
        int since = tower.ticksSinceKnell(gameTime);
        return since < KNELL_TICKS ? pose.reloading(since / (float) KNELL_TICKS) : pose;
    }

    static TowerLook kindLookOf(BurstTower tower) {
        return switch (tower.fork()) {
            case NONE -> TowerLook.BURST;
            case STORMCALLER -> TowerLook.STORMCALLER;
            case HEXER -> TowerLook.HEXER;
        };
    }

    /** A tower type's tone in text and icons, the colour of its look. */
    public static Palette bodyPaletteFor(TowerFactory.Type type) {
        return switch (type) {
            case SNIPER -> Palette.TOWER_SNIPER_BODY;
            case BURST -> Palette.TOWER_BURST_BODY;
            case OBELISK -> Palette.TOWER_OBELISK_BODY;
            case BEACON -> Palette.TOWER_BEACON_BODY;
            case MORTAR -> Palette.TOWER_MORTAR_BODY;
            case AERIE -> Palette.TOWER_AERIE_BODY;
            case SCORCHER -> Palette.TOWER_SCORCHER_BODY;
        };
    }

    /** The pose of a tower that fires on a reload: thrown back by the shot, easing forward as the reload runs. */
    static TowerPose poseOfReload(float coolDownFraction) {
        return coolDownFraction <= 0f ? TowerPose.idle() : TowerPose.idle().reloading(1f - coolDownFraction);
    }

    /**
     * The pose a Sniper's rifle is in: where it draws its barrel is where its bullets leave from. Its stacks stop at
     * the count past which the lens shows nothing more; its beat is the rounds its magazine has fired toward the
     * Fourth Shot; its tally the enemies it has executed, up to the notches its hood holds.
     */
    static TowerPose poseOf(SniperTower tower) {
        OptionalInt executions = tower.executions();
        boolean magazine = tower.ownsFourthShot();
        // Its cues gathered first and the pose made once: a chain of copies per cue, per rifle, per frame adds up.
        List<TowerCue> held = new ArrayList<>(SNIPER_CUES);
        hold(held, TowerCue.KEEN_FOCUS, tower.keenAtFullFocus());
        hold(held, TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        hold(held, TowerCue.FOURTH_SHOT, tower.nextShotIs(TowerTerm.FOURTH_SHOT));
        hold(held, TowerCue.SILVER_ROUND, tower.nextShotIs(TowerTerm.SILVER_ROUND));
        hold(held, TowerCue.HOLLOW_POINT, tower.nextShotIs(TowerTerm.HOLLOW_POINT));
        hold(held, TowerCue.FRENZY, tower.frenzied());
        hold(held, TowerCue.HEADHUNTER, tower.huntsItsTarget());
        hold(held, TowerCue.MAGAZINE, magazine);
        hold(held, TowerCue.EXECUTIONER, executions.isPresent());
        hold(held, TowerCue.EXECUTABLE, tower.targetIsExecutable());
        TowerPose reload = poseOfReload(tower.getCoolDownFraction());
        return new TowerPose(Set.copyOf(held), Math.min(tower.steadyAimStacks(), SniperWorks.MOST_STACKS),
                magazine ? tower.fourthShotCount() : 0, List.of(), List.of(), List.of(), reload.recoil(),
                reload.flash(), reload.reload(), Math.min(executions.orElse(0), SniperWorks.MOST_NOTCHES));
    }

    /** The anchors of a Sniper's rifle, which move only with its tier and the length of its barrel. */
    static TowerAnchors anchorsOf(SniperTower tower, int tier) {
        return TowerAnchors.of(TowerLook.SNIPER, tier, tower.reachesPastItsBase()
                ? TowerPose.idle().with(TowerCue.LONG_BARREL) : TowerPose.idle());
    }

    static void hold(List<TowerCue> held, TowerCue cue, boolean holds) {
        if (holds) {
            held.add(cue);
        }
    }

    /** A Scorcher's look: the Soulfire's dark tank once its stream burns as Soulfire. */
    static TowerLook kindLookOf(StreamLook look) {
        return look.soulfire() ? TowerLook.SOULFIRE : TowerLook.SCORCHER;
    }

    /**
     * The pose a Scorcher's nozzle is in, its stream looking as {@code look} and aimed at {@code heading}: the reload
     * it cools over, with no throw and no flash; its beat how far a nozzle aimed up the screen is turned aside; its
     * nozzle, fire and Burning pick.
     */
    static TowerPose poseOf(ScorcherTower tower, StreamLook look, double heading) {
        float left = tower.reloadLeft();
        TowerPose reload = left <= 0f ? TowerPose.idle() : TowerPose.idle().refilling(1f - left);
        List<TowerCue> held = new ArrayList<>(SCORCHER_CUES);
        hold(held, TowerCue.STREAMING, tower.isStreaming());
        hold(held, TowerCue.DRAGONS_BREATH, look.dragonsBreath());
        hold(held, TowerCue.BLUE_FLAME, look.blueFlame());
        hold(held, TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        hold(held, TowerCue.WIDE_NOZZLE, tower.wideNozzle());
        switch (tower.burningPick()) {
            case HEATSTROKE -> held.add(TowerCue.HEATSTROKE);
            case MELTDOWN -> held.add(TowerCue.MELTDOWN);
            case THERMAL_SHOCK -> held.add(TowerCue.THERMAL_SHOCK);
            case NONE -> {
            }
        }
        return new TowerPose(Set.copyOf(held), 0, ScorcherWorks.northStep(heading, look.dragonsBreath()), List.of(),
                List.of(), List.of(), reload.recoil(), reload.flash(), reload.reload(), 0);
    }

    /** The anchors of a Scorcher's nozzle aimed at {@code heading}, which move with its tier, reach and head. */
    static TowerAnchors anchorsOf(ScorcherTower tower, StreamLook look, int tier, double heading) {
        TowerPose nozzle = TowerPose.idle().withBeat(ScorcherWorks.northStep(heading, look.dragonsBreath()))
                .with(TowerCue.DRAGONS_BREATH, look.dragonsBreath())
                .with(TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        return TowerAnchors.of(kindLookOf(look), tier, nozzle);
    }

    /**
     * The pose a Mortar is in: its squat from the shell that left last as its recoil (below 0 as it stands past its
     * height), how far it has reloaded, the shells this reload loads, its magazine's front ones, and on its rack every
     * kind it can load; whether it loads a volley or a Nuke, reaches past its base, and loads quickly.
     */
    static TowerPose poseOf(MortarTower tower, int gameTime, double interpolationAlpha) {
        float coolDown = tower.getCoolDownFraction();
        OptionalInt shot = tower.ticksSinceFired(gameTime, MortarPump.SQUAT_TICKS - 1);
        float squat = shot.isPresent() ? MortarPump.squatAfter(shot.getAsInt() + interpolationAlpha) : 0f;
        List<TowerCue> held = new ArrayList<>(MORTAR_CUES);
        hold(held, TowerCue.VOLLEY, tower.loadingCount() > 1);
        hold(held, TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        hold(held, TowerCue.NUKE_LOADED, tower.nukeLoaded());
        hold(held, TowerCue.QUICK_LOAD, tower.quickLoads());
        return new TowerPose(Set.copyOf(held), 0, 0, shellsOf(tower.magazine().front(tower.loadingCount())),
                shellsOf(tower.loadableKinds()), List.of(), squat, false, coolDown <= 0f ? 1f : 1f - coolDown, 0);
    }

    /** A Mortar's pose on the tick itself, between none. */
    static TowerPose poseOf(MortarTower tower, int gameTime) {
        return poseOf(tower, gameTime, 0.0);
    }

    /** The anchors of a Mortar's barrel, which move only with its tier and the length of its barrel. */
    static TowerAnchors anchorsOf(MortarTower tower, int tier) {
        return TowerAnchors.of(TowerLook.MORTAR, tier, tower.reachesPastItsBase()
                ? TowerPose.idle().with(TowerCue.LONG_BARREL) : TowerPose.idle());
    }

    /**
     * The ticks since the shell (a volley's last) dropped into a Mortar's barrel: negative before it, and endless
     * while it stands ready.
     */
    static double ticksSinceLoaded(MortarTower tower) {
        float coolDown = tower.getCoolDownFraction();
        if (coolDown <= 0f) {
            return Double.POSITIVE_INFINITY;
        }
        return (1f - MortarPump.LOADED_AT - coolDown) * tower.reloadTicks();
    }

    private static List<LoadedShell> shellsOf(List<ShellKind> kinds) {
        LoadedShell[] shells = new LoadedShell[kinds.size()];
        for (int i = 0; i < shells.length; i++) {
            shells[i] = ProjectileFrameBuilder.loadedShellOf(kinds.get(i).look());
        }
        return List.of(shells);
    }

    /** An upgrade tier's colour role, for its perk icons; a tier above the last takes the last's. */
    public static Palette tierPaletteFor(int tier) {
        return TIER_PALETTES[Math.min(tier, TIER_PALETTES.length - 1)];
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
    private void sprite(Tower tower, TowerLook body, TowerPose pose) {
        this.sprite(tower, body, pose, 0.0);
    }

    private void sprite(Tower tower, TowerLook body, TowerPose pose, double headingRadians) {
        this.sprite(tower, body, pose, headingRadians, false);
    }

    /** {@code scanning}: a head with nothing to aim at, which scans slowly about its heading while it is awake. */
    private void sprite(Tower tower, TowerLook body, TowerPose pose, double headingRadians, boolean scanning) {
        UpgradeTree tree = tower.upgradeTree();
        TierRise rise = tower.tierRise();
        float lifeSeconds = this.lifeSeconds(tower);
        int tier = tree.highestOpenTier(tower, this.world);
        List<UpgradeNode> offered = tower.offeredUpgrades();
        TowerLife life = this.lives.of(tower, body, tier, tierWaiting(tower, tier));
        double heading = scanning
                ? headingRadians + life.wake() * SCAN_RADIANS * Math.sin(2 * Math.PI * lifeSeconds / SCAN_SECONDS)
                : headingRadians;
        this.draws.add(new TowerSpriteDraw(body, tier, pose, tower.getBoardX(),
                tower.getBoardY(), this.selection.isOn(tower), tower.getX(), tower.getY(), tower.getRangeReal(), tower.getMinimumRangeReal(),
                (float) heading, this.upgradeReady(offered),
                this.lives.progress(rise.ticksSince(this.gameTime, RISE_TICKS), RISE_TICKS),
                this.lives.progress(tower.ticksSincePlaced(this.gameTime, SETTLE_TICKS), SETTLE_TICKS), lifeSeconds, life));
    }

    /** Each tower sold, sinking into its footing; one not yet seen by a render pulse has not begun to sink. */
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
            if (gone < 1f) {
                Tower tower = departure.tower();
                going.add(PlacedDraw.of(new TowerDepartDraw(bodyLookOf(tower),
                        tower.upgradeTree().highestOpenTier(tower, this.world), tower.getX(), tower.getY(), gone),
                        tower.getY()));
            }
        }
        return going;
    }

    /** The wall clock {@code tower}'s own lights and idle motion run on. */
    private float lifeSeconds(Tower tower) {
        return lifeSeconds(tower, this.animationSeconds);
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

    /** {@code resting} is a head with nothing to aim at: awake, it scans slowly about its heading until it has. */
    private void aimed(Tower tower, TowerPose pose, TurretAim aim, boolean resting) {
        this.sprite(tower, bodyLookOf(tower), pose, aim.radiansAt(this.interpolationAlpha), resting);
    }

    public Void visitSniperTower(Tower tower, SniperTower sniper) {
        this.aimed(tower, poseOf(sniper), sniper.getTurretAim(), sniper.getCurrentTarget().isEmpty());
        return null;
    }

    /** The body takes the look of what the fork made it; a fork's top turns slowly on the tower's own clock. */
    public Void visitBurstTower(Tower tower, BurstTower burst) {
        TowerLook look = kindLookOf(burst);
        float lifeSeconds = this.lifeSeconds(tower);
        this.sprite(tower, look, BurstPoses.poseOf(burst, this.gameTime, lifeSeconds), BurstWorks.turnOf(look, lifeSeconds));
        return null;
    }

    /** While its shadow turns, the stone faces where the shadow falls. */
    public Void visitObeliskTower(Tower tower, ObeliskTower obelisk) {
        this.sprite(tower, kindLookOf(obelisk), poseOf(obelisk, this.gameTime),
                obelisk.isCastingShadow() ? obelisk.shadowRadians(this.interpolationAlpha) : 0.0);
        return null;
    }

    /** The lantern's lit side turns to the enemy its Spotlight holds. */
    public Void visitBeaconTower(Tower tower, BeaconTower beacon) {
        this.sprite(tower, TowerLook.BEACON, BeaconPoses.poseOf(beacon, this.gameTime, this.interpolationAlpha),
                BeaconPoses.headingOf(tower, beacon, this.lifeSeconds(tower)));
        return null;
    }

    public Void visitMortarTower(Tower tower, MortarTower mortar) {
        this.aimed(tower, poseOf(mortar, this.gameTime, this.interpolationAlpha), mortar.getTurretAim(), false);
        return null;
    }

    public Void visitAerieTower(Tower tower, AerieTower aerie) {
        this.sprite(tower, kindLookOf(aerie), poseOf(aerie, this.gameTime));
        return null;
    }

    /** The nozzle is drawn where it is turned, which aimed up the screen is aside from where its stream goes. */
    public Void visitScorcherTower(Tower tower, ScorcherTower scorcher) {
        StreamLook look = scorcher.streamLook();
        double heading = scorcher.getTurretAim().radiansAt(this.interpolationAlpha);
        this.sprite(tower, kindLookOf(look), poseOf(scorcher, look, heading),
                ScorcherWorks.drawnHeading(heading, look.dragonsBreath()));
        return null;
    }
}
