package td.ui.tower;

import td.ui.render.ArrowDraw;
import td.ui.render.MissileDraw;
import td.ui.render.PlaneDraw;
import td.ui.render.PlaneShadowDraw;
import td.ui.render.ProjectileDraw;
import td.ui.render.ShellDraw;

import java.awt.Graphics2D;

/**
 * Paints what flies on its own: shells, missiles and arrows, each with its tail. They are flat, in one light on every level.
 */
public final class ProjectilePainter {

    private ProjectilePainter() {
    }

    /** Paints {@code projectile} on a board of {@code scale} pixels a cell. */
    public static void paint(Graphics2D g2, ProjectileDraw projectile, int scale) {
        switch (projectile) {
            case ShellDraw shell -> ShellArt.paint(g2, shell, scale);
            case MissileDraw missile -> MissileArt.paint(g2, missile, scale);
            case ArrowDraw arrow -> ArrowArt.paint(g2, arrow);
            case PlaneDraw plane -> PlaneArt.paint(g2, plane);
            case PlaneShadowDraw shadow -> PlaneArt.paintShadow(g2, shadow);
        }
    }
}
