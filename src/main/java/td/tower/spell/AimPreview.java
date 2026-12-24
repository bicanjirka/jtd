package td.tower.spell;

import java.util.List;
import java.util.Optional;

/**
 * What a cast at one aim would do: whether it may be cast there, what the aim shows of it, and why the unit it is aimed
 * at is refused, if one is.
 */
public record AimPreview(boolean valid, List<AimMark> marks, Optional<AimRefusal> refusal) {

    public AimPreview {
        marks = List.copyOf(marks);
    }

    /** An aim the spell may not be cast at, showing {@code marks}. */
    public static AimPreview invalid(List<AimMark> marks) {
        return of(false, marks);
    }

    /** An aim the spell may be cast at when {@code valid}, showing {@code marks}. */
    public static AimPreview of(boolean valid, List<AimMark> marks) {
        return new AimPreview(valid, marks, Optional.empty());
    }

    /** An aim at one unit, showing {@code marks}: cast there when {@code ready}, unless the unit is refused. */
    public static AimPreview atUnit(boolean ready, Optional<AimRefusal> refusal, List<AimMark> marks) {
        return new AimPreview(ready && refusal.isEmpty(), marks, refusal);
    }
}
