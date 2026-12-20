package td.ui.tower;

import td.tower.NodeBought;
import td.tower.Tower;
import td.tower.upgrade.UpgradeTier;
import td.ui.paint.MomentLength;
import td.ui.paint.Wind;
import td.ui.render.TowerLife;
import td.ui.render.TowerLook;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * What every tower shows of its life in one frame, derived from what the domain stamped: how awake the wave has made
 * it, how hard it is jammed, what the Beacons' lights show on it, a node's glint and a pick's change, whether its next
 * tier is near, and the wind; and how far a moment has run on this frame's clock.
 */
final class TowerLives {

    /** A tower wakes as a wave starts and falls asleep as one ends over this long, neighbours a step apart. */
    private static final int WAKE_TICKS = MomentLength.LONG.ticks();
    private static final int RIPPLE_STEPS = 8;
    private static final int RIPPLE_TICKS = Math.max(1, MomentLength.FLICKER.ticks() / 2);
    /** A node's glint, and a pick's change of look, run this long. */
    private static final int GLINT_TICKS = MomentLength.LONG.ticks();
    /** A tower this far toward its next tier's XP has that tier near. */
    private static final float NEAR_SHARE = 0.8f;

    private final GameWorld world;
    private final int gameTime;
    private final double interpolationAlpha;
    private final double animationSeconds;
    private final BeaconPoses lights;

    TowerLives(GameWorld world, int gameTime, double interpolationAlpha, double animationSeconds, BeaconPoses lights) {
        this.world = world;
        this.gameTime = gameTime;
        this.interpolationAlpha = interpolationAlpha;
        this.animationSeconds = animationSeconds;
        this.lights = lights;
    }

    /**
     * What {@code tower}, wearing {@code body} at {@code tier}, shows of its life: how awake the wave clock has made
     * it, how hard it is jammed, whether a Beacon lights it, teaches it or shelters it and how far it has answered the
     * Beacon's pulse, the glint of a node it bought and the change of look a pick made, whether its next tier is near,
     * the wind where it stands, and whether a tier it opened waits ({@code tierWaiting}).
     */
    TowerLife of(Tower tower, TowerLook body, int tier, boolean tierWaiting) {
        int scale = this.world.level().board().scale();
        BeaconPoses.LitBy light = this.lights.on(tower);
        TowerLife rest = TowerLife.awake().withWake(this.wakeOf(tower))
                .withJam(tower.disruptionStrength(), tower.isBlinded())
                .withLight(this.lights.lights(tower), light.answer(), light.taught(), light.sanctuary())
                .withNextTierNear(nextTierNear(tower, tier))
                .withWind(Wind.at(tower.getX() / scale, tower.getY() / scale, this.animationSeconds))
                .withTierWaiting(tierWaiting);
        return tower.nodeBought().map(bought -> this.withNode(rest, tower, body, bought)).orElse(rest);
    }

    /**
     * How awake the wave clock has made {@code tower}: it wakes as a wave starts and falls asleep as one ends, a step
     * after or before its neighbours, so a row of towers wakes as a ripple, never as one. Ice puts it to sleep.
     */
    private float wakeOf(Tower tower) {
        float iced = TowerFrost.grown(this.world, tower, this.gameTime, this.interpolationAlpha);
        if (iced > 0f) {
            return 1f - iced;
        }
        int ripple = TowerSpriteFrameBuilder.seedOf(tower) % RIPPLE_STEPS * RIPPLE_TICKS;
        OptionalInt sinceEnd = this.world.waves().ticksSinceWaveEnded(this.gameTime);
        if (sinceEnd.isEmpty()) {
            return this.ramp(this.world.waves().tickOfWave(this.gameTime) - ripple, WAKE_TICKS);
        }
        return 1f - this.ramp(sinceEnd.getAsInt() - ripple, WAKE_TICKS);
    }

    /** How far {@code tower} has settled into the calm between waves, 0..1: never while ice holds it. */
    float calmOf(Tower tower) {
        return TowerFrost.grown(this.world, tower, this.gameTime, this.interpolationAlpha) > 0f ? 0f : 1f - this.wakeOf(tower);
    }

    /** How far a moment {@code ticks} in has run over {@code window}, 0..1; 0 before it begins. */
    float ramp(int ticks, int window) {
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
        TowerLook base = TowerBodyLooks.lookFor(tower.getType());
        Optional<TowerLook> changedFrom = pick && body != base && tower.upgradeTree().isForkSide(bought.node())
                ? Optional.of(base) : Optional.empty();
        return rest.withGlint(glint, partOf(bought.kind())).withChange(pick ? glint : 1f, changedFrom);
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

    /** How far a moment that began {@code ticks} ago has run, 0..1; 1 when it is over or never began. */
    float progress(OptionalInt ticks, int window) {
        return ticks.isPresent() ? Math.min(1f, (ticks.getAsInt() + (float) this.interpolationAlpha) / window) : 1f;
    }
}
