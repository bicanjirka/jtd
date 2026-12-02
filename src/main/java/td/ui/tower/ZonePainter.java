package td.ui.tower;

import td.ui.being.BeingStamps;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Glows;
import td.ui.paint.KeptPatches;
import td.ui.paint.SceneLight;
import td.ui.paint.ZoneLooks;
import td.ui.render.StandingMotif;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;
import td.ui.render.ZoneStandingDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.util.Arrays;

/**
 * Paints the ground zones and fields: each patch from its kept picture of what lies on it, and what stands on a zone,
 * each piece a kept stamp placed where it stands.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class ZonePainter {

    private static final Color GRAVITY_WELL = new Color(0x1c2c5c);
    private static final int GRAVITY_WELL_ALPHA = 215;
    private static final float GRAVITY_WELL_SHARE = 0.8f;
    private static final float FLARE_POOL_SHARE = 0.9f;
    private static final float FLARE_POOL_ALPHA = 0.3f;
    /** How far past its discs a patch's picture reaches, in cells: its hairline's width. */
    private static final float EDGE_REACH_CELLS = 0.05f;
    private static final float EDGE_REACH_LEAST = 1.5f;
    /** A tar bubble swells over this share of its cycle and pops over the rest; it never starts smaller than this. */
    private static final float SWELL_SHARE = 0.8f;
    private static final float SWELL_LEAST = 0.3f;
    /** How many poses a flame flickers through round the upright one, and how many tones it takes. */
    private static final int FLICKER_POSES = 3;
    private static final int FLICKER_TONES = 2;
    private static final float TWINKLE_LEAST = 0.45f;
    private static final float PULSE_LEAST = 0.55f;
    /** A wind streak lies along the ground, its pose the one that runs across. */
    private static final int ACROSS = 0;
    /** The stamp motif of each standing motif, which mirrors it in the render model. */
    private static final BeingStamps.Motif[] MOTIFS = Arrays.stream(StandingMotif.values())
            .map(motif -> BeingStamps.Motif.valueOf(motif.name())).toArray(BeingStamps.Motif[]::new);

    private final KeptPatches keptPatches;

    public ZonePainter(KeptPatches keptPatches) {
        this.keptPatches = keptPatches;
    }

    /** One patch on the floor, from its kept picture of what lies on it. */
    public void paintPatch(Graphics2D g2, ZonePatchDraw patch, int scale, SceneLight light) {
        this.keptPatches.paint(g2, patch, scale, Math.max(EDGE_REACH_LEAST, EDGE_REACH_CELLS * scale),
                ZoneDetails.of(patch.look()));
    }

    /** Forgets the kept pictures this frame didn't paint. Call once a frame is painted. */
    public void endFrame() {
        this.keptPatches.endFrame();
    }

    /** Retired: what stands on a zone is a {@link ZoneStandingDraw}, and no frame holds a detail draw any more. */
    public void paintDetail(Graphics2D g2, ZoneLook look, ZoneDraw zone, SceneLight light) {
        // Nothing builds this draw any more; it stays until the draw itself goes.
    }

    /** One piece standing on a zone, moved as its row says by where it is in its motion. */
    public void paintStanding(Graphics2D g2, ZoneStandingDraw standing, int scale, SceneLight light) {
        ZonePieces.Piece piece = ZonePieces.pieceOf(standing.look(), standing.motif());
        float phase = standing.phase();
        float alpha = standing.fade();
        float lift = piece.moving().liftCells();
        float size = standing.sizeCells();
        int pose = BeingStamps.POSES / 2;
        int tone = 0;
        switch (piece.motion()) {
            case STILL -> {
            }
            case FLICKER -> {
                pose = pose - FLICKER_POSES / 2 + Math.min(FLICKER_POSES - 1, (int) (phase * FLICKER_POSES));
                tone = standing.variant() % FLICKER_TONES;
            }
            case SWELL -> {
                if (phase < SWELL_SHARE) {
                    size *= Math.max(SWELL_LEAST, (float) Math.sqrt(phase / SWELL_SHARE));
                } else {
                    alpha *= (1f - phase) / (1f - SWELL_SHARE);
                }
            }
            case RISE -> {
                lift *= phase;
                alpha *= (float) Math.sin(Math.PI * phase);
            }
            case TWINKLE -> alpha *= TWINKLE_LEAST + (1f - TWINKLE_LEAST) * (0.5f + 0.5f * (float) Math.sin(Math.TAU * phase));
            case RUN -> {
                pose = ACROSS;
                alpha *= (float) Math.sin(Math.PI * phase);
            }
            case INWARD -> alpha *= (float) Math.sin(Math.PI * phase);
            case PULSE -> alpha *= PULSE_LEAST + (1f - PULSE_LEAST) * (0.5f + 0.5f * (float) Math.sin(Math.TAU * phase));
        }
        BeingStamps.paint(g2, MOTIFS[standing.motif().ordinal()], piece.tone(), tone, standing.x(),
                standing.y() - lift * scale, size, scale, light, alpha, pose);
    }

    /** A plain field in its look's colour. */
    static void paintField(Graphics2D g2, ZonePatchDraw patch, int unit) {
        ZoneLooks.Row row = ZoneLooks.of(patch.look());
        GroundArt.ground(g2, patch, unit, row.color(), row.fillAlpha());
    }

    /** A flare's field is a pool of its light. */
    static void paintFlarePool(Graphics2D g2, ZonePatchDraw patch, int unit) {
        paintField(g2, patch, unit);
        Color light = ZoneLooks.color(patch.look());
        for (ZoneDraw zone : patch.discs()) {
            Glows.paint(g2, zone.centerX(), zone.centerY(), zone.radius() * FLARE_POOL_SHARE, light,
                    FLARE_POOL_ALPHA * zone.fade());
        }
    }

    /** A Gravity field darkens toward its stone. */
    static void paintGravityField(Graphics2D g2, ZonePatchDraw patch, int unit) {
        paintField(g2, patch, unit);
        for (ZoneDraw zone : patch.discs()) {
            float r = zone.radius() * GRAVITY_WELL_SHARE;
            g2.setPaint(new RadialGradientPaint(zone.centerX(), zone.centerY(), r, new float[]{0f, 1f},
                    new Color[]{ColorAlpha.withAlpha(GRAVITY_WELL, GRAVITY_WELL_ALPHA), ColorAlpha.withAlpha(GRAVITY_WELL, 0)}));
            g2.fill(new Ellipse2D.Float(zone.centerX() - r, zone.centerY() - r, r * 2, r * 2));
        }
    }
}
