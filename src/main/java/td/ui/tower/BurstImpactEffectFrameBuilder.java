package td.ui.tower;

import td.tower.burst.Blast;
import td.tower.burst.Bolt;
import td.tower.burst.BoltKind;
import td.tower.burst.BurstTower;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.ArcJumpDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.ShockDraw;
import td.ui.render.SpellBlastDraw;
import td.ui.render.SpellBlastGroundDraw;
import td.ui.render.SpellBlastLook;
import td.ui.render.StormCloudDraw;
import td.ui.render.ThunderboltDraw;
import td.util.ThreadConfined;

/** Builds what a Burst's shots do where they land: each blast, a fork's impact, each bolt and the enemy it shocked. */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class BurstImpactEffectFrameBuilder {

    /** How long a blast, a Thunderstrike's bolt and the shock of a spell's hit are drawn: a blast a step longer than a plain shell's. */
    private static final int BLAST_TICKS = MomentLength.BEAT.ticks();
    private static final int THUNDERBOLT_TICKS = MomentLength.LONG.ticks();
    private static final int SHOCK_TICKS = MomentLength.BEAT.ticks();
    private static final int BLAST_SEEDS = 997;
    /** How high over their ground an Arc leaves and strikes, in cells: at the body, not the feet. */
    private static final float JUMP_RISE_CELLS = 0.3f;
    /** How far short of an enemy's middle a jump ends, in cells: at its outline, so it strikes it and crosses none. */
    private static final float JUMP_CLEAR_CELLS = 0.28f;
    /** The least of a jump shown between the bodies, in that clearance. */
    private static final float JUMP_LEAST_SHOWN = 0.75f;
    /** How long an Arc's jump shows: lightning is struck, then gone. */
    private static final int JUMP_TICKS = MomentLength.QUICK.ticks();

    private final SharedEffectFrameBuilder frame;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;

    BurstImpactEffectFrameBuilder(SharedEffectFrameBuilder frame) {
        this.frame = frame;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
    }

    /** Each blast where it landed: the bare tower's stone cracking, or a fork's impact. */
    void add(BurstTower burst) {
        SpellBlastLook look = blastLookOf(burst.fork());
        for (Blast blast : burst.scene().recentBlasts()) {
            float progress = this.momentProgress(blast.tick(), BLAST_TICKS);
            if (progress < 1f) {
                SpellBlastDraw drawn = new SpellBlastDraw(look, (float) blast.at().x(), (float) blast.at().y(), blast.core(),
                        blast.edge(), progress, this.scale, seedOf(blast));
                this.frame.addAt(new SpellBlastGroundDraw(drawn), drawn.y());
                this.frame.addAt(drawn, drawn.y());
            }
        }
    }

    /** Two blasts of one tick are no twins. */
    private static int seedOf(Blast blast) {
        return Math.floorMod(blast.tick() * 31 + (int) blast.at().x() * 7 + (int) blast.at().y() * 13, BLAST_SEEDS);
    }

    private static SpellBlastLook blastLookOf(BurstTower.Fork fork) {
        return switch (fork) {
            case NONE -> SpellBlastLook.STONE;
            case STORMCALLER -> SpellBlastLook.STORM;
            case HEXER -> SpellBlastLook.HEX;
        };
    }

    /** How far a moment of {@code ticks} that began at {@code tick} has run, between the last two ticks. */
    private float momentProgress(int tick, int ticks) {
        return (float) ((this.gameTime - tick + this.interpolationAlpha) / ticks);
    }

    /** A bolt that jumps: an Arc's from enemy to enemy, a Shockwave's from the crown, a Storm Cloud's from its cloud. */
    private void jump(Bolt bolt, int order, float crownHeight, float progress) {
        float lift = switch (bolt.kind()) {
            case SHOCKWAVE -> crownHeight;
            case CLOUD -> (StormCloudDraw.HEIGHT_CELLS - StormCloudDraw.SIZE_CELLS * StormCloudDraw.BASE_SHARE) * this.scale;
            case ARC, THUNDERSTRIKE -> JUMP_RISE_CELLS * this.scale;
        };
        float struck = bolt.shocked().isPresent() ? JUMP_RISE_CELLS * this.scale : 0f;
        float fromX = (float) bolt.from().x();
        float fromY = (float) bolt.from().y() - lift;
        float toX = (float) bolt.to().x();
        float toY = (float) bolt.to().y() - struck;
        float length = (float) Math.hypot(toX - fromX, toY - fromY);
        float clear = JUMP_CLEAR_CELLS * this.scale;
        boolean fromBody = bolt.kind() == BoltKind.ARC;
        boolean toBody = bolt.shocked().isPresent();
        // Between bodies that stand on one another there is nothing to show: it would only cross them, and the shock
        // tells the hit.
        if (length < clear * ((fromBody ? 1 : 0) + (toBody ? 1 : 0) + JUMP_LEAST_SHOWN)) {
            return;
        }
        float ux = (toX - fromX) / length * clear;
        float uy = (toY - fromY) / length * clear;
        if (fromBody) {
            fromX += ux;
            fromY += uy;
        }
        if (toBody) {
            toX -= ux;
            toY -= uy;
        }
        this.frame.add(new ArcJumpDraw(fromX, fromY, toX, toY, progress, this.scale, bolt.tick() * 17 + order));
    }

    /**
     * A bolt as jagged lightning, a Thunderstrike's from the sky, and the enemy it hit shocked; a Shockwave's leaves
     * the tower's crown, {@code crownHeight} over its centre, and a Storm Cloud's falls from its cloud.
     */
    void bolt(Bolt bolt, int order, float crownHeight) {
        if (bolt.kind() == BoltKind.THUNDERSTRIKE) {
            float progress = this.momentProgress(bolt.tick(), THUNDERBOLT_TICKS);
            if (progress < 1f) {
                this.frame.addAt(new ThunderboltDraw((float) bolt.to().x(), (float) bolt.to().y(), progress, this.scale,
                        bolt.tick() * 31 + order), (float) bolt.to().y());
            }
        } else {
            float progress = this.momentProgress(bolt.tick(), JUMP_TICKS);
            if (progress < 1f) {
                this.jump(bolt, order, crownHeight, progress);
            }
        }
        float shocked = this.momentProgress(bolt.tick(), SHOCK_TICKS);
        if (shocked < 1f && bolt.shocked().isPresent()) {
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(bolt.shocked().get(), this.interpolationAlpha);
            this.frame.addOn(bolt.shocked().get(), body, new ShockDraw(body, bolt.critical() || bolt.kind() == BoltKind.THUNDERSTRIKE, shocked,
                    bolt.tick() * 7 + order, EnemyFrameBuilder.standsOverShock(body)));
        }
    }
}
