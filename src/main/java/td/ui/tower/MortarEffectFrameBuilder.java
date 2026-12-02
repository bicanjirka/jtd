package td.ui.tower;

import td.enemy.EnemyMob;
import td.projectile.ShellLook;
import td.tower.Tower;
import td.tower.mortar.BlastMark;
import td.tower.mortar.MortarTower;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.BlastDraw;
import td.ui.render.BlastGroundDraw;
import td.ui.render.BlastLook;
import td.ui.render.BoardLightDraw;
import td.ui.render.EffectLook;
import td.ui.render.FootDustDraw;
import td.ui.render.MuzzleBlastDraw;
import td.ui.render.PumpSteamDraw;
import td.ui.render.RingDraw;
import td.ui.render.ShellCarryDraw;
import td.ui.render.TowerCue;
import td.ui.render.TowerPose;
import td.ui.render.TracerDraw;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Builds what a Mortar shows: each blast as it goes off, the enemies a Napalm blast sets alight, a nuke's flash over the
 * board, and the Strider's moments round its body.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class MortarEffectFrameBuilder {

    private static final float BLAST_CORE_RING_ALPHA = 0.7f;
    private static final float BLAST_EDGE_RING_ALPHA = 0.3f;
    /** A Heavy's fragments: how many fly out, how long each streak is as a share of the edge, and how thick. */
    private static final int BLAST_FRAGMENTS = 8;
    private static final float FRAGMENT_SHARE = 0.25f;
    private static final float FRAGMENT_STROKE_CELLS = 0.05f;
    /**
     * How long each blast is drawn, in ticks: a Normal's burst or a flare's flash, a Heavy's brief fireball, a payload's burst,
     * a nuke's mushroom cloud for as long as its mark stays; and the first ticks of a nuke, which whiten the board.
     */
    private static final int FLASH_BLAST_TICKS = MomentLength.QUICK.ticks();
    private static final int HEAVY_BLAST_TICKS = MomentLength.SHORT.ticks();
    private static final int PAYLOAD_BLAST_TICKS = MomentLength.LONG.ticks();
    private static final int NUKE_BLAST_TICKS = MomentLength.LINGER.ticks();
    private static final int NUKE_WHITEOUT_TICKS = MomentLength.QUICK.ticks();
    /** A cocked mortar waiting for a target hisses about this often. */
    private static final int HISS_TICKS = Math.round(1.5f * TickRate.TICKS_PER_SECOND);
    /**
     * A Napalm blast's heat on what it catches: the share of the blast its flash lasts, how hot its rim flashes at most and
     * how hot it settles, and how strong a flash still licks flames round it.
     */
    private static final float NAPALM_FLASH_SHARE = 0.45f;
    private static final float NAPALM_FLASH_HEAT = 0.8f;
    private static final float NAPALM_SETTLED_HEAT = 0.1f;
    private static final float NAPALM_LICKING_FLASH = 0.3f;

    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;
    private final EnemyFrameBuilder.HeatSources heat;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final List<BoardLightDraw> flashes = new ArrayList<>();

    MortarEffectFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world, EnemyFrameBuilder.HeatSources heat) {
        this.frame = frame;
        this.world = world;
        this.heat = heat;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
    }

    /** Each blast that just went off, the strongest nuke's flash over the board; the shell is a projectile. */
    void add(Tower tower, MortarTower mortar) {
        for (BlastMark mark : mortar.getBlastMarks()) {
            float ticks = this.gameTime - mark.startedAtTick() + (float) this.interpolationAlpha;
            BlastLook look = blastLookOf(mark);
            float progress = ticks / blastTicks(look);
            if (progress < 0f || progress >= 1f) {
                continue;
            }
            this.detonation(mark, look, progress);
            if (look == BlastLook.NAPALM) {
                catchFire(mark, progress, this.world.enemies().getEnemies(), this.heat);
            }
            if (mark.look() == ShellLook.NUKE && ticks < NUKE_WHITEOUT_TICKS) {
                this.whiteOut(mark, 1f - ticks / NUKE_WHITEOUT_TICKS);
            }
        }
        this.shellCarry(tower, mortar);
        this.stride(tower, mortar);
    }

    /**
     * The Strider's moments round its body: the spit at its mouth and the dust at its feet as each shell leaves, and
     * the steam off its pump as the pump ends and, now and then, while it waits cocked.
     */
    private void stride(Tower tower, MortarTower mortar) {
        OptionalInt shot = mortar.ticksSinceFired(this.gameTime, TowerMomentArt.MUZZLE_SMOKE_TICKS - 1);
        float steam = this.pumpSteam(tower, mortar);
        if (shot.isEmpty() && steam < 0f) {
            return;
        }
        int tier = Math.clamp(tower.upgradeTree().highestOpenTier(tower, this.world), 0, TowerFoundations.TIERS - 1);
        TowerPose pose = TowerPose.idle().withBeat(TowerSpriteFrameBuilder.strideOf(mortar, this.gameTime))
                .with(TowerCue.LONG_BARREL, mortar.reachesPastItsBase());
        if (shot.isPresent()) {
            int since = shot.getAsInt();
            double[] mouth = MortarFoundation.mortarMouth(tier, pose);
            this.frame.add(new MuzzleBlastDraw((float) (tower.getX() + mouth[0] * this.scale),
                    (float) (tower.getY() + (mouth[1] - TowerFoundations.LIFT * mouth[2]) * this.scale), this.scale,
                    this.frame.progressOf(since, TowerMomentArt.MUZZLE_SMOKE_TICKS)));
            if (since >= 1 && since <= TowerMomentArt.FOOT_DUST_TICKS) {
                this.frame.add(new FootDustDraw(tier, tower.getX(), tower.getY(), this.scale,
                        this.frame.progressOf(since - 1, TowerMomentArt.FOOT_DUST_TICKS)));
            }
        }
        if (steam >= 0f) {
            double[] pump = MortarFoundation.mortarPump(tier, pose);
            this.frame.add(new PumpSteamDraw((float) (tower.getX() + pump[0] * this.scale),
                    (float) (tower.getY() + (pump[1] - TowerFoundations.LIFT * pump[2]) * this.scale), this.scale,
                    steam));
        }
    }

    /**
     * How far through a puff of steam a Mortar's pump is, or below zero for none: one as the pump ends, and while it
     * stands ready a hiss every so often, its own beat from its seed.
     */
    private float pumpSteam(Tower tower, MortarTower mortar) {
        double loaded = TowerSpriteFrameBuilder.ticksSinceLoaded(mortar);
        if (Double.isFinite(loaded)) {
            double since = loaded + this.interpolationAlpha - (MortarFoundation.STRIDE_PUMP_TICKS - 1);
            return since >= 0 && since < TowerMomentArt.PUMP_STEAM_TICKS
                    ? (float) (since / TowerMomentArt.PUMP_STEAM_TICKS) : -1f;
        }
        int beat = Math.floorMod(this.gameTime + TowerSpriteFrameBuilder.seedOf(tower), HISS_TICKS);
        return beat < TowerMomentArt.PUMP_STEAM_TICKS ? this.frame.progressOf(beat, TowerMomentArt.PUMP_STEAM_TICKS) : -1f;
    }

    /** The shell being carried from the rack into the muzzle while it reloads, once the shot's frames are over. */
    private void shellCarry(Tower tower, MortarTower mortar) {
        float coolDown = mortar.getCoolDownFraction();
        if (coolDown <= 0f
                || mortar.ticksSinceFired(this.gameTime, MortarFoundation.STRIDE_SHOT_FRAMES - 1).isPresent()) {
            return;
        }
        TowerPose pose = TowerSpriteFrameBuilder.poseOf(mortar, this.gameTime);
        int tier = Math.clamp(tower.upgradeTree().highestOpenTier(tower, this.world), 0, TowerFoundations.TIERS - 1);
        this.frame.add(new ShellCarryDraw(tier, pose.has(TowerCue.LONG_BARREL), tower.getX(), tower.getY(), this.scale,
                1f - coolDown, pose.has(TowerCue.VOLLEY), pose.stock(), pose.load()));
    }

    /** The detonation a blast goes off in, a Heavy's as its pick marks it; a flare goes off as a Normal shell. */
    private static BlastLook blastLookOf(BlastMark mark) {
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

    private static int blastTicks(BlastLook look) {
        return switch (look) {
            case NORMAL -> FLASH_BLAST_TICKS;
            case HEAVY, SHRAPNEL, CONCUSSION -> HEAVY_BLAST_TICKS;
            case NAPALM, TAR, CRYO -> PAYLOAD_BLAST_TICKS;
            case NUKE -> NUKE_BLAST_TICKS;
        };
    }

    /**
     * A shell's own detonation; a Normal's keeps the rings of its reach round it, and a Heavy with shrapnel throws
     * fragments out over it.
     */
    private void detonation(BlastMark mark, BlastLook look, float progress) {
        int seed = mark.startedAtTick() * 31 + (int) mark.at().x() * 7 + (int) mark.at().y() * 13;
        if (look == BlastLook.NORMAL) {
            this.blastRings(mark, progress);
        }
        BlastDraw blast = new BlastDraw(look, (float) mark.at().x(), (float) mark.at().y(), mark.core(), mark.edge(),
                progress, this.scale, seed);
        this.frame.addAt(new BlastGroundDraw(blast), blast.y());
        this.frame.addAt(blast, blast.y());
        if (look == BlastLook.SHRAPNEL) {
            this.fragments(mark, progress * blastTicks(look) / FLASH_BLAST_TICKS);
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

    /** A nuke's flash over the whole board. */
    private void whiteOut(BlastMark mark, float strength) {
        this.flashes.add(new BoardLightDraw((float) mark.at().x(), (float) mark.at().y(), strength));
    }

    /** A nuke's flash whitening the board, while one is going off; of two at once, the stronger shows. */
    Optional<BoardLightDraw> boardFlash() {
        return this.flashes.stream().max(Comparator.comparingDouble(BoardLightDraw::strength));
    }

    /** A white ring round a blast's full-damage core, a fainter one round its edge. */
    private void blastRings(BlastMark mark, float progress) {
        float fade = 1f - progress;
        float x = (float) mark.at().x();
        float y = (float) mark.at().y();
        this.frame.add(new RingDraw(EffectLook.BLAST_RING, x, y, mark.core(), fade * BLAST_CORE_RING_ALPHA));
        if (mark.edge() > mark.core()) {
            this.frame.add(new RingDraw(EffectLook.BLAST_RING, x, y, mark.edge(), fade * BLAST_EDGE_RING_ALPHA));
        }
    }

    /** The fragments a Heavy with shrapnel throws out over its blast, {@code progress} through their flight. */
    private void fragments(BlastMark mark, float progress) {
        if (progress < 1f) {
            float fade = 1f - progress;
            float x = (float) mark.at().x();
            float y = (float) mark.at().y();
            float head = mark.edge() * progress;
            float tail = Math.max(0f, head - mark.edge() * FRAGMENT_SHARE);
            for (int i = 0; i < BLAST_FRAGMENTS; i++) {
                double angle = i * 2 * Math.PI / BLAST_FRAGMENTS + mark.startedAtTick();
                float cos = (float) Math.cos(angle);
                float sin = (float) Math.sin(angle);
                this.frame.add(new TracerDraw(EffectLook.CANNONBALL, EffectLook.HEAVY, x + cos * tail,
                        y + sin * tail, x + cos * head, y + sin * head, this.scale * FRAGMENT_STROKE_CELLS, fade));
            }
        }
    }
}
