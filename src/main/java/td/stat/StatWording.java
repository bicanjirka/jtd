package td.stat;

import td.term.TermNumbers;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * How every stat's value and every change to one read, on rows and in prose alike: a value in its unit with its
 * meaning, a change by its kind ({@code "+0.5 cells"}, {@code "+25%"}, {@code "x0.7"}, {@code "= 0"},
 * {@code "at most 75%"}).
 *
 * @param cellPixels the board's cell size, for a stat stored in pixels
 */
public record StatWording(float cellPixels) {

    public StatReading read(StatTerm stat, float value) {
        return this.read(stat, value, value);
    }

    /** {@code value} of a stat that starts at {@code base}, which decides its unit, so no change to the value moves it. */
    public StatReading read(StatTerm stat, float value, float base) {
        StatUnit unit = stat.unit();
        float shown = unit.shown(value, this.cellPixels);
        StatReading plain = new StatReading("", unit.number(shown), unit.word(shown), stat.inline(value));
        if (!unit.readsAsSpacing(base)) {
            return plain;
        }
        return shown > 0f ? new StatReading("every ", TermNumbers.number(1f / shown), "s", Optional.of("· " + plain.text()))
                : new StatReading("", "never", "", Optional.empty());
    }

    /** {@code value} with its unit, as prose quotes it: {@code "4.5 cells"}. */
    public String value(StatTerm stat, float value) {
        return this.read(stat, value).text();
    }

    /** What {@code modifier} does to {@code stat}, each part by its kind, joined with ", ". */
    public String change(StatTerm stat, StatModifier modifier) {
        return this.change(stat, modifier, stat);
    }

    /** What {@code modifier} does to {@code stat} as {@code row}, the row it moves, counts it. */
    public String change(StatTerm stat, StatModifier modifier, StatTerm row) {
        StatUnit unit = stat.unit();
        List<String> parts = new ArrayList<>();
        if (modifier.hasSetValue()) {
            parts.add("= " + this.value(stat, modifier.setTo()));
        }
        if (modifier.flat() != 0f) {
            float shown = unit.shown(modifier.flat(), this.cellPixels);
            String number = unit.signed(shown);
            String word = unit.countedIn(row.unit()).word(shown);
            parts.add(word.isEmpty() ? number : number + " " + word);
        }
        if (modifier.percentAdd() != 0f) {
            parts.add(TermNumbers.signedPercent(modifier.percentAdd()));
        }
        if (modifier.multiply() != 1f) {
            parts.add(TermNumbers.times(modifier.multiply()));
        }
        if (modifier.hasCap()) {
            parts.add(modifier.capShareOfBase() == 0f ? "at most " + this.value(stat, 0f)
                    : "at most " + TermNumbers.percent(modifier.capShareOfBase()));
        }
        return String.join(", ", parts);
    }
}
