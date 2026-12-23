package td.ui.sheet;

import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;

/** How a name breaks to stay narrow: whole where it fits, else at the space that leaves its longer line shortest. Pure. */
final class TwoLineName {

    private TwoLineName() {
    }

    /** {@code name}'s one or two lines for {@code room} px, each text as wide as {@code widthOf} says. */
    static List<String> of(String name, int room, ToIntFunction<String> widthOf) {
        if (widthOf.applyAsInt(name) <= room) {
            return List.of(name);
        }
        return IntStream.range(0, name.length()).filter(i -> name.charAt(i) == ' ')
                .mapToObj(i -> List.of(name.substring(0, i), name.substring(i + 1)))
                .min(Comparator.comparingInt(lines -> lines.stream().mapToInt(widthOf).max().orElse(0)))
                .orElseGet(() -> List.of(name));
    }
}
