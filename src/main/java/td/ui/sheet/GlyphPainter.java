package td.ui.sheet;

import td.ui.enemy.EnemySprites;
import td.ui.enemy.RankBadgeArt;
import td.ui.paint.CashMark;
import td.ui.paint.GlyphShapes;
import td.ui.paint.Hud;
import td.ui.paint.KeptPictures;
import td.ui.paint.RoleColors;
import td.ui.render.ColorRole;
import td.ui.render.EnemyLook;
import td.ui.render.LoadedShell;
import td.ui.render.RankBadge;
import td.ui.render.SheetLine;
import td.ui.render.TowerLook;
import td.ui.tower.TowerIcons;
import td.ui.tower.TowerSprites;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Optional;

/**
 * Paints the glyphs the panels show beside their words: a path's chevron, an enemy, a tower's icon, a rank's badge, a
 * shell, a row's mark. What of the board's art it keeps from one paint to the next is its own, so a panel shows the
 * board's art through one of these.
 */
public final class GlyphPainter {

    /** An info-panel glyph for a stat nothing on the board marks. */
    private static final Color UNMARKED_GLYPH = Hud.TEXT_PROSE;
    private static final float HOLLOW_GLYPH_STROKE_WIDTH = 1.3f;
    /** A dot is a small mark, not a body. */
    private static final float DOT_GLYPH_SIZE_FRACTION = 0.4f;
    /** How far a tower's icon reaches from its centre, in its own cells. */
    private static final float ICON_REACH_CELLS = 0.40f;

    private final KeptPictures pictures = new KeptPictures();

    /** A path's chevron centred on the origin, pointing the way its markers run. */
    public void paintPathGlyph(Graphics2D g2, Color color, float size) {
        g2.setColor(color);
        g2.fill(GlyphShapes.chevronShape(size));
    }

    /** An enemy's body centred on the origin, upright and at full health. */
    void paintEnemyGlyph(Graphics2D g2, EnemyLook body, float size) {
        this.pictures.paint(() -> EnemySprites.paintIcon(g2, body, size));
    }

    /** A tower's icon as an info-panel glyph, centred on the origin and reaching {@code size} from it. */
    void paintTowerGlyph(Graphics2D g2, TowerLook look, float size) {
        this.pictures.paint(() -> TowerIcons.paint(g2, look, size / ICON_REACH_CELLS));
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
        g2.setColor(tone.map(RoleColors::colorFor).orElse(UNMARKED_GLYPH));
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

    /**
     * Renders one tower's icon for the toolbar: its mark in its colour, the part that moves in a lighter tone.
     * Transparent background; the control paints its own face.
     */
    public BufferedImage renderTowerIcon(TowerLook look, int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.translate(size / 2.0, size / 2.0);
        this.pictures.paint(() -> TowerIcons.paint(g2, look, size));
        g2.dispose();
        return image;
    }
}
