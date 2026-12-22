package td.ui.tower;

import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.Tower;
import td.tower.mortar.BlastMark;
import td.tower.mortar.MortarScene;
import td.tower.mortar.MortarTower;
import td.tower.mortar.PlaneMark;
import td.ui.being.BeingPoint;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.BlastDraw;
import td.ui.render.BlastGroundDraw;
import td.ui.render.BlastLook;
import td.ui.render.FootDustDraw;
import td.ui.render.MuzzleBlastDraw;
import td.ui.render.PlaneDraw;
import td.ui.render.PlaneShadowDraw;
import td.ui.render.PumpSteamDraw;
import td.ui.render.ShellCarryDraw;
import td.ui.render.TowerPose;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Builds what a Mortar shows: each blast as it goes off, the enemies a Napalm blast sets alight, the Nukes that may
 * light the board, and the Strider's moments round its body.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class MortarEffectFrameBuilder {

    /**
     * How long each blast is drawn, in ticks: a Normal's burst or a flare's flash, quickly gone; a Heavy's fireball; a
     * concussion's one hard wave; a payload's burst, settling into the ground it leaves; a nuke's mushroom cloud for as long
     * as its mark stays; an aftershock's fire, up out of the ground and down again.
     */
    private static final int NORMAL_BLAST_TICKS = MomentLength.SHORT.ticks();
    private static final int HEAVY_BLAST_TICKS = MomentLength.LONG.ticks();
    private static final int CONCUSSION_BLAST_TICKS = MomentLength.BEAT.ticks();
    private static final int PAYLOAD_BLAST_TICKS = MomentLength.SLOW.ticks();
    private static final int NUKE_BLAST_TICKS = MomentLength.LINGER.ticks();
    private static final int AFTERSHOCK_TICKS = MomentLength.BEAT.ticks();
    /** The dust at a Strider's feet from the slam, and a puff of steam off its pump, in ticks. */
    private static final int FOOT_DUST_TICKS = MomentLength.BLINK.ticks();
    private static final int PUMP_STEAM_TICKS = MomentLength.BLINK.ticks();
    /**
     * A Napalm blast's heat on what it catches: the share of the blast its flash lasts, how hot it settles and how much
     * hotter its rim flashes at most (white, never the blue past it: a Napalm is fire, not a soul's), and how strong a
     * flash still licks flames round it.
     */
    private static final float NAPALM_FLASH_SHARE = 0.3f;
    private static final float NAPALM_SETTLED_HEAT = 0.1f;
    private static final float NAPALM_FLASH_HEAT = 2f / 3f - NAPALM_SETTLED_HEAT;
    private static final float NAPALM_LICKING_FLASH = 0.3f;
    /** An Air Strike's plane from wingtip to wingtip, in cells. */
    private static final float PLANE_SPAN_CELLS = 1.7f;

    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;
    private final EnemyFrameBuilder.HeatSources heat;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final List<NukeFlash> flashes = new ArrayList<>();
    private final Map<Vec2, List<BeingPoint>> mouths = new LinkedHashMap<>();

    MortarEffectFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world, EnemyFrameBuilder.HeatSources heat) {
        this.frame = frame;
        this.world = world;
        this.heat = heat;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
    }

    /** Each blast that just went off, and each Nuke still showing; the shell is a projectile. */
    void add(Tower tower, MortarTower kind) {
        MortarScene mortar = kind.scene();
        for (BlastMark mark : mortar.getBlastMarks()) {
            if (mark.tremor().isPresent() && !mark.isAftershock()) {
                this.show(mark, BlastLook.TREMOR, tremorTicks(mark.tremor().get()));
            }
            BlastLook look = blastLookOf(mark);
            this.show(mark, look, blastTicks(look));
        }
        this.mouths(tower, mortar);
        this.shellCarry(tower, mortar);
        this.stride(tower, mortar);
        Optional<PlaneMark> plane = mortar.plane();
        if (plane.isPresent()) {
            this.plane(plane.get());
        }
    }

    /**
     * An Air Strike's plane where it flies between ticks, over its shadow. Over the board's near edge its shadow is on
     * the board while it is drawn high above, so there it comes in and goes out of sight rather than at once.
     */
    private void plane(PlaneMark plane) {
        float t = (float) this.interpolationAlpha;
        float x = (float) (plane.from().x() + (plane.at().x() - plane.from().x()) * t);
        float y = (float) (plane.from().y() + (plane.at().y() - plane.from().y()) * t);
        float high = PlaneDraw.HIGH_CELLS * this.scale;
        double across = Math.abs(Math.sin(plane.heading()));
        float shown = across == 0 ? 1f
                : (float) Math.clamp((this.world.getBoard().pixelHeight() - y) / across / high, 0, 1);
        float span = PLANE_SPAN_CELLS * this.scale;
        this.frame.addAt(new PlaneShadowDraw(x, y, (float) plane.heading(), span), y);
        this.frame.addAt(new PlaneDraw(x, y, (float) plane.heading(), span, high, shown), y);
    }

    /** {@code mark} as {@code look}, while the {@code lasts} ticks it is drawn for run. */
    private void show(BlastMark mark, BlastLook look, float lasts) {
        float progress = (this.gameTime - mark.startedAtTick() + (float) this.interpolationAlpha) / lasts;
        if (progress < 0f || progress >= 1f) {
            return;
        }
        this.detonation(mark, look, progress);
        if (look == BlastLook.NAPALM) {
            catchFire(mark, progress, this.world.enemies().getEnemies(), this.heat);
        }
        if (look == BlastLook.NUKE) {
            this.whiteOut(mark);
        }
    }

    /** How long a tremor is drawn: to the burst, and a little on under it. */
    private static float tremorTicks(BlastMark.Tremor tremor) {
        return (float) ((tremor.burstsAtTick() - tremor.landedAtTick()) / BlastLook.TREMOR_BURSTS);
    }

    /**
     * The Strider's moments round its body: the spit at its mouth and the dust at its feet as each shell leaves, and
     * the steam off its pump as the pump ends.
     */
    private void stride(Tower tower, MortarScene mortar) {
        OptionalInt shot = mortar.ticksSinceFired(this.gameTime, MortarPoses.MUZZLE_SMOKE_TICKS - 1);
        float steam = this.pumpSteam(mortar);
        if (shot.isEmpty() && steam < 0f) {
            return;
        }
        int tier = Math.clamp(tower.upgradeTree().highestOpenTier(tower, this.world), 0, WorkPose.TIERS - 1);
        float wind = this.frame.windOver(tower);
        if (shot.isPresent()) {
            int since = shot.getAsInt();
            MortarBattery.Barrel barrel = MortarPoses.firingOf(mortar, tier, mortar.firedFrom());
            BeingPoint mouth = barrel.mouthAt(mortar.getTurretAim().radiansAt(this.interpolationAlpha));
            this.frame.add(new MuzzleBlastDraw((float) (tower.getX() + mouth.x() * this.scale),
                    (float) (tower.getY() + (mouth.y() - TowerAnchors.LIFT * mouth.z()) * this.scale), this.scale,
                    (float) barrel.wide(),
                    this.frame.progressOf(since, MortarPoses.MUZZLE_SMOKE_TICKS), wind));
            if (since >= 1 && since <= FOOT_DUST_TICKS) {
                this.frame.add(new FootDustDraw(tier, tower.getX(), tower.getY(), this.scale,
                        this.frame.progressOf(since - 1, FOOT_DUST_TICKS), wind));
            }
        }
        if (steam >= 0f) {
            BeingPoint rod = MortarStrider.pumpTopAt(tier);
            this.frame.add(new PumpSteamDraw((float) (tower.getX() + rod.x() * this.scale),
                    (float) (tower.getY() + (rod.y() - TowerAnchors.LIFT * rod.z()) * this.scale), this.scale, steam, wind));
        }
    }

    /** How far through the puff of steam as the pump ends a Mortar is, or below zero for none. */
    private float pumpSteam(MortarScene mortar) {
        double since = MortarPoses.ticksSinceLoaded(mortar) + this.interpolationAlpha;
        return since >= 0 && since < PUMP_STEAM_TICKS ? (float) (since / PUMP_STEAM_TICKS) : -1f;
    }

    /** Where {@code mortar}'s mouths lie whichever way it points, in the order they fire, in board pixels. */
    private void mouths(Tower tower, MortarScene mortar) {
        int tier = Math.clamp(tower.upgradeTree().highestOpenTier(tower, this.world), 0, WorkPose.TIERS - 1);
        List<BeingPoint> mouths = new ArrayList<>(mortar.loadingCount());
        for (int i = 0; i < mortar.loadingCount(); i++) {
            BeingPoint mouth = MortarPoses.firingOf(mortar, tier, i).mouthAt(0);
            mouths.add(new BeingPoint(mouth.x() * this.scale, mouth.y() * this.scale,
                    TowerAnchors.LIFT * mouth.z() * this.scale));
        }
        this.mouths.put(new Vec2(tower.getX(), tower.getY()), List.copyOf(mouths));
    }

    Map<Vec2, List<BeingPoint>> mouths() {
        return this.mouths;
    }

    /** Whether a volley's last shell left only after the first of the next would have been lifted, so it is never seen half way. */
    private boolean volleyOutran(MortarScene mortar, float reload) {
        double lifted = (reload - MortarPump.VOLLEY_LIFT) * mortar.reloadTicks();
        return mortar.loadingCount() > 1 && reload < MortarPump.VOLLEY_SHARE && lifted > 0
                && mortar.ticksSinceFired(this.gameTime, (int) Math.ceil(lifted)).isPresent();
    }

    /** The shell being carried from its crate or case into the barrel while it reloads, once its volley is out. */
    private void shellCarry(Tower tower, MortarScene mortar) {
        float coolDown = mortar.getCoolDownFraction();
        if (coolDown <= 0f || !mortar.stillInTheBarrels().isEmpty() || this.volleyOutran(mortar, 1f - coolDown)) {
            return;
        }
        TowerPose pose = MortarPoses.poseOf(mortar, this.gameTime);
        int tier = Math.clamp(tower.upgradeTree().highestOpenTier(tower, this.world), 0, WorkPose.TIERS - 1);
        this.frame.add(new ShellCarryDraw(tier, tower.getX(), tower.getY(), this.scale, pose,
                (float) mortar.getTurretAim().radiansAt(this.interpolationAlpha)));
    }

    /** The detonation a blast goes off in, a Heavy's as its pick marks it; a flare goes off as a Normal shell. */
    private static BlastLook blastLookOf(BlastMark mark) {
        if (mark.isAftershock()) {
            return BlastLook.AFTERSHOCK;
        }
        return switch (mark.look()) {
            case NORMAL, FLARE -> BlastLook.NORMAL;
            case HEAVY -> switch (mark.rider()) {
                case NONE -> BlastLook.HEAVY;
                case SHRAPNEL -> BlastLook.SHRAPNEL;
                case CONCUSSION -> BlastLook.CONCUSSION;
            };
            case NAPALM -> BlastLook.NAPALM;
            case TAR -> BlastLook.TAR;
            case CRYO -> BlastLook.CRYO;
            case NUKE -> BlastLook.NUKE;
        };
    }

    /** How long {@code look} is drawn; a tremor has no length of its own ({@link #tremorTicks}). */
    private static int blastTicks(BlastLook look) {
        return switch (look) {
            case NORMAL -> NORMAL_BLAST_TICKS;
            case HEAVY, SHRAPNEL -> HEAVY_BLAST_TICKS;
            case CONCUSSION -> CONCUSSION_BLAST_TICKS;
            case NAPALM, TAR, CRYO -> PAYLOAD_BLAST_TICKS;
            case NUKE -> NUKE_BLAST_TICKS;
            case TREMOR, AFTERSHOCK -> AFTERSHOCK_TICKS;
        };
    }

    /**
     * What a detonation lays on the ground and what it throws up; a tremor only lies. An aftershock takes the seed of the shell
     * before it, so the ground bursts where it cracked.
     */
    private void detonation(BlastMark mark, BlastLook look, float progress) {
        int landed = mark.tremor().isPresent() ? mark.tremor().get().landedAtTick() : mark.startedAtTick();
        int seed = landed * 31 + (int) mark.at().x() * 7 + (int) mark.at().y() * 13;
        BlastDraw blast = new BlastDraw(look, (float) mark.at().x(), (float) mark.at().y(), mark.core(),
                mark.edge(), progress, this.scale, seed);
        this.frame.addAt(new BlastGroundDraw(blast), blast.y());
        if (look != BlastLook.TREMOR) {
            this.frame.addAt(blast, blast.y());
        }
    }

    /**
     * Sets every enemy within a Napalm blast's edge burning, {@code progress} through the blast: its rim flashes hot as
     * the blast goes off, flames licking round it, and cools as the blast settles.
     */
    static void catchFire(BlastMark mark, float progress, EnemyMob[] enemies, EnemyFrameBuilder.HeatSources heat) {
        float flash = Math.max(0f, 1f - progress / NAPALM_FLASH_SHARE);
        float x = (float) mark.at().x();
        float y = (float) mark.at().y();
        for (EnemyMob enemy : enemies) {
            if (Math.hypot(enemy.getX() - x, enemy.getY() - y) <= mark.edge()) {
                heat.add(enemy, NAPALM_SETTLED_HEAT + NAPALM_FLASH_HEAT * flash, x, y, false, flash > NAPALM_LICKING_FLASH);
            }
        }
    }

    /**
     * A Nuke that may light the board, every frame it shows: the board's light clock tells the first frame from the
     * rest, and how much light it gives.
     */
    private void whiteOut(BlastMark mark) {
        this.flashes.add(new NukeFlash((float) mark.at().x(), (float) mark.at().y(), mark.startedAtTick()));
    }

    /** The Nukes showing this frame. */
    List<NukeFlash> nukeFlashes() {
        return this.flashes;
    }
}
