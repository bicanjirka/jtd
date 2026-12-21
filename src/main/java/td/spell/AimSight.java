package td.spell;

import td.tower.Tower;
import td.tower.spell.AimMark;

import java.util.List;
import java.util.Optional;

/** What a frame draws of an aim: whether a cast there would land, the tower that would cast, and what it would reach. */
public record AimSight(boolean valid, Optional<Tower> caster, List<AimMark> marks) {

    private static final AimSight NONE = new AimSight(false, Optional.empty(), List.of());

    public AimSight {
        marks = List.copyOf(marks);
    }

    /** No cast to show: nothing ready, or no aim. */
    public static AimSight none() {
        return NONE;
    }
}
