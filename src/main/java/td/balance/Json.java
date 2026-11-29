package td.balance;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** JSON text, written by hand for the one page that embeds its data: values are composed as already-written text. */
final class Json {

    private Json() {
    }

    /** {@code text} as a JSON string, safe inside a script element. */
    static String text(String text) {
        StringBuilder quoted = new StringBuilder("\"");
        for (char letter : text.toCharArray()) {
            switch (letter) {
                case '"' -> quoted.append("\\\"");
                case '\\' -> quoted.append("\\\\");
                case '\n' -> quoted.append("\\n");
                case '\r', '\t' -> quoted.append(' ');
                case '<' -> quoted.append("\\u003c");
                default -> quoted.append(letter);
            }
        }
        return quoted.append('"').toString();
    }

    /** {@code value} as a JSON number, {@code null} when it is none. */
    static String number(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return "null";
        }
        return value == Math.rint(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.4f", value);
    }

    /** An array of {@code values}, each already JSON. */
    static String list(Collection<String> values) {
        return values.stream().collect(Collectors.joining(",", "[", "]"));
    }

    /** An array of {@code texts} as strings. */
    static String texts(Collection<String> texts) {
        return list(texts.stream().map(Json::text).toList());
    }

    /** An object of {@code fields}, each value already JSON, in their order. */
    static String object(Map<String, String> fields) {
        return fields.entrySet().stream().map(field -> text(field.getKey()) + ":" + field.getValue())
                .collect(Collectors.joining(",", "{", "}"));
    }

    /** A sheet as stored, an array of its rows, each an array of strings. */
    static String table(List<List<String>> rows) {
        return list(rows.stream().map(Json::texts).toList());
    }
}
