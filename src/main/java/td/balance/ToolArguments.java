package td.balance;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * A balance tool's command line: {@code --name value} and {@code --flag}. One that says anything the tool does not take is
 * refused, for a run that went on without it would measure, and store, something else than was asked.
 */
record ToolArguments(Map<String, String> values, Set<String> flags) {

    static final String FULL = "--full";
    private static final Path MANUAL = Path.of("docs", "BALANCE.md");
    private static final String WHICH_RUN = "## Which run a change needs";

    ToolArguments {
        values = Map.copyOf(values);
        flags = Set.copyOf(flags);
    }

    /** {@code args} read by what the tool takes: the names of its {@code valued} arguments and its {@code flags}. */
    static ToolArguments of(String[] args, Set<String> valued, Set<String> flags) {
        Map<String, String> values = new HashMap<>();
        Set<String> given = new HashSet<>();
        for (int i = 0; i < args.length; i++) {
            if (flags.contains(args[i])) {
                given.add(args[i]);
            } else if (valued.contains(args[i]) && i + 1 < args.length && !args[i + 1].startsWith("--")) {
                values.put(args[i], args[i + 1]);
                i++;
            } else {
                throw new IllegalArgumentException("Cannot read '" + args[i] + "'. It takes " + new TreeSet<>(valued)
                        + ", each with a value" + (flags.isEmpty() ? "" : ", and " + new TreeSet<>(flags)));
            }
        }
        return new ToolArguments(values, given);
    }

    /**
     * These, if they say how far the run goes: what it measures by one of {@code scopes}, or all of it by {@link #FULL}. A
     * whole stage takes minutes, so it is asked for and never what a run does because nothing was said.
     */
    ToolArguments scopedBy(String... scopes) {
        if (!this.has(FULL) && Arrays.stream(scopes).noneMatch(this.values::containsKey) && Arrays.stream(scopes).noneMatch(this::has)) {
            throw new IllegalArgumentException("Say what to measure with " + String.join(" or ", scopes) + ", or the whole stage"
                    + " with " + FULL + ".\n" + whichRun());
        }
        return this;
    }

    /** The table of which run a change needs, as the manual has it. */
    private static String whichRun() {
        try {
            String manual = Files.readString(MANUAL);
            int from = manual.indexOf(WHICH_RUN);
            return from < 0 ? "See " + MANUAL : manual.substring(from, manual.indexOf("\n## ", from + 1)).strip();
        } catch (IOException e) {
            return "Which run a change needs: " + MANUAL + " of the repository";
        }
    }

    /** The comma-separated words of {@code name}, in lower case; none when it was not given. */
    Set<String> words(String name) {
        return this.value(name).map(text -> Arrays.stream(text.toLowerCase(Locale.ROOT).split(","))
                .collect(Collectors.<String, Set<String>>toCollection(LinkedHashSet::new))).orElse(Set.of());
    }

    Optional<String> value(String name) {
        return Optional.ofNullable(this.values.get(name));
    }

    boolean has(String flag) {
        return this.flags.contains(flag);
    }
}
