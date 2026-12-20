package td.ui.tower;

import td.ui.render.BlastDraw;

import java.awt.Graphics2D;

/**
 * A Mortar's shells going off, one family of flat-toned pictures: light first, then a body in a few large masses, a fast
 * throw, a slow settling, the ground last. Each kind has its own picture. What a blast throws up stands on the board; what
 * spreads lies flat on the ground and says what was hit: the core at full force and the edge, at their true radii. All of it
 * follows from the blast's progress and seed; nothing is stored.
 */
public final class BlastArt {

    private BlastArt() {
    }

    /** What a blast throws up, over everything that stands near it; what it lays flat is {@link #ground}. */
    static void paint(Graphics2D g2, BlastDraw b) {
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
    public static void ground(Graphics2D g2, BlastDraw b) {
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
