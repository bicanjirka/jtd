package td.ui.enemy;

import td.path.Vec2;
import td.ui.enemy.HauntingPoses.Part;
import td.ui.paint.BoardProjection;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.HauntingClothDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * Paints the Haunting's cloth coming down with nobody in it: the robe it wore sinks into the cloth it ends as, and its
 * hood rides down on it, turning its mouth to the eye. Both are the kept pictures of its own body.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class HauntingClothArt {

    private static final Color FLAME = BossLooks.of(EnemyLook.HAUNTING).lastLight();
    private static final Color HEART = new Color(0xE9FFF4);
    private static final Color CLOTH = HauntingShroud.HOOD;
    private static final Color CLOTH_SHADE = new Color(0xA9BFB3);
    private static final Color CLOTH_DARK = BossLooks.of(EnemyLook.HAUNTING).material().dark();
    private static final double[][] PUDDLE = {{-1.25, 0.12}, {-0.95, -0.2}, {-0.45, -0.34}, {0.3, -0.4}, {0.85, -0.28}, {1.5, -0.12}, {1.2, 0.08},
        {1.75, 0.3}, {0.95, 0.36}, {0.35, 0.52}, {-0.35, 0.46}, {-0.8, 0.34}};
    /** How far its hood tips over once it is down. */
    private static final double TIPS = -0.6;
    private static final double SAGS = -0.16;
    private static final double STIRS = 0.05;
    private static final double SPREADS = 0.35;
    /** How flat its robe is as the cloth on the ground takes over from it. */
    private static final double FLAT = 0.5;

    private HauntingClothArt() {
    }

    static void paint(Graphics2D g2, HauntingClothDraw draw, SceneLight light) {
        double fell = draw.down() * draw.down();
        if (draw.lies()) {
            puddle(g2, draw, Easing.out(draw.down()));
            return;
        }
        EnemyBodyDraw stood = draw.stood();
        double tall = 1 - (1 - draw.rests()) * fell;
        if (draw.holds()) {
            EnemySprites.paint(g2, stood, light);
        } else {
            double robe = draw.left() * (draw.tips() ? Easing.clamp01((tall - draw.rests()) / (FLAT - draw.rests())) : 1);
            EnemySprites.paintSlumped(g2, part(stood, Part.ROBE, stood.headingRadians()), 1 + SPREADS * (1 - tall), tall, lift(0, tall), 0, light,
                    robe);
            EnemySprites.paintSlumped(g2, part(stood, Part.HOOD, looks(draw, fell)), 1, 1, hoodLift(stood, tall), leans(draw) * fell, light,
                    draw.left());
        }
        if (draw.flame() > 0) {
            flame(g2, draw, tall, looks(draw, fell));
        }
    }

    /** How far its hood leans once it is down: over on its side, or sagging a little and stirred by the air while it still stands. */
    private static double leans(HauntingClothDraw draw) {
        return draw.tips() ? TIPS : SAGS + STIRS * Math.sin(draw.seconds() * 1.3);
    }

    private static double lift(double height, double scale) {
        return BoardProjection.LIFT * height * scale;
    }

    private static double hoodLift(EnemyBodyDraw stood, double tall) {
        return lift(HauntingPoses.hoodHeight(stood.body()) * tall, stood.scale());
    }

    private static EnemyBodyDraw part(EnemyBodyDraw stood, Part part, double heading) {
        return new EnemyBodyDraw(stood.look(), stood.x(), stood.y(), heading, stood.scale(), 0f, stood.rank(), 0f, 0f,
                HauntingPoses.partOf(stood.body(), part), stood.affix());
    }

    /** The way its hood looks, {@code fell} of the way from how it stood round to the eye, the shorter way. */
    private static double looks(HauntingClothDraw draw, double fell) {
        double from = draw.stood().headingRadians();
        return from + Math.IEEEremainder(HauntingPoses.TO_THE_EYE - from, EnemyEffects.TAU) * fell;
    }

    /** What burns in the hood's mouth, and its light. */
    private static void flame(Graphics2D g2, HauntingClothDraw draw, double tall, double looks) {
        EnemyBodyDraw stood = draw.stood();
        Vec2 at = HauntingPoses.lamp(stood, tall, looks);
        double x = at.x();
        double y = at.y();
        double r = stood.scale() * 0.3 * draw.flame();
        double lean = 0.3 * Math.sin(draw.seconds() * 5) + 0.12 * Math.sin(draw.seconds() * 11);
        Glows.paint(g2, x, y, r * 6, FLAME, 0.4 * Math.min(1, draw.flame()));
        Path2D.Double flames = AuraShapes.path();
        AuraShapes.addTongues(flames, x, y, r, lean);
        AuraShapes.fill(g2, FLAME, 1, flames);
        Path2D.Double heart = AuraShapes.path();
        AuraShapes.addTongues(heart, x, y + r * 0.3, r * 0.5, lean);
        AuraShapes.fill(g2, HEART, 1, heart);
    }

    /** The cloth on the ground, spread {@code out} of the way. */
    private static void puddle(Graphics2D g2, HauntingClothDraw draw, double out) {
        if (out <= 0) {
            return;
        }
        EnemyBodyDraw stood = draw.stood();
        double r = stood.scale() * (0.9 + 0.95 * out);
        double[] sizes = {0.92, 0.84, 0.5};
        double[] low = {0.26, 0.18, 0.1};
        Color[] tones = {CLOTH_DARK, CLOTH_SHADE, CLOTH};
        for (int i = 0; i < tones.length; i++) {
            g2.setColor(EnemyEffects.faded(tones[i], draw.left()));
            g2.fill(FlatShapes.polygonAt(PUDDLE, stood.x(), stood.y() + low[i] * r * 0.55, r * sizes[i], 1));
        }
    }
}
