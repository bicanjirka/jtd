package td.balance;

import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

/** The built-in levels and the bench level as a balance tool's arguments name them. */
final class BuiltInLevels {

    private BuiltInLevels() {
    }

    /** The first level whose name contains {@code word}, in either case. */
    static LevelDefinition named(String word) {
        return all().filter(level -> isNamed(level, word)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No level is named like " + word));
    }

    /** Every level whose name contains one of {@code words}, in either case; without words the player's, not the bench. */
    static List<LevelDefinition> asked(Set<String> words) {
        return words.isEmpty() ? new BuiltInLevelCatalog().levels()
                : all().filter(level -> words.stream().anyMatch(word -> isNamed(level, word))).toList();
    }

    private static Stream<LevelDefinition> all() {
        BuiltInLevelCatalog catalog = new BuiltInLevelCatalog();
        return Stream.concat(catalog.levels().stream(), Stream.of(catalog.bench()));
    }

    private static boolean isNamed(LevelDefinition level, String word) {
        return level.name().toLowerCase(Locale.ROOT).contains(word.toLowerCase(Locale.ROOT));
    }
}
