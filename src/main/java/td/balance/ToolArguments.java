package td.balance;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * A balance tool's command line: {@code --name value} and {@code --flag}. One that says anything the tool does not take is
 * refused, for a run that went on without it would measure, and store, something else than was asked.
 */
record ToolArguments(Map<String, String> values, Set<String> flags) {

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

    Optional<String> value(String name) {
        return Optional.ofNullable(this.values.get(name));
    }

    boolean has(String flag) {
        return this.flags.contains(flag);
    }
}
