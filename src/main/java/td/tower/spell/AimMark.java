package td.tower.spell;

import td.enemy.EnemyMob;
import td.path.Vec2;

import java.util.List;

/** One thing an aim shows on the board, in board pixels: what the spell would reach, touch or take. */
public sealed interface AimMark {

    /** Whether it is a unit the spell would take. */
    default boolean isUnit() {
        return switch (this) {
            case Unit _, Ally _ -> true;
            case Ring _, Around _, Strike _, Lane _, Lit _, Shot _, Stone _, Stretch _ -> false;
        };
    }

    /** A circle: what the spell reaches, how far it looks. */
    record Ring(Vec2 at, float radius, Role role) implements AimMark {
    }

    /** A circle round {@code enemy}, which moves with it. */
    record Around(EnemyMob enemy, float radius, Role role) implements AimMark {
    }

    /** A plane's way from where it comes onto the board to where it leaves, and what it drops on it, the first first. */
    record Strike(Vec2 from, Vec2 to, List<Landing> landings) implements AimMark {

        public Strike {
            landings = List.copyOf(landings);
        }
    }

    /** Where a shell would land, blasting {@code radius} round, and what is special about it. */
    record Landing(Vec2 at, float radius, Shell shell) {
    }

    /** What a landing shell is, as far as an aim tells them apart. */
    enum Shell {
        PLAIN,
        /** It calls more fire onto itself. */
        CALLING,
        NUKE
    }

    /** The way of a shot from {@code from} to {@code to}, hurting what it passes within {@code width} of its line. */
    record Shot(Vec2 from, EnemyMob to, float width) implements AimMark {
    }

    /** A straight band from {@code from} to {@code to}, {@code width} across. */
    record Lane(Vec2 from, Vec2 to, float width) implements AimMark {
    }

    /** The enemy the spell would take. */
    record Unit(EnemyMob enemy) implements AimMark {
    }

    /** A tower the spell would take, standing at {@code at}, named {@code name}. */
    record Ally(Vec2 at, String name) implements AimMark {
    }

    /** A tower standing at {@code at} that the light would reach. */
    record Lit(Vec2 at) implements AimMark {
    }

    /** Where a stone would stand, {@code radius} round. */
    record Stone(Vec2 at, float radius) implements AimMark {
    }

    /** A stretch of one path, by distance along it in pixels, and what it stands for. */
    record Stretch(int pathIndex, double from, double to, StretchRole role) implements AimMark {
    }

    /** What a ring stands for. */
    enum Role {
        REACH,
        SNAP
    }

    /** What a stretch of a path stands for. */
    enum StretchRole {
        /** Where the crowd a stone would hold waits, stopped at the stretch's end. */
        CROWD,
        /** Where an enemy must be for the spell to take it. */
        PREY
    }
}
