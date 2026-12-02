package td.ui.tower;

import td.ui.being.BeingStamps;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.Glows;
import td.ui.paint.KeptPatches;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.paint.ZoneLooks;
import td.ui.render.EffectLook;
import td.ui.render.StandingMotif;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;
import td.ui.render.ZoneStandingDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.QuadCurve2D;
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
    /** A tar bubble swells over this share of its cycle and pops over the rest; it never starts smaller than this. */
    private static final float SWELL_SHARE = 0.8f;
    private static final float SWELL_LEAST = 0.3f;
    /** How many poses a flame flickers through round the upright one, and how many tones it takes. */
    private static final int FLICKER_POSES = 3;
    private static final int FLICKER_TONES = 2;
    private static final float TWINKLE_LEAST = 0.45f;
    private static final float PULSE_LEAST = 0.55f;
    /** A wind streak's curve is drawn up this share of its length, is this wide in cells, and is kept in lengths this many a cell. */
    private static final float STREAK_BOW = 0.11f;
    private static final float STREAK_WIDTH_CELLS = 0.02f;
    private static final int STREAK_LENGTHS_A_CELL = 16;
    /** A streak is faint at its tail and gone at its head, full between these shares of its length. */
    private static final float[] STREAK_SHARES = {0f, 0.3f, 0.8f, 1f};
    private static final int[] STREAK_ALPHAS = {0, 255, 255, 40};
    /** The stamp motif of each standing motif, which mirrors it in the render model. */
    private static final BeingStamps.Motif[] MOTIFS = Arrays.stream(StandingMotif.values())
            .map(motif -> BeingStamps.Motif.valueOf(motif.name())).toArray(BeingStamps.Motif[]::new);

    private final KeptPatches keptPatches;

    public ZonePainter(KeptPatches keptPatches) {
        this.keptPatches = keptPatches;
    }

    /** One patch on the floor, from its kept picture of what lies on it. */
    public void paintPatch(Graphics2D g2, ZonePatchDraw patch, int scale, SceneLight light) {
        this.keptPatches.paint(g2, patch, scale, ZoneDetails.of(patch.look()));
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
        float alpha = standing.fade() * piece.strength();
        float lift = piece.moving().liftCells();
        float size = standing.sizeCells();
        int pose = BeingStamps.POSES / 2;
        int tone = piece.toneStep();
        switch (piece.motion()) {
            case STILL -> pose = standing.variant() % BeingStamps.POSES;
            case FLICKER -> {
                pose = pose - FLICKER_POSES / 2 + Math.min(FLICKER_POSES - 1, (int) (phase * FLICKER_POSES));
                tone += standing.variant() % FLICKER_TONES;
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
                paintStreak(g2, standing, piece, scale, alpha * (float) Math.sin(Math.PI * phase));
                return;
            }
            case INWARD -> alpha *= (float) Math.sin(Math.PI * phase);
            case PULSE -> alpha *= PULSE_LEAST + (1f - PULSE_LEAST) * (0.5f + 0.5f * (float) Math.sin(Math.TAU * phase));
        }
        BeingStamps.paint(g2, MOTIFS[standing.motif().ordinal()], piece.tone(), tone, standing.x(),
                standing.y() - lift * scale, size, scale, light, alpha, pose);
    }

    /**
     * A wind streak is nothing that stands: a pale hairline lying along the ground, bowed a little, kept as a picture
     * of its own by its length.
     */
    private static void paintStreak(Graphics2D g2, ZoneStandingDraw standing, ZonePieces.Piece piece, int scale, float alpha) {
        if (alpha <= 0f) {
            return;
        }
        int lengthSteps = Math.max(1, Math.round(standing.sizeCells() * STREAK_LENGTHS_A_CELL));
        float length = (float) lengthSteps / STREAK_LENGTHS_A_CELL * scale;
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        Stamps.paint(g2, new Streak(piece.tone(), piece.toneStep(), lengthSteps, scale), standing.x(), standing.y(),
                length / 2 + scale * STREAK_WIDTH_CELLS, g -> {
                    Color tone = EffectLooks.tone(piece.tone(), piece.toneStep());
                    Color[] along = new Color[STREAK_ALPHAS.length];
                    for (int i = 0; i < along.length; i++) {
                        along[i] = ColorAlpha.withAlpha(tone, STREAK_ALPHAS[i]);
                    }
                    g.setPaint(new LinearGradientPaint(-length / 2, 0f, length / 2, 0f, STREAK_SHARES, along));
                    g.setStroke(new BasicStroke(Math.max(1f / (float) g.getTransform().getScaleX(), STREAK_WIDTH_CELLS * scale),
                            BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new QuadCurve2D.Float(-length / 2, 0f, -length * 0.05f, -STREAK_BOW * length, length / 2, 0f));
                });
        g2.setComposite(composite);
    }

    /** What names a kept streak: its tone, its length in steps and a cell's pixels. */
    private record Streak(EffectLook tone, int toneStep, int lengthSteps, int scale) {
    }

    /** A flare's field is a pool of its light. */
    static void paintFlarePool(Graphics2D g2, ZonePatchDraw patch, int unit) {
        Color light = ZoneLooks.color(patch.look());
        for (ZoneDraw zone : patch.discs()) {
            Glows.paint(g2, zone.centerX(), zone.centerY(), zone.radius() * FLARE_POOL_SHARE, light, FLARE_POOL_ALPHA);
        }
    }

    /** A Gravity field darkens toward its stone. */
    static void paintGravityWell(Graphics2D g2, ZonePatchDraw patch, int unit) {
        for (ZoneDraw zone : patch.discs()) {
            float r = zone.radius() * GRAVITY_WELL_SHARE;
            g2.setPaint(new RadialGradientPaint(zone.centerX(), zone.centerY(), r, new float[]{0f, 1f},
                    new Color[]{ColorAlpha.withAlpha(GRAVITY_WELL, GRAVITY_WELL_ALPHA), ColorAlpha.withAlpha(GRAVITY_WELL, 0)}));
            g2.fill(new Ellipse2D.Float(zone.centerX() - r, zone.centerY() - r, r * 2, r * 2));
        }
    }
}
