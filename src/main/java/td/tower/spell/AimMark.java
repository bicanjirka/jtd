package td.tower.spell;

import td.enemy.EnemyMob;
import td.path.Vec2;

/** One thing an aim shows on the board, in board pixels: what the spell would reach, touch or take. */
public sealed interface AimMark {

    /** A circle: what the spell reaches, where it snaps to, where a shell lands. */
    record Ring(Vec2 at, float radius, Role role) implements AimMark {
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

    /** One board cell the spell would fall on. */
    record Cell(int cellX, int cellY) implements AimMark {
    }

    /** A stretch of one path, by distance along it in pixels. */
    record Stretch(int pathIndex, double from, double to) implements AimMark {
    }

    /** What a ring stands for. */
    enum Role {
        REACH,
        SNAP,
        LANDING,
        CALLED
    }
}
