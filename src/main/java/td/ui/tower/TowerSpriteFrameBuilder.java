package td.ui.tower;

import td.tower.Departure;
import td.tower.NodeBought;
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
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.ui.paint.MomentLength;
import td.ui.paint.Wind;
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
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Describes each tower: its look, the tier its foundation shows, the pose its moving part is in, where its head aims,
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
    /** A tower wakes as a wave starts and falls asleep as one ends over this long, neighbours a step apart. */
    private static final int WAKE_TICKS = MomentLength.LONG.ticks();
    private static final int RIPPLE_STEPS = 8;
    private static final int RIPPLE_TICKS = Math.max(1, MomentLength.FLICKER.ticks() / 2);
    /** A node's glint, and a pick's change of look, run this long. */
    private static final int GLINT_TICKS = MomentLength.LONG.ticks();
    /** A tower sold sinks away over this long. */
    private static final int DEPART_TICKS = MomentLength.BEAT.ticks();
    /** A missile leaving throws an Aerie's tip back for this long. */
    private static final int LAUNCH_TICKS = MomentLength.BEAT.ticks();
    /** A tower this far toward its next tier's XP has that tier near. */
    private static final float NEAR_SHARE = 0.8f;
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

    public TowerSpriteFrameBuilder(GameWorld world, TowerSelection selection, int gameTime, double interpolationAlpha,
            double animationSeconds) {
        this.world = world;
        this.selection = selection;
        this.gameTime = gameTime;
        this.interpolationAlpha = interpolationAlpha;
        this.animationSeconds = animationSeconds;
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

    /** A Beacon's lantern: whiter in Daylight, and a pane for each tower type its light holds while it reads them. */
    static TowerPose poseOf(BeaconTower tower) {
        TowerPose pose = TowerPose.idle().with(TowerCue.DAYLIGHT, tower.givesDaylight());
        if (!tower.readsTowerTypes()) {
            return pose;
        }
        // A loop rather than a distinct stream, which builds a hash set for every Beacon in every frame.
        List<TowerLook> panes = new ArrayList<>();
        for (Tower lit : tower.litTowers()) {
            TowerLook look = bodyLookOf(lit);
            if (!panes.contains(look)) {
                panes.add(look);
            }
        }
        return pose.withPanes(panes);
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

    /** Whether {@code tower} can buy an upgrade now. */
    private boolean upgradeReady(Tower tower) {
        List<UpgradeNode> offered = tower.offeredUpgrades();
        for (int i = 0; i < offered.size(); i++) {
            if (this.world.economy().canPay(offered.get(i).price())) {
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
        UpgradeTree tree = tower.upgradeTree();
        TierRise rise = tower.tierRise();
        float lifeSeconds = this.lifeSeconds(tower);
        int tier = tree.highestOpenTier(tower, this.world);
        this.draws.add(new TowerSpriteDraw(body, tier, pose, tower.getBoardX(),
                tower.getBoardY(), this.selection.isOn(tower), tower.getX(), tower.getY(), tower.getRangeReal(), tower.getMinimumRangeReal(),
                (float) headingRadians, this.upgradeReady(tower), rise.from(),
                this.progress(rise.ticksSince(this.gameTime, RISE_TICKS), RISE_TICKS),
                this.progress(tower.ticksSincePlaced(this.gameTime, SETTLE_TICKS), SETTLE_TICKS), lifeSeconds,
                this.lifeOf(tower, body, tier)));
    }

    /**
     * What {@code tower}, wearing {@code body} at {@code tier}, shows of its life: how awake the wave clock has made
     * it, how hard it is jammed, the glint of a node it bought and the change of look a pick made, whether its next
     * tier is near, and the wind where it stands.
     */
    private TowerLife lifeOf(Tower tower, TowerLook body, int tier) {
        int scale = this.world.level().board().scale();
        TowerLife rest = new TowerLife(this.wakeOf(tower), tower.disruptionStrength(), tower.isBlinded(), false, 1f, 1f,
                TowerLife.GlintPart.FOOTING, 1f, Optional.empty(), nextTierNear(tower, tier),
                Wind.at(tower.getX() / scale, tower.getY() / scale, this.animationSeconds));
        return tower.nodeBought().map(bought -> this.withNode(rest, tower, body, bought)).orElse(rest);
    }

    /**
     * How awake the wave clock has made {@code tower}: it wakes as a wave starts and falls asleep as one ends, a step
     * after or before its neighbours, so a row of towers wakes as a ripple, never as one.
     */
    private float wakeOf(Tower tower) {
        int ripple = seedOf(tower) % RIPPLE_STEPS * RIPPLE_TICKS;
        OptionalInt sinceEnd = this.world.waves().ticksSinceWaveEnded(this.gameTime);
        if (sinceEnd.isEmpty()) {
            return this.ramp(this.world.waves().tickOfWave(this.gameTime) - ripple, WAKE_TICKS);
        }
        return 1f - this.ramp(sinceEnd.getAsInt() - ripple, WAKE_TICKS);
    }

    /** How far a moment {@code ticks} in has run over {@code window}, 0..1; 0 before it begins. */
    private float ramp(int ticks, int window) {
        return Math.clamp((ticks + (float) this.interpolationAlpha) / window, 0f, 1f);
    }

    /** {@code rest} with the moment of the node {@code tower} bought last, while it runs. */
    private TowerLife withNode(TowerLife rest, Tower tower, TowerLook body, NodeBought bought) {
        OptionalInt since = bought.ticksSince(this.gameTime, GLINT_TICKS);
        if (since.isEmpty()) {
            return rest;
        }
        float glint = this.progress(since, GLINT_TICKS);
        boolean pick = bought.kind() == NodeBought.Kind.PICK;
        TowerLook base = lookFor(tower.getType());
        Optional<TowerLook> changedFrom = pick && body != base && tower.upgradeTree().isForkSide(bought.node())
                ? Optional.of(base) : Optional.empty();
        return new TowerLife(rest.wake(), rest.drained(), rest.blinded(), rest.lit(), rest.answer(), glint,
                partOf(bought.kind()), pick ? glint : 1f, changedFrom, rest.nextTierNear(), rest.wind());
    }

    /** The part a node's glint runs over: a tier's step the footing, a pick the head, a mechanic the lamp. */
    private static TowerLife.GlintPart partOf(NodeBought.Kind kind) {
        return switch (kind) {
            case TIER -> TowerLife.GlintPart.FOOTING;
            case PICK -> TowerLife.GlintPart.HEAD;
            case MECHANIC -> TowerLife.GlintPart.LAMP;
            case NODE -> TowerLife.GlintPart.BODY;
        };
    }

    /** Whether {@code tower}, open to {@code tier}, has most of the XP of the tier after it. */
    private static boolean nextTierNear(Tower tower, int tier) {
        List<UpgradeTier> tiers = tower.upgradeTree().tiers();
        return tier + 1 < tiers.size() && tower.experience().xp() >= tiers.get(tier + 1).xp() * NEAR_SHARE;
    }

    /** Each tower sold, sinking into its footing; one not yet seen by a tick has not begun to sink. */
    public List<PlacedDraw> departures() {
        List<Departure> departed = this.world.towers().departed();
        if (departed.isEmpty()) {
            return List.of();
        }
        List<PlacedDraw> going = new ArrayList<>(departed.size());
        for (Departure departure : departed) {
            OptionalInt at = departure.atTick();
            float gone = at.isPresent() ? this.ramp(this.gameTime - at.getAsInt(), DEPART_TICKS) : 0f;
            if (gone < 1f) {
                Tower tower = departure.tower();
                going.add(PlacedDraw.of(new TowerDepartDraw(bodyLookOf(tower),
                        tower.upgradeTree().highestOpenTier(tower, this.world), tower.getX(), tower.getY(), gone),
                        tower.getY()));
            }
        }
        return going;
    }

    /** How far a moment that began {@code ticks} ago has run, 0..1; 1 when it is over or never began. */
    private float progress(OptionalInt ticks, int window) {
        return ticks.isPresent() ? Math.min(1f, (ticks.getAsInt() + (float) this.interpolationAlpha) / window) : 1f;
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

    /** {@code resting} is a head with nothing to aim at: it scans slowly about its heading until it has. */
    private void aimed(Tower tower, TowerPose pose, TurretAim aim, boolean resting) {
        double scan = resting ? SCAN_RADIANS * Math.sin(2 * Math.PI * this.lifeSeconds(tower) / SCAN_SECONDS) : 0.0;
        this.sprite(tower, bodyLookOf(tower), pose, aim.radiansAt(this.interpolationAlpha) + scan);
    }

    public Void visitSniperTower(Tower tower, SniperTower sniper) {
        this.aimed(tower, poseOf(sniper), sniper.getTurretAim(), sniper.getCurrentTarget().isEmpty());
        return null;
    }

    /** The body takes the look of what the fork made it; a fork's top turns slowly on the tower's own clock. */
    public Void visitBurstTower(Tower tower, BurstTower burst) {
        TowerLook look = kindLookOf(burst);
        this.sprite(tower, look, BurstPoses.poseOf(burst, this.gameTime), BurstWorks.turnOf(look, this.lifeSeconds(tower)));
        return null;
    }

    /** While its shadow turns, the stone faces where the shadow falls. */
    public Void visitObeliskTower(Tower tower, ObeliskTower obelisk) {
        this.sprite(tower, kindLookOf(obelisk), poseOf(obelisk, this.gameTime),
                obelisk.isCastingShadow() ? obelisk.shadowRadians(this.interpolationAlpha) : 0.0);
        return null;
    }

    public Void visitBeaconTower(Tower tower, BeaconTower beacon) {
        this.sprite(tower, TowerLook.BEACON, poseOf(beacon));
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
