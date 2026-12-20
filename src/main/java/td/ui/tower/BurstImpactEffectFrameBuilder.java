package td.ui.tower;

import td.tower.burst.Blast;
import td.tower.burst.Bolt;
import td.tower.burst.BoltKind;
import td.tower.burst.BurstTower;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.BeamDraw;
import td.ui.render.EffectLook;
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
    /** How long a bolt's arcs stay drawn. */
    private static final float DETONATION_TICKS = MomentLength.SHORT.ticks();
    /** An arc is drawn as this many zigzag segments, swinging out this share of its length. */
    private static final int ARC_SEGMENTS = 4;
    private static final float ARC_SWING = 0.12f;
    private static final float ARC_MAX_SWING_PIXELS = 6f;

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
        for (Blast blast : burst.recentBlasts()) {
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
            float progress = (this.gameTime - bolt.tick()) / DETONATION_TICKS;
            if (progress < 1f) {
                float lift = switch (bolt.kind()) {
                    case SHOCKWAVE -> crownHeight;
                    case CLOUD -> StormCloudDraw.HEIGHT_CELLS * this.scale;
                    case ARC, THUNDERSTRIKE -> 0f;
                };
                lightning(this.frame, EffectLook.ARC, (float) bolt.from().x(), (float) bolt.from().y() - lift, (float) bolt.to().x(),
                        (float) bolt.to().y(), order, 1f - progress);
            }
        }
        float shocked = this.momentProgress(bolt.tick(), SHOCK_TICKS);
        if (shocked < 1f && bolt.shocked().isPresent()) {
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(bolt.shocked().get(), this.interpolationAlpha);
            this.frame.addAt(new ShockDraw(body, bolt.critical() || bolt.kind() == BoltKind.THUNDERSTRIKE, shocked,
                    bolt.tick() * 7 + order, EnemyFrameBuilder.standsOverShock(body)), body.row());
        }
    }

    /**
     * One bolt as a zigzag in {@code look}, {@code alpha} opaque; which way each segment swings alternates, starting by
     * the bolt's {@code order}.
     */
    static void lightning(SharedEffectFrameBuilder frame, EffectLook look, float fromX, float fromY, float toX, float toY,
            int order, float alpha) {
        float dx = toX - fromX;
        float dy = toY - fromY;
        float length = (float) Math.hypot(dx, dy);
        if (length == 0f) {
            return;
        }
        float swing = Math.min(ARC_MAX_SWING_PIXELS, length * ARC_SWING);
        float normalX = -dy / length * swing;
        float normalY = dx / length * swing;
        float x = fromX;
        float y = fromY;
        for (int i = 1; i <= ARC_SEGMENTS; i++) {
            float t = (float) i / ARC_SEGMENTS;
            float side = i == ARC_SEGMENTS ? 0f : ((i + order) % 2 == 0 ? 1f : -1f);
            float nextX = fromX + dx * t + normalX * side;
            float nextY = fromY + dy * t + normalY * side;
            frame.add(new BeamDraw(look, x, y, nextX, nextY, 2f, alpha));
            x = nextX;
            y = nextY;
        }
    }
}
