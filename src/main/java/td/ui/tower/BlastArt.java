package td.ui.tower;

import td.ui.render.BlastDraw;
import td.ui.render.BlastGroundDraw;
import td.ui.render.BlastLook;

import java.awt.Graphics2D;

/**
 * A Mortar's shells going off, one family of flat-toned pictures: light first, then a body in a few large masses, a fast
 * throw, a slow settling, the ground last. Each kind has its own picture. What a blast throws up stands on the board; what
 * spreads lies flat on the ground and says what was hit: the core at full force and the edge, at their true radii. All of it
 * follows from the blast's progress and seed; nothing is stored.
 */
public final class BlastArt {

    /** How far past its edge a blast reaches on the ground, in cells. */
    private static final double LIES_PAST = 0.3;
    /** How far what it throws up reaches, as a share of its edge and at least in cells, its widest glow with it, and how much higher than that. */
    private static final double STANDS = 2;
    private static final double STANDS_LEAST = 4.5;
    private static final double STANDS_HIGHER = 1.5;
    /** A Nuke's cloud, in cells past its edge and higher than that. */
    private static final double NUKE_STANDS_PAST = 2;
    private static final double NUKE_STANDS_HIGHER = 3;

    private BlastArt() {
    }

    /** What a blast throws up, over everything that stands near it; what it lays flat is {@link #ground}. */
    static void paint(Graphics2D g2, BlastDraw b) {
        if (b.look() == BlastLook.NUKE) {
            BlastPen.still(g2, b, b.x(), b.y(), b.edge() + b.unit() * NUKE_STANDS_PAST, b.unit() * NUKE_STANDS_HIGHER, g -> throwUp(g, b));
        } else {
            BlastPen.still(g2, b, b.x(), b.y(), Math.max(b.edge() * STANDS, b.unit() * STANDS_LEAST), b.unit() * STANDS_HIGHER, g -> throwUp(g, b));
        }
    }

    private static void throwUp(Graphics2D g2, BlastDraw b) {
        switch (b.look()) {
            case NORMAL -> BlastPen.inCells(g2, b, blast -> FireballArt.standing(blast, FireballArt.NORMAL));
            case HEAVY -> BlastPen.inCells(g2, b, blast -> FireballArt.standing(blast, FireballArt.HEAVY));
            case SHRAPNEL -> BlastPen.inCells(g2, b, blast -> {
                FireballArt.standing(blast, FireballArt.SHRAPNEL);
                ShrapnelBlastArt.standing(blast);
            });
            case CONCUSSION -> BlastPen.inCells(g2, b, ConcussionBlastArt::standing);
            case NAPALM -> BlastPen.inCells(g2, b, NapalmBlastArt::standing);
            case TAR -> BlastPen.inCells(g2, b, TarBlastArt::standing);
            case CRYO -> BlastPen.inCells(g2, b, CryoBlastArt::standing);
            case NUKE -> NukeBlastArt.paint(g2, b);
            case TREMOR -> {
            }
            case AFTERSHOCK -> BlastPen.inCells(g2, b, AftershockArt::standing);
        }
    }

    /** What a blast lays on the ground, under everything that stands. */
    public static void ground(Graphics2D g2, BlastGroundDraw lying) {
        BlastDraw b = lying.blast();
        BlastPen.still(g2, lying, b.x(), b.y(), b.edge() + b.unit() * LIES_PAST, 0, g -> lay(g, b));
    }

    private static void lay(Graphics2D g2, BlastDraw b) {
        switch (b.look()) {
            case NORMAL -> BlastPen.inCells(g2, b, FireGroundArt::normal);
            case HEAVY -> BlastPen.inCells(g2, b, FireGroundArt::heavy);
            case SHRAPNEL -> BlastPen.inCells(g2, b, ShrapnelBlastArt::ground);
            case CONCUSSION -> BlastPen.inCells(g2, b, ConcussionBlastArt::ground);
            case NAPALM -> BlastPen.inCells(g2, b, NapalmBlastArt::ground);
            case TAR -> BlastPen.inCells(g2, b, TarBlastArt::ground);
            case CRYO -> BlastPen.inCells(g2, b, CryoBlastArt::ground);
            case NUKE -> NukeBlastArt.ground(g2, b);
            case TREMOR -> BlastPen.inCells(g2, b, AftershockArt::tremor);
            case AFTERSHOCK -> BlastPen.inCells(g2, b, AftershockArt::ground);
        }
    }
}
