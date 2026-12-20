package td.ui.tower;

import td.ui.being.BeingStamps;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.KeptPatches;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.FlatPiece;
import td.ui.render.StandingMotif;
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
import java.awt.geom.QuadCurve2D;

/**
 * Paints the ground zones and fields: each patch from its kept picture of what lies on it, and what stands on a zone,
 * each piece a kept stamp placed where it stands, or, on the ground a Mortar's shell leaves, filled anew as its blast was.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class ZonePainter {

    /** How often a flame licks and sways while its phase runs once round, how far it sways, and how wide it is against how tall. */
    private static final int LICKS = 10;
    private static final int SWAYS = 3;
    private static final double SWAY = 0.12;
    private static final double FLAME_WIDTH = 0.34;
    /** A crystal's half width against how tall it is, how far one leans, and over which share of its phase its tip glints, how large. */
    private static final double CRYSTAL_WIDTH = 0.24;
    private static final double CRYSTAL_LEAN = 0.35;
    private static final double GLINT_SHARE = 0.2;
    private static final double GLINT_SIZE = 0.2;
    private static final float TWINKLE_LEAST = 0.45f;
    private static final float PULSE_LEAST = 0.55f;
    /** A wind streak's curve is drawn up this share of its length, is this wide in cells, and is kept in lengths this many a cell. */
    private static final float STREAK_BOW = 0.11f;
    private static final float STREAK_WIDTH_CELLS = 0.02f;
    private static final int STREAK_LENGTHS_A_CELL = 16;
    /** A streak is faint at its tail and gone at its head, full between these shares of its length. */
    private static final float[] STREAK_SHARES = {0f, 0.3f, 0.8f, 1f};
    private static final int[] STREAK_ALPHAS = {0, 255, 255, 40};

    private final KeptPatches keptPatches;

    public ZonePainter(KeptPatches keptPatches) {
        this.keptPatches = keptPatches;
    }

    /** One patch on the floor, from its kept picture of what lies on it, and the tape that goes with a fallout. */
    public void paintPatch(Graphics2D g2, ZonePatchDraw patch, int scale) {
        this.keptPatches.paint(g2, patch, scale, ZoneDetails.of(patch.look()));
        if (patch.look() == ZoneLook.FALLOUT) {
            FalloutArt.tape(g2, patch, scale);
        }
    }

    /** Keeps the picture of a patch another frame though it isn't painted: one laid in a picture of the board at {@code zoom}. */
    public void keepPatch(ZonePatchDraw patch, int scale, double zoom) {
        this.keptPatches.keep(patch, scale, zoom);
    }

    /** Forgets the kept pictures this frame neither painted nor kept. Call once a frame is painted. */
    public void endFrame() {
        this.keptPatches.endFrame();
    }

    /** One piece standing on a zone. */
    public void paintStanding(Graphics2D g2, ZoneStandingDraw standing, int scale, SceneLight light) {
        switch (standing.piece()) {
            case FlatPiece flat -> BlastPen.round(g2, standing.x(), standing.y(), scale, pen -> paintFlat(pen, flat, standing));
            case StandingMotif motif -> paintStamp(g2, motif, standing, scale, light);
        }
    }

    /**
     * A piece on the ground a shell leaves, as large as it has risen: two of its flat tones half gone would show through each
     * other.
     */
    private static void paintFlat(BlastPen pen, FlatPiece piece, ZoneStandingDraw standing) {
        double size = standing.sizeCells() * standing.fade();
        switch (piece) {
            case FLAME -> flame(pen, standing, size);
            case BUBBLE -> FlatPieces.bubble(pen, 0, 0, size * Math.sin(Math.PI * standing.phase()));
            case CRYSTAL -> crystal(pen, standing, size);
            case FLARE -> FlareArt.paint(pen, size, standing.phase(), standing.stir());
            case LEAVES, COLUMNS, RAIN, WIND, MINE, PARCEL, MIRROR, STING -> LeftGroundArt.paint(pen, piece, standing);
        }
    }

    /** A motif's stamp, moved as its row says by where it is in its motion. */
    private static void paintStamp(Graphics2D g2, StandingMotif motif, ZoneStandingDraw standing, int scale, SceneLight light) {
        ZonePieces.Stamp piece = ZonePieces.stampOf(standing.look(), motif);
        float phase = standing.phase();
        float alpha = standing.fade() * piece.strength();
        float lift = piece.moving().liftCells();
        float size = standing.sizeCells();
        int pose = BeingStamps.POSES / 2;
        switch (piece.moving().motion()) {
            case STILL -> pose = standing.variant() % BeingStamps.POSES;
            case RISE -> {
                lift *= phase;
                alpha *= (float) Math.sin(Math.PI * phase);
            }
            case TWINKLE -> alpha *= TWINKLE_LEAST + (1f - TWINKLE_LEAST) * (0.5f + 0.5f * (float) Math.sin(Math.TAU * phase));
            case RUN -> {
                paintStreak(g2, standing, piece.tone(), scale, alpha * (float) Math.sin(Math.PI * phase));
                return;
            }
            case INWARD -> alpha *= (float) Math.sin(Math.PI * phase);
            case PULSE -> alpha *= PULSE_LEAST + (1f - PULSE_LEAST) * (0.5f + 0.5f * (float) Math.sin(Math.TAU * phase));
        }
        BeingStamps.paint(g2, motif, piece.tone(), 0, standing.x(),
                standing.y() - lift * scale, size, scale, light, alpha, pose);
    }

    /** Which way a piece leans, its neighbour the other. */
    private static int side(ZoneStandingDraw standing) {
        return standing.variant() % 2 == 0 ? 1 : -1;
    }

    /** A flame on burning ground. Each of its sways and licks comes round a whole number of times in a phase. */
    private static void flame(BlastPen pen, ZoneStandingDraw standing, double tall) {
        double wide = tall * FLAME_WIDTH;
        double turn = Math.TAU * standing.phase();
        int side = side(standing);
        FlatPieces.flame(pen, 0, 0, wide, tall, tall * SWAY * (side + Math.sin(turn * SWAYS)), turn * LICKS, 0.5 + 0.1 * side);
    }

    private static void crystal(BlastPen pen, ZoneStandingDraw standing, double high) {
        double lean = side(standing) * CRYSTAL_LEAN * (1 - 0.2 * standing.variant());
        FlatPieces.crystal(pen, 0, 0, lean, high, high * CRYSTAL_WIDTH);
        double glint = Math.sin(Math.PI * Math.min(1, standing.phase() / GLINT_SHARE)) * high * GLINT_SIZE;
        pen.fill(FlatShapes.diamond(lean * high, -high, glint * 0.5, glint), EffectLook.CRYO_BRIGHT, 1);
    }

    /**
     * A wind streak is nothing that stands: a pale hairline lying along the ground, bowed a little, kept as a picture
     * of its own by its length.
     */
    private static void paintStreak(Graphics2D g2, ZoneStandingDraw standing, EffectLook tone, int scale, float alpha) {
        if (alpha <= 0f) {
            return;
        }
        int lengthSteps = Math.max(1, Math.round(standing.sizeCells() * STREAK_LENGTHS_A_CELL));
        float length = (float) lengthSteps / STREAK_LENGTHS_A_CELL * scale;
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        Stamps.paint(g2, new Streak(tone, lengthSteps, scale), standing.x(), standing.y(),
                length / 2 + scale * STREAK_WIDTH_CELLS, g -> {
                    Color full = EffectLooks.tone(tone, 0);
                    Color[] along = new Color[STREAK_ALPHAS.length];
                    for (int i = 0; i < along.length; i++) {
                        along[i] = ColorAlpha.withAlpha(full, STREAK_ALPHAS[i]);
                    }
                    g.setPaint(new LinearGradientPaint(-length / 2, 0f, length / 2, 0f, STREAK_SHARES, along));
                    g.setStroke(new BasicStroke(Math.max(1f / (float) g.getTransform().getScaleX(), STREAK_WIDTH_CELLS * scale),
                            BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new QuadCurve2D.Float(-length / 2, 0f, -length * 0.05f, -STREAK_BOW * length, length / 2, 0f));
                });
        g2.setComposite(composite);
    }

    /** What names a kept streak: its tone, its length in steps and a cell's pixels. */
    private record Streak(EffectLook tone, int lengthSteps, int scale) {
    }
}
