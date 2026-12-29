package td.ui.paint;

import td.ui.render.MarkerLook;

import java.awt.BasicStroke;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

import static td.ui.paint.Symbols.disc;
import static td.ui.paint.Symbols.poly;
import static td.ui.paint.Symbols.star;

/** Each sign as one silhouette in the unit box, told apart from the others by its outline alone. */
final class SignShapes {

    private SignShapes() {
    }

    static Shape of(MarkerLook look) {
        return switch (look) {
            case TOLL -> bell();
            // a four-pointed glint
            case EXPOSED -> star(0, 0.54, 0.19, 4);
            case VULNERABLE -> {
                // a disc split in two
                Area split = new Area(disc(0, 0, 0.46));
                split.subtract(new Area(poly(-0.07, -0.6, 0.07, -0.6, 0.07, 0.6, -0.07, 0.6)));
                yield split;
            }
            case PRIORITY -> {
                // a flag on its pole
                Area flag = new Area(poly(-0.36, -0.5, -0.22, -0.5, -0.22, 0.5, -0.36, 0.5));
                flag.add(new Area(poly(-0.22, -0.5, 0.48, -0.24, -0.22, 0.02)));
                yield flag;
            }
            case SUNDERED -> {
                // a shield with a corner broken off
                Area shield = new Area(shield());
                shield.subtract(new Area(poly(0.02, -0.6, 0.6, -0.6, 0.6, 0.06, 0.3, -0.08, 0.16, -0.3)));
                yield shield;
            }
            case CRACKED -> {
                // a square plate cracked corner to corner
                Area plate = new Area(new RoundRectangle2D.Double(-0.42, -0.42, 0.84, 0.84, 0.18, 0.18));
                plate.subtract(new Area(poly(-0.6, -0.5, -0.46, -0.6, 0.02, -0.06, -0.08, 0.04)));
                plate.subtract(new Area(poly(0.08, -0.04, -0.02, 0.06, 0.46, 0.6, 0.6, 0.5)));
                yield plate;
            }
            case UNRAVELED -> spool();
            case SINGED -> flame();
            case SCORCHED -> splash();
            case SICKENED -> drop();
            case WITHERED -> leaf();
            case AGES -> {
                // rings within rings, as a tree's years
                Area rings = new Area(disc(0, 0, 0.5));
                rings.subtract(new Area(disc(0, 0, 0.36)));
                rings.add(new Area(disc(0, 0, 0.22)));
                rings.subtract(new Area(disc(0, 0, 0.1)));
                yield rings;
            }
            case DEAD_ZONE -> {
                // a ring struck through: nothing here
                Area ring = new Area(disc(0, 0, 0.48));
                ring.subtract(new Area(disc(0, 0, 0.3)));
                ring.add(new Area(new BasicStroke(0.18f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND)
                        .createStrokedShape(new Line2D.Double(-0.34, -0.34, 0.34, 0.34))));
                yield ring;
            }
            case REVEALED -> {
                // an eye, its pupil cut through
                Path2D.Double eye = new Path2D.Double();
                eye.moveTo(-0.52, 0);
                eye.quadTo(0, -0.56, 0.52, 0);
                eye.quadTo(0, 0.56, -0.52, 0);
                eye.closePath();
                Area open = new Area(eye);
                open.subtract(new Area(disc(0, 0, 0.14)));
                yield open;
            }
            case WET -> threeDrops();
            // what has no place on the belt still has a sign, should a belt ever hold it
            case CHILL, AMBERED, BURN, FREEZE, DAZED, DOOM, BLIGHT, BACKLASH, EFFIGY, SILENCED, ANCHORED, DRAGGED, TARRED, BLEEDING, SOULFIRE,
                    SHIELD, INVISIBLE, SPRINTING, SPELLPROOF, UNYIELDING, HEAL, POISON, IRRADIATED, SELECTION, DISRUPTION,
                    SPAWN_BURST, CRIT_SPARK, AFFIXED, RANK_CHEVRON, RANK_ELITE, RANK_CHAMPION, RANK_BOSS,
                    HASTENED, RESOLVE, EN_GARDE, KNEELING, SEALED, AIM, BLOCKED ->
                disc(0, 0, 0.42);
        };
    }

    /** The bead that stands for a sign too small to draw: a few shapes, shared by signs whose colours lie far apart. */
    static Shape beadOf(MarkerLook look) {
        return switch (look) {
            case EXPOSED, WITHERED, REVEALED -> poly(0, -0.56, 0.5, 0, 0, 0.56, -0.5, 0);
            case SINGED, SICKENED -> poly(0, -0.52, 0.52, 0.42, -0.52, 0.42);
            case PRIORITY, SUNDERED -> poly(-0.52, -0.42, 0.52, -0.42, 0, 0.52);
            case CRACKED, UNRAVELED, SCORCHED -> poly(-0.43, -0.43, 0.43, -0.43, 0.43, 0.43, -0.43, 0.43);
            case VULNERABLE, TOLL, AGES, DEAD_ZONE, WET,
                    CHILL, AMBERED, BURN, FREEZE, DAZED, DOOM, BLIGHT, BACKLASH, EFFIGY, SILENCED, ANCHORED, DRAGGED, TARRED, BLEEDING, SOULFIRE,
                    SHIELD, INVISIBLE, SPRINTING, SPELLPROOF, UNYIELDING, HEAL, POISON, IRRADIATED, SELECTION, DISRUPTION,
                    SPAWN_BURST, CRIT_SPARK, AFFIXED, RANK_CHEVRON, RANK_ELITE, RANK_CHAMPION, RANK_BOSS,
                    HASTENED, RESOLVE, EN_GARDE, KNEELING, SEALED, AIM, BLOCKED ->
                disc(0, 0, 0.5);
        };
    }

    /** Three drops falling side by side, the middle one lowest. */
    private static Shape threeDrops() {
        Area drops = new Area();
        for (double[] at : new double[][] {{-0.34, -0.12, 0.17}, {0.02, 0.24, 0.24}, {0.38, -0.2, 0.15}}) {
            drops.add(new Area(disc(at[0], at[1], at[2])));
            drops.add(new Area(poly(at[0] - at[2] * 0.86, at[1] - at[2] * 0.5, at[0], at[1] - at[2] * 2.3, at[0] + at[2] * 0.86, at[1] - at[2] * 0.5)));
        }
        return drops;
    }

    /** A bell and its clapper. */
    static Shape bell() {
        Path2D.Double bell = new Path2D.Double();
        bell.moveTo(-0.46, 0.28);
        bell.curveTo(-0.3, 0.16, -0.36, -0.46, 0, -0.46);
        bell.curveTo(0.36, -0.46, 0.3, 0.16, 0.46, 0.28);
        bell.closePath();
        Area rung = new Area(bell);
        rung.add(new Area(disc(0, 0.36, 0.13)));
        return rung;
    }

    /** A spool, its thread wound fat between two flanges and one loose end curling off it, so it never reads as a letter. */
    private static Shape spool() {
        Area spool = new Area(new RoundRectangle2D.Double(-0.36, -0.5, 0.58, 0.16, 0.08, 0.08));
        spool.add(new Area(new RoundRectangle2D.Double(-0.36, 0.34, 0.58, 0.16, 0.08, 0.08)));
        spool.add(new Area(new Ellipse2D.Double(-0.3, -0.38, 0.46, 0.76)));
        Path2D.Double loose = new Path2D.Double();
        loose.moveTo(0.1, 0.12);
        loose.curveTo(0.38, 0.0, 0.5, 0.2, 0.42, 0.36);
        loose.curveTo(0.36, 0.48, 0.5, 0.56, 0.56, 0.48);
        spool.add(new Area(new BasicStroke(0.11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(loose)));
        return spool;
    }

    /** A flame: one tall tip, a smaller tongue to its side. */
    private static Shape flame() {
        Path2D.Double flame = new Path2D.Double();
        flame.moveTo(0, 0.5);
        flame.curveTo(-0.34, 0.5, -0.46, 0.2, -0.3, -0.16);
        flame.curveTo(-0.22, 0.0, -0.16, 0.04, -0.08, 0.02);
        flame.curveTo(-0.12, -0.2, 0.0, -0.4, 0.1, -0.54);
        flame.curveTo(0.2, -0.3, 0.44, -0.08, 0.4, 0.2);
        flame.curveTo(0.36, 0.42, 0.18, 0.5, 0, 0.5);
        flame.closePath();
        return flame;
    }

    /** A splash of char: a ragged burst. */
    private static Shape splash() {
        double[] reach = {0.5, 0.36, 0.46, 0.4, 0.5, 0.34, 0.44};
        Path2D.Double splash = new Path2D.Double();
        for (int i = 0; i < reach.length * 2; i++) {
            double r = i % 2 == 0 ? reach[i / 2] : 0.24;
            double angle = -Math.PI / 2 + i * Math.PI / reach.length;
            if (i == 0) {
                splash.moveTo(Math.cos(angle) * r, Math.sin(angle) * r);
            } else {
                splash.lineTo(Math.cos(angle) * r, Math.sin(angle) * r);
            }
        }
        splash.closePath();
        return splash;
    }

    /** A drop. */
    private static Shape drop() {
        Path2D.Double drop = new Path2D.Double();
        drop.moveTo(0, -0.52);
        drop.curveTo(0.16, -0.26, 0.38, -0.06, 0.38, 0.16);
        drop.curveTo(0.38, 0.62, -0.38, 0.62, -0.38, 0.16);
        drop.curveTo(-0.38, -0.06, -0.16, -0.26, 0, -0.52);
        drop.closePath();
        return drop;
    }

    /** A leaf on its stalk, slanting. */
    private static Shape leaf() {
        Path2D.Double leaf = new Path2D.Double();
        leaf.moveTo(-0.3, 0.3);
        leaf.curveTo(-0.38, -0.16, 0.02, -0.46, 0.48, -0.46);
        leaf.curveTo(0.46, 0.0, 0.14, 0.34, -0.3, 0.3);
        leaf.closePath();
        Area stalked = new Area(leaf);
        stalked.add(new Area(new BasicStroke(0.12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                .createStrokedShape(new Line2D.Double(-0.3, 0.3, -0.46, 0.48))));
        return stalked;
    }

    private static Path2D.Double shield() {
        Path2D.Double shield = new Path2D.Double();
        shield.moveTo(-0.4, -0.42);
        shield.lineTo(0.4, -0.42);
        shield.curveTo(0.42, 0.05, 0.25, 0.3, 0, 0.48);
        shield.curveTo(-0.25, 0.3, -0.42, 0.05, -0.4, -0.42);
        shield.closePath();
        return shield;
    }
}
