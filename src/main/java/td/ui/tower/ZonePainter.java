package td.ui.tower;

import td.ui.being.BeingStamps;
import td.ui.paint.FlatShapes;
import td.ui.paint.KeptPatches;
import td.ui.paint.SceneLight;
import td.ui.render.EffectLook;
import td.ui.render.FlatPiece;
import td.ui.render.OnZoneDraw;
import td.ui.render.ScorchDraw;
import td.ui.render.StandingMotif;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;
import td.ui.render.ZoneStandingDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;

/**
 * Paints the ground zones and fields: each patch from its kept picture of what lies on it, and what stands on a zone,
 * each piece filled anew, or, on an Obelisk's field, a kept stamp placed where it stands.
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

    /** How far up what stands on a left ground is when its whole field shows. */
    private static final float FIELD_UP_BY = 0.35f;

    private final KeptPatches keptPatches;

    public ZonePainter(KeptPatches keptPatches) {
        this.keptPatches = keptPatches;
    }

    /** One patch on the floor, from its kept picture of what lies on it, and the tape that goes with a fallout. */
    public void paintPatch(Graphics2D g2, ZonePatchDraw patch, int scale) {
        float shown = shownOf(patch);
        Composite composite = g2.getComposite();
        if (shown < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, shown));
        }
        this.keptPatches.paint(g2, patch, scale, ZoneDetails.of(patch.look()));
        g2.setComposite(composite);
        if (patch.look() == ZoneLook.FALLOUT) {
            FalloutArt.tape(g2, patch, scale);
        }
    }

    /**
     * How much of a patch's field shows. A ground an enemy left comes up and goes with what stands on it, its field only as that
     * is nearly down, so it shows its whole reach for nearly as long as it works.
     */
    private static float shownOf(ZonePatchDraw patch) {
        if (!patch.look().isLeftByEnemy()) {
            return 1f;
        }
        float up = 0f;
        for (ZoneDraw disc : patch.discs()) {
            up = Math.max(up, disc.fade());
        }
        return Math.min(1f, up / FIELD_UP_BY);
    }

    /** What of a zone lies or stands in the scene. */
    public void paint(Graphics2D g2, OnZoneDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case ZoneStandingDraw standing -> this.paintStanding(g2, standing, scale, light);
            case ScorchDraw scorch -> ScorchArt.paint(g2, scorch);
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
    private void paintStanding(Graphics2D g2, ZoneStandingDraw standing, int scale, SceneLight light) {
        switch (standing.piece()) {
            case FlatPiece flat -> BlastPen.round(g2, standing.x(), standing.y(), scale, pen -> paintFlat(pen, flat, standing));
            case StandingMotif motif -> paintStamp(g2, motif, standing, scale, light);
        }
    }

    /**
     * A flat piece, as large as it has risen: two of its flat tones half gone would show through each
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
        BeingStamps.paint(g2, motif, piece.tone(), 0, standing.x(),
                standing.y() - piece.moving().liftCells() * scale, standing.sizeCells(), scale, light, standing.fade(),
                standing.variant() % BeingStamps.POSES);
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

}
