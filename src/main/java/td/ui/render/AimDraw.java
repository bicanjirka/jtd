package td.ui.render;

import td.path.Vec2;

import java.util.List;
import java.util.Optional;

/**
 * What a frame shows of the spell in the player's hand, in board pixels: what it would reach on the ground, and over
 * everything what it would take and which tower would cast it.
 */
public sealed interface AimDraw extends PlayerSpellDraw permits AimGroundDraw, AimSignDraw {

    /** The spell in hand, whose colour its marks wear. */
    SpellLook spell();

    /** A circle about {@code x}, {@code y}. */
    record Circle(float x, float y, float radius) {
    }

    /** A straight way from one point to another. */
    record Way(float fromX, float fromY, float toX, float toY) {

        public double length() {
            return Math.hypot(this.toX - this.fromX, this.toY - this.fromY);
        }

        public double heading() {
            return Math.atan2(this.toY - this.fromY, this.toX - this.fromX);
        }
    }

    /** One mark on the ground, under everything that stands. */
    sealed interface Ground {
    }

    /** All a spell cast at a spot reaches. */
    record Reach(Circle circle) implements Ground {
    }

    /** How far a spell looks for what it takes. */
    record Search(Circle circle) implements Ground {
    }

    /** The lit ground under a unit the spell takes. */
    record Footlight(Circle circle) implements Ground {
    }

    /** A plane's way across the board and the shells it drops on it, the first to fall first. */
    record Strike(Way way, List<Landing> landings) implements Ground {

        public Strike {
            landings = List.copyOf(landings);
        }
    }

    /** Where a shell lands, as wide as it blasts, and what is special about it. */
    record Landing(Circle circle, Shell shell) {
    }

    /** What a landing shell is, as far as an aim tells them apart. */
    enum Shell {
        PLAIN,
        /** It calls more fire onto itself. */
        CALLING,
        NUKE
    }

    /** A flight across the board, burning {@code width} across. */
    record Flight(Way way, float width) implements Ground {
    }

    /** A shot's way, hurting what it passes within {@code reach} of its line, its two ends' rounds included. */
    record Shot(Way way, float reach) implements Ground {
    }

    /** A stretch of a lane along {@code points}, {@code width} across, and what it stands for. */
    record Trail(List<Vec2> points, float width, TrailRole role) implements Ground {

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

    /** The ground a stone would stand on. */
    record Footing(Circle circle) implements Ground {
    }

    /** One sign over everything, flat and facing the viewer. */
    sealed interface Sign {
    }

    /** A unit the spell would take; {@code open} from 1, just found, to 0, held; the one aimed at is {@code chosen}. */
    record Lock(Circle unit, float open, boolean chosen) implements Sign {
    }

    /** A place or a unit nothing can be done at. */
    record Cross(Circle at) implements Sign {
    }

    /** The spell's own mark, {@code size} from its middle to its edge, its top turned by {@code turn} radians. */
    record Emblem(float x, float y, float size, float turn) implements Sign {
    }

    /** A line of dots from where the player points to what the aim takes. */
    record Leader(Way way) implements Sign {
    }

    /** The tower that would cast. */
    record Caster(Circle tower) implements Sign {
    }

    /** The unit's name centred on {@code x}, {@code y}, held between the board's sides, and why it is refused, if it is. */
    record Label(String name, Optional<String> refusal, float x, float y, float boardWidth) implements Sign {
    }
}
