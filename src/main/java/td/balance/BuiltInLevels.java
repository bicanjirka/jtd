package td.balance;

import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;

import java.util.Locale;

/** The built-in levels as a balance tool's arguments name them. */
final class BuiltInLevels {

    private BuiltInLevels() {
    }

    /** The first level whose name contains {@code word}, in either case. */
    static LevelDefinition named(String word) {
        String part = word.toLowerCase(Locale.ROOT);
        return new BuiltInLevelCatalog().levels().stream()
                .filter(level -> level.name().toLowerCase(Locale.ROOT).contains(part)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No level is named like " + word));
    }
}
