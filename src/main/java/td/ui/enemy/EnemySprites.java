package td.ui.enemy;

import td.ui.being.BodyExtent;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Paints an enemy body: its being, through the pictures {@link BeingSprites} keeps, and answers what it covers on the
 * board for what is laid over it.
 */
public final class EnemySprites {

    static final float DEVICE_STEPS_PER_UNIT = 16f;

    /** An icon's being turns its face toward the eye, a little to the side so its figure shows. */
    private static final double ICON_FACING = Math.PI / 3;

    private EnemySprites() {
    }

    /** A body's picture and where its centre sits in it, in device pixels. */
    record Sprite(BufferedImage image, int centreX, int centreY) {
    }

    /**
     * What {@code body} covers on the board, in board pixels, as it is drawn now: for what is laid over it or put in its
     * place (a tint, a flame's dark figure, a flash's silhouette).
     */
    public static Shape silhouette(EnemyBodyDraw body) {
        return BeingSprites.silhouette(body, EnemyBeings.of(body.look()));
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

    static void paint(Graphics2D g2, EnemyBodyDraw body, SceneLight light) {
        BeingSprites.paint(g2, body, EnemyBeings.of(body.look()), light);
    }

    /** {@code look} as an icon centred on the origin, reaching about {@code size} from it, unlit, turned toward the eye. */
    public static void paintIcon(Graphics2D g2, EnemyLook look, float size) {
        BodyExtent extent = EnemyLooks.extent(look, RankLook.GRUNT);
        float scale = size / extent.reach();
        BeingSprites.paint(g2, EnemyBodyDraw.standing(look, 0f, scale * extent.centre(), ICON_FACING, scale), EnemyBeings.of(look),
                SceneLight.none());
    }

    /** Whether the board's transform is a plain zoom and shift, so a kept picture can be placed pixel for pixel. */
    static boolean plain(AffineTransform board) {
        return board.getShearX() == 0 && board.getShearY() == 0 && board.getScaleX() > 0
                && Math.abs(board.getScaleX() - board.getScaleY()) < 1e-6;
    }

    /** The zoom a kept picture is drawn at for this board, in steps. */
    static float keptDevice(AffineTransform board, boolean plain) {
        float device = plain ? Math.round((float) board.getScaleX() * DEVICE_STEPS_PER_UNIT) / DEVICE_STEPS_PER_UNIT : 1f;
        return Math.max(device, 1f / DEVICE_STEPS_PER_UNIT);
    }

    static void place(Graphics2D g2, Sprite sprite, float x, float y, boolean plain, float alpha) {
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(alpha, 0f, 1f)));
        }
        if (plain) {
            // Device pixel for device pixel, so the picture stays as sharp as the shapes it was drawn from.
            AffineTransform board = g2.getTransform();
            long deviceX = Math.round(board.getTranslateX() + board.getScaleX() * x);
            long deviceY = Math.round(board.getTranslateY() + board.getScaleY() * y);
            g2.setTransform(new AffineTransform());
            g2.drawImage(sprite.image(), (int) deviceX - sprite.centreX(), (int) deviceY - sprite.centreY(), null);
            g2.setTransform(board);
        } else {
            g2.drawImage(sprite.image(), Math.round(x) - sprite.centreX(), Math.round(y) - sprite.centreY(), null);
        }
        g2.setComposite(composite);
    }
}
