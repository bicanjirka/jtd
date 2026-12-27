package td.ui.number;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.StringJoiner;

/**
 * A value of every {@link DamageNumberKnob}. It reads and writes the knobs as typed text, {@code enemy=2 region=5},
 * which is what the {@code jtd.numbers} system property and the board previews take.
 */
public final class DamageNumberTuning {

    private static final String OFF = "off";
    private static final DamageNumberTuning DEFAULTS = defaultsOfTheKnobs();

    private final float[] values;

    private DamageNumberTuning(float[] values) {
        this.values = values;
    }

    /** Every knob where it starts. */
    public static DamageNumberTuning defaults() {
        return DEFAULTS;
    }

    private static DamageNumberTuning defaultsOfTheKnobs() {
        DamageNumberKnob[] knobs = DamageNumberKnob.values();
        float[] values = new float[knobs.length];
        for (DamageNumberKnob knob : knobs) {
            values[knob.ordinal()] = knob.initial();
        }
        return new DamageNumberTuning(values);
    }

    /** The knob's value; a cap that is off reads as positive infinity. */
    public float value(DamageNumberKnob knob) {
        return this.values[knob.ordinal()];
    }

    /** This tuning with {@code knob} at {@code value}. */
    public DamageNumberTuning with(DamageNumberKnob knob, float value) {
        float[] changed = this.values.clone();
        changed[knob.ordinal()] = value;
        return new DamageNumberTuning(changed);
    }

    /** Every knob as {@code word=value}, in the knobs' order, a lifted cap as {@code word=off}. */
    public String text() {
        StringJoiner text = new StringJoiner(" ");
        for (DamageNumberKnob knob : DamageNumberKnob.values()) {
            text.add(knob.word() + "=" + shown(this.value(knob)));
        }
        return text.toString();
    }

    /** This tuning changed by the {@code word=value} pairs typed in {@code text}; a pair it cannot take is refused by name. */
    public TuningReading reading(String text) {
        TuningReading reading = new TuningReading.Read(this);
        for (String pair : text.trim().split("\\s+")) {
            if (!pair.isEmpty()) {
                reading = switch (reading) {
                    case TuningReading.Read read -> read.tuning().readingOne(pair);
                    case TuningReading.Refused refused -> refused;
                };
            }
        }
        return reading;
    }

    private TuningReading readingOne(String pair) {
        int equals = pair.indexOf('=');
        if (equals < 0) {
            return new TuningReading.Refused("Type a knob as word=value, not " + pair);
        }
        String word = pair.substring(0, equals).toLowerCase(Locale.ROOT);
        String typed = pair.substring(equals + 1).toLowerCase(Locale.ROOT);
        return knobNamed(word)
                .map(knob -> this.readingOf(knob, typed))
                .orElseGet(() -> new TuningReading.Refused("No knob " + word));
    }

    private TuningReading readingOf(DamageNumberKnob knob, String typed) {
        if (typed.equals(OFF) && knob.offAllowed()) {
            return new TuningReading.Read(this.with(knob, Float.POSITIVE_INFINITY));
        }
        float value = parsed(typed);
        if (!(value >= knob.least() && value <= knob.most())) {
            return new TuningReading.Refused(rangeOf(knob));
        }
        return new TuningReading.Read(this.with(knob, value));
    }

    /** One line per knob: its word, its value now, its range and what it does. */
    public String listing() {
        StringJoiner listing = new StringJoiner("\n");
        for (DamageNumberKnob knob : DamageNumberKnob.values()) {
            listing.add(String.format(Locale.ROOT, "%s=%s  (%s to %s%s)  %s", knob.word(), shown(this.value(knob)),
                    shown(knob.least()), shown(knob.most()), knob.offAllowed() ? " or off" : "", knob.what()));
        }
        return listing.toString();
    }

    boolean critsAlways() {
        return this.value(DamageNumberKnob.CRITS) >= 0.5f;
    }

    KillRule kills() {
        return KillRule.values()[Math.round(this.value(DamageNumberKnob.KILLS))];
    }

    boolean measuredInPoints() {
        return this.value(DamageNumberKnob.MEASURE) >= 0.5f;
    }

    private static Optional<DamageNumberKnob> knobNamed(String word) {
        for (DamageNumberKnob knob : DamageNumberKnob.values()) {
            if (knob.word().equals(word)) {
                return Optional.of(knob);
            }
        }
        return Optional.empty();
    }

    private static float parsed(String typed) {
        try {
            return Float.parseFloat(typed);
        } catch (NumberFormatException notANumber) {
            return Float.NaN;
        }
    }

    private static String rangeOf(DamageNumberKnob knob) {
        return knob.word() + " must be from " + shown(knob.least()) + " to " + shown(knob.most())
                + (knob.offAllowed() ? " or off" : "");
    }

    private static String shown(float value) {
        if (Float.isInfinite(value)) {
            return OFF;
        }
        if (value == Math.rint(value)) {
            return Integer.toString((int) value);
        }
        return Float.toString(value);
    }

    @Override
    public boolean equals(Object other) {
        return other == this || (other != null && other.getClass() == DamageNumberTuning.class
                && Arrays.equals(this.values, ((DamageNumberTuning) other).values));
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(this.values);
    }

    @Override
    public String toString() {
        return this.text();
    }
}
