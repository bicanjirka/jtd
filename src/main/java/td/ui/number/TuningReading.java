package td.ui.number;

/** What typed knobs read as: the tuning they make, or why they make none. */
public sealed interface TuningReading {

    /** The typed knobs made {@code tuning}. */
    record Read(DamageNumberTuning tuning) implements TuningReading {
    }

    /** The typed knobs were refused, for the reason {@code problem} gives. */
    record Refused(String problem) implements TuningReading {
    }
}
