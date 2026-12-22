package td.ui.render;

import td.path.Vec2;

import java.util.List;

/**
 * What a frame shows of the spell in the player's hand, in board pixels: what it would reach on the ground, and over it
 * what it would take and which tower would cast it. Red where a cast would not land.
 */
public sealed interface AimDraw extends PlayerSpellDraw permits AimGroundDraw, AimSignDraw {

    /** Whether a cast there would land. */
    boolean valid();

    /** A circle about {@code x}, {@code y}. */
    record Circle(float x, float y, float radius) {
    }

    /** A circle on the ground about {@code x}, {@code y}, and what it stands for. */
    record Ring(float x, float y, float radius, RingRole role) {
    }

    /** What a ring on the ground stands for. */
    enum RingRole {
        /** All the spell reaches. */
        REACH,
        /** How far it looks for what it takes. */
        SNAP,
        /** Where a shell lands, as wide as it blasts. */
        LANDING,
        /** Where a shell lands that calls more fire onto itself. */
        CALLED,
        /** Where a Nuke lands. */
        NUKE;

        /** Whether it is where a shell lands, so a strike's line runs through it and its middle is marked. */
        public boolean landsShell() {
            return switch (this) {
                case LANDING, CALLED, NUKE -> true;
                case REACH, SNAP -> false;
            };
        }
    }

    /** A straight band from one end to the other, {@code width} across. */
    record Band(float fromX, float fromY, float toX, float toY, float width) {
    }

    /** A stretch of a lane along {@code points}, {@code width} across, and what it stands for. */
    record Trail(List<Vec2> points, float width, TrailRole role) {

        public Trail {
            points = List.copyOf(points);
        }
    }

    /** What a stretch of a lane stands for. */
    enum TrailRole {
        /** Where a crowd would wait, stopped at its last point. */
        CROWD,
        /** Where an enemy must be for the spell to take it. */
        PREY
    }

    /** A square whose top left is {@code x}, {@code y}. */
    record Square(float x, float y, float side) {
    }

    /** Words at {@code x}, {@code y}, centred on it. */
    record Label(String text, float x, float y) {
    }
}
