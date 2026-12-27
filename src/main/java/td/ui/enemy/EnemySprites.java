package td.ui.enemy;

import td.ui.being.BodyExtent;
import td.ui.being.Heat;
import td.ui.being.Lit;
import td.ui.paint.BodyPicturesTally;
import td.ui.paint.KeptPictures;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;

/**
 * Paints an enemy body: its being, through the pictures {@link BeingSprites} keeps, and answers what it covers on the
 * board for what is laid over it.
 */
public final class EnemySprites {

    /** An icon's being turns its face toward the eye, a little to the side so its figure shows. */
    private static final double ICON_FACING = Math.PI / 3;

    private EnemySprites() {
    }

    /** What {@code kept} holds of the enemies' bodies, for a report; read on the thread that paints with it. */
    public static BodyPicturesTally tallyOf(KeptPictures kept) {
        return BeingSprites.tally(kept);
    }

    /**
     * What {@code body} covers on the board, in board pixels, as it is drawn now: for what is laid over it or put in its
     * place (a tint, a flame's dark figure, a flash's silhouette).
     */
    public static Shape silhouette(EnemyBodyDraw body) {
        return BeingSprites.silhouette(body, EnemyBeings.of(body.look()));
    }

    /** {@code body}'s silhouette round the point it stands on: the same shape each time while it is kept. */
    static Shape outline(EnemyBodyDraw body) {
        return BeingSprites.outline(body, EnemyBeings.of(body.look()));
    }

    /**
     * {@code body}'s outline in one flat {@code color}, {@code alpha} opaque, as it is drawn now, laid over it or in its
     * place; kept as a picture, so it costs one picture to draw, and one not yet kept waits.
     */
    public static void paintFlat(Graphics2D g2, EnemyBodyDraw body, Color color, float alpha) {
        BeingSprites.paintFlat(g2, body, EnemyBeings.of(body.look()), color, alpha);
    }

    /**
     * A number for the picture {@code body} is drawn from now, the same for every body drawn from that picture: what
     * names a kept picture of something laid over it.
     */
    public static long pictureId(EnemyBodyDraw body) {
        return BeingSprites.pictureId(body, EnemyBeings.of(body.look()));
    }

    /** {@code body}'s bones as an x-ray shows them, in board pixels, turned as it is drawn now. */
    public static Shape skeleton(EnemyBodyDraw body) {
        return BeingSprites.skeleton(body, EnemyBeings.of(body.look()));
    }

    /**
     * A soft glow of {@code color} round {@code body}'s outline as it is drawn now, never over it, reaching {@code reach}
     * body radii out and {@code alpha} opaque; kept as a picture, so it costs one picture to draw.
     */
    public static void paintHalo(Graphics2D g2, EnemyBodyDraw body, Color color, float reach, float alpha) {
        BeingSprites.paintHalo(g2, body, EnemyBeings.of(body.look()), color, reach, alpha);
    }

    /** {@code body} burning in {@code heat}: darkened and rimmed, in its still pose. */
    static void paintHeat(Graphics2D g2, EnemyBodyDraw body, Heat heat, SceneLight light) {
        BeingSprites.paintHeat(g2, body, EnemyBeings.of(body.look()), heat, light);
    }

    /** {@code body} with a crisp rim of {@code color} on its outline's lit top, laid over its own picture. */
    static void paintRimmed(Graphics2D g2, EnemyBodyDraw body, Color color, SceneLight light, float alpha) {
        BeingSprites.paintRimmed(g2, body, EnemyBeings.of(body.look()), color.getRGB() & 0xffffff, light, alpha);
    }

    /**
     * The rim of {@code body}'s side toward a light {@code towardRadians} from it, laid over its own picture
     * {@code alpha} opaque: what stands near a Nuke as it goes off.
     */
    public static void paintLit(Graphics2D g2, EnemyBodyDraw body, double towardRadians, float alpha) {
        BeingSprites.paintLit(g2, body, EnemyBeings.of(body.look()), Lit.toward(towardRadians), alpha);
    }

    /** {@code body} again, shifted {@code dx, dy} and {@code alpha} opaque: an after-image as it speeds on. */
    static void paintEcho(Graphics2D g2, EnemyBodyDraw body, float dx, float dy, SceneLight light, float alpha) {
        BeingSprites.paintEcho(g2, body, EnemyBeings.of(body.look()), dx, dy, light, alpha);
    }

    /** {@code body} as it stands, in {@code light}: also what a spell draws of a body it holds out of the body layer. */
    public static void paint(Graphics2D g2, EnemyBodyDraw body, SceneLight light) {
        BeingSprites.paint(g2, body, EnemyBeings.of(body.look()), light);
    }

    /**
     * {@code body} turned over by {@code radians} round its ground point and at {@code size} of itself, {@code darkness}
     * of the way to {@code dark}: a body falling away.
     */
    public static void paintTumbling(Graphics2D g2, EnemyBodyDraw body, double radians, double size, SceneLight light,
                                     Color dark, double darkness) {
        BeingSprites.paintTumbling(g2, body, EnemyBeings.of(body.look()), (float) radians, (float) size, light, dark,
                (float) darkness);
    }

    /**
     * {@code body} as a loose thing nobody holds up: {@code wide} and {@code tall} of itself, {@code lift} board pixels over
     * its ground point and turned over by {@code radians} round there, {@code alpha} opaque.
     */
    static void paintSlumped(Graphics2D g2, EnemyBodyDraw body, double wide, double tall, double lift, double radians, SceneLight light,
            double alpha) {
        BeingSprites.paintSlumped(g2, body, EnemyBeings.of(body.look()), (float) wide, (float) tall, (float) lift, (float) radians, light,
                (float) alpha);
    }

    /** {@code look} as an icon centred on the origin, reaching about {@code size} from it, unlit, turned toward the eye. */
    public static void paintIcon(Graphics2D g2, EnemyLook look, float size) {
        BodyExtent extent = EnemyExtents.of(look, RankLook.GRUNT);
        float scale = size / extent.reach();
        BeingSprites.paint(g2, EnemyBodyDraw.standing(look, 0f, scale * extent.centre(), ICON_FACING, scale), EnemyBeings.of(look),
                SceneLight.none());
    }
}
