package td.ui.sheet;

import td.ui.enemy.EnemySprites;
import td.ui.enemy.RankBadgeArt;
import td.ui.paint.CashMark;
import td.ui.paint.GlyphShapes;
import td.ui.paint.Hud;
import td.ui.paint.KeptPictures;
import td.ui.paint.RoleColors;
import td.ui.paint.Stamps;
import td.ui.paint.TermIconPainter;
import td.ui.paint.TowerMarks;
import td.ui.render.ColorRole;
import td.ui.render.EnemyLook;
import td.ui.render.IconFace;
import td.ui.render.LoadedShell;
import td.ui.render.RankBadge;
import td.ui.render.SheetLine;
import td.ui.render.TowerLook;
import td.ui.tower.TowerSprites;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Optional;

/**
 * Paints the glyphs the panels show beside their words: a path's chevron, an enemy, a tower's mark, a rank's badge, a
 * shell, a row's mark. What of the board's art it keeps from one paint to the next is its own, so a panel shows the
 * board's art through one of these.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class GlyphPainter {

    /** An info-panel glyph for a stat nothing on the board marks. */
    private static final Color UNMARKED_GLYPH = Hud.TEXT_PROSE;
    private static final float HOLLOW_GLYPH_STROKE_WIDTH = 1.3f;
    /** A dot is a small mark, not a body. */
    private static final float DOT_GLYPH_SIZE_FRACTION = 0.4f;
    /** How far a tower's mark reaches from its centre, as a share of its tile. */
    private static final float MARK_REACH = 0.36f;
    /** How far past its square a face's outline and the outlines of its numbers reach. */
    private static final double FACE_MARGIN = 2.0;

    private final KeptPictures pictures = new KeptPictures();

    private Color voice = Hud.TEXT_PROSE;

    /** The loaded level's colour, for what speaks for the level among the words. */
    public void setVoice(Color voice) {
        this.voice = voice;
    }

    Color voice() {
        return this.voice;
    }

    /** A path's chevron centred on the origin, pointing the way its markers run. */
    public void paintPathGlyph(Graphics2D g2, Color color, float size) {
        g2.setColor(color);
        g2.fill(GlyphShapes.chevronShape(size));
    }

    /** An enemy's body centred on the origin, upright and at full health. */
    void paintEnemyGlyph(Graphics2D g2, EnemyLook body, float size) {
        this.pictures.paint(() -> EnemySprites.paintIcon(g2, body, size));
    }

    /**
     * A term's face with its top-left corner at the origin, {@code size} pixels square, kept as a picture unless it
     * shows a time running or carries a label under it: a sheet is painted again whenever any of its figures changes.
     */
    void paintFace(Graphics2D g2, IconFace face, int size) {
        if (face.elapsed() > 0f || face.bar().isPresent() || !face.below().isEmpty() || !face.seconds().isEmpty()) {
            TermIconPainter.paint(g2, face, size);
            return;
        }
        this.pictures.paint(() -> Stamps.paint(g2, new FaceLook(face, size), 0f, 0f, -FACE_MARGIN, -FACE_MARGIN,
                size + FACE_MARGIN, size + FACE_MARGIN, picture -> TermIconPainter.paint(picture, face, size)));
    }

    /** A face at one size: two equal ones paint alike. */
    private record FaceLook(IconFace face, int size) {
    }

    /** A tower's mark as an info-panel glyph, centred on the origin and reaching {@code size} from it. */
    void paintTowerGlyph(Graphics2D g2, TowerLook look, float size) {
        TowerMarks.paint(g2, look, size / MARK_REACH);
    }

    /** A rank's badge centred on the origin, as it stands above an enemy on the board; a grunt has none. */
    public void paintRankBadge(Graphics2D g2, RankBadge badge, float size) {
        this.pictures.paint(() -> RankBadgeArt.paint(g2, badge, size));
    }

    /** A shell of {@code kind} centred at {@code x, y}, {@code radius} pixels round, banded in a payload it carries. */
    void paintShell(Graphics2D g2, LoadedShell kind, Optional<LoadedShell> carried, float x, float y, float radius) {
        this.pictures.paint(() -> TowerSprites.paintShell(g2, kind, carried, x, y, radius));
    }

    /**
     * An info-panel row's glyph centred on the origin: the board's own marks (trait and effect
     * diamonds, crit spark, slot pip), or a neutral mark for a stat nothing on the board marks.
     */
    void paintRowGlyph(Graphics2D g2, SheetLine.Glyph glyph, Optional<ColorRole> tone, float size) {
        paintGlyph(g2, glyph, tone.map(RoleColors::colorFor).orElse(UNMARKED_GLYPH), size);
    }

    /** A row's glyph centred on the origin in {@code ink}, at a stroke and shape that hold at {@code size}. */
    public static void paintGlyph(Graphics2D g2, SheetLine.Glyph glyph, Color ink, float size) {
        g2.setColor(ink);
        Stroke defaultStroke = g2.getStroke();
        g2.setStroke(new BasicStroke(HOLLOW_GLYPH_STROKE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (glyph) {
            case HOLLOW_DIAMOND -> g2.draw(GlyphShapes.diamondShape(size));
            case FILLED_DIAMOND -> g2.fill(GlyphShapes.diamondShape(size));
            case DOT -> g2.fill(GlyphShapes.circleShape(size * DOT_GLYPH_SIZE_FRACTION));
            case CHEVRON -> g2.fill(GlyphShapes.chevronShape(size * 0.75f));
            case RING -> g2.draw(GlyphShapes.circleShape(size * 0.8f));
            case SPARK -> g2.fill(GlyphShapes.starShape(4, size, size * 0.3f));
            case SKULL -> g2.fill(GlyphShapes.skullShape(size * 0.85f));
            case PIP -> g2.fill(GlyphShapes.circleShape(size * 0.6f));
            case CHECK -> g2.draw(GlyphShapes.checkShape(size * 0.8f));
            case CROSS -> g2.draw(GlyphShapes.crossStrokesShape(size * 0.6f));
            case LOCK -> {
                g2.fill(GlyphShapes.lockBodyShape(size * 0.75f));
                g2.draw(GlyphShapes.lockShackleShape(size * 0.75f));
            }
            case RING_CENTRE -> {
                g2.draw(GlyphShapes.circleShape(size * 0.8f));
                g2.fill(GlyphShapes.circleShape(size * 0.25f));
            }
            case BROKEN_RING -> g2.draw(new Arc2D.Float(-size * 0.8f, -size * 0.8f, size * 1.6f, size * 1.6f, 120f, 300f,
                    Arc2D.OPEN));
            case WEDGE -> g2.fill(new Arc2D.Float(-size, -size * 0.6f, size * 2f, size * 2f, 55f, 70f, Arc2D.PIE));
            case CASH -> CashMark.paint(g2, 0f, 0f, size * 2f);
            case PIERCE -> {
                g2.draw(new Line2D.Float(size * 0.2f, -size * 0.8f, size * 0.2f, size * 0.8f));
                g2.draw(new Line2D.Float(-size * 0.9f, 0f, size * 0.8f, 0f));
                g2.fill(AffineTransform.getTranslateInstance(size * 0.6f, 0f)
                        .createTransformedShape(GlyphShapes.chevronShape(size * 0.45f)));
            }
            case CROSSHAIR, CROSSHAIR_FILLED -> {
                g2.draw(GlyphShapes.circleShape(size * 0.65f));
                g2.draw(new Line2D.Float(-size, 0f, -size * 0.35f, 0f));
                g2.draw(new Line2D.Float(size * 0.35f, 0f, size, 0f));
                g2.draw(new Line2D.Float(0f, -size, 0f, -size * 0.35f));
                g2.draw(new Line2D.Float(0f, size * 0.35f, 0f, size));
                if (glyph == SheetLine.Glyph.CROSSHAIR_FILLED) {
                    g2.fill(GlyphShapes.circleShape(size * 0.25f));
                }
            }
            case HOLLOW_SPARK -> g2.draw(GlyphShapes.starShape(4, size, size * 0.3f));
            case HOLLOW_SHIELD -> g2.draw(GlyphShapes.shieldShape(size * 0.85f));
            case FILLED_SHIELD -> g2.fill(GlyphShapes.shieldShape(size * 0.85f));
            case CRACKED_SHIELD -> {
                g2.draw(GlyphShapes.shieldShape(size * 0.85f));
                Path2D.Float crack = new Path2D.Float();
                crack.moveTo(-size * 0.1f, -size * 0.8f);
                crack.lineTo(size * 0.15f, -size * 0.2f);
                crack.lineTo(-size * 0.15f, size * 0.15f);
                crack.lineTo(size * 0.05f, size * 0.6f);
                g2.draw(crack);
            }
            case PLUS -> {
                g2.fill(new Rectangle2D.Float(-size * 0.25f, -size * 0.8f, size * 0.5f, size * 1.6f));
                g2.fill(new Rectangle2D.Float(-size * 0.8f, -size * 0.25f, size * 1.6f, size * 0.5f));
            }
            case COMET -> {
                g2.fill(AffineTransform.getTranslateInstance(size * 0.4f, -size * 0.4f)
                        .createTransformedShape(GlyphShapes.circleShape(size * 0.45f)));
                g2.draw(new Line2D.Float(-size * 0.8f, size * 0.8f, size * 0.1f, -size * 0.1f));
            }
        }
        g2.setStroke(defaultStroke);
    }
}
