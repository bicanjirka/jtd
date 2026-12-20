package td.ui.enemy;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/** Pieces of one solid matter lying on the ground or flying over it: their lit faces, and their sides below them. */
final class SolidPieces {

    private final Path2D.Double faces = AuraShapes.path();
    private final Path2D.Double sides = AuraShapes.path();

    /** Adds the piece through {@code corners}, {@code thick} in board pixels. */
    void add(double thick, double[][] corners) {
        AuraShapes.add(this.faces, corners);
        double[][] below = new double[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            below[i] = new double[] {corners[i][0], corners[i][1] + thick};
        }
        AuraShapes.add(this.sides, below);
    }

    void paint(Graphics2D g2, Color face, Color side, double alpha) {
        AuraShapes.fill(g2, side, alpha, this.sides);
        AuraShapes.fill(g2, face, alpha, this.faces);
    }
}
