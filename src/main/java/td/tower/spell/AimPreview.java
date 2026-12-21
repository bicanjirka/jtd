package td.tower.spell;

import java.util.List;

/** What a cast at one aim would do: whether it may be cast there, and what the aim shows of it. */
public record AimPreview(boolean valid, List<AimMark> marks) {

    public AimPreview {
        marks = List.copyOf(marks);
    }

    /** An aim the spell may not be cast at, showing {@code marks}. */
    public static AimPreview invalid(List<AimMark> marks) {
        return new AimPreview(false, marks);
    }

    /** An aim the spell may be cast at, showing {@code marks}. */
    public static AimPreview valid(List<AimMark> marks) {
        return new AimPreview(true, marks);
    }

    /** An aim the spell may be cast at when {@code valid}, showing {@code marks}. */
    public static AimPreview of(boolean valid, List<AimMark> marks) {
        return new AimPreview(valid, marks);
    }
}
