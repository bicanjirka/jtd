package td;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * What a harness run comes to, in one word and the step that follows it: whoever reads the last lines needs to know
 * nothing else. A brief run leaves room for its noise on both sides of a limit and sends what falls there to a full one.
 */
record HarnessVerdict(List<String> lines, Outcome outcome) {

    /** In the order of how much they ask of the reader, the least first. */
    enum Outcome {
        WITHIN, CLOSE, SLOWER, OVER, NO_VERDICT
    }

    private static final double SURELY_WITHIN = 0.9;
    private static final double SURELY_OVER = 1.1;
    /** How much further apart two runs may lie when the machine was another between them. */
    private static final double ACROSS_SITTINGS = 1.05;
    private static final double PERCENT = 100.0;

    HarnessVerdict {
        lines = List.copyOf(lines);
    }

    /** What it was measured with: at full length or briefly, and the slowest reading of the machine round it. */
    record Conditions(boolean full, MachineSpeedProbe.Reading machine) {

        double slowness() {
            return this.machine.ratio().orElse(1.0);
        }
    }

    static HarnessVerdict of(List<HarnessFigure> figures, Conditions conditions, Optional<HarnessBase> base) {
        if (conditions.machine().tooSlow()) {
            return new HarnessVerdict(List.of(noneAt(conditions.machine())), Outcome.NO_VERDICT);
        }
        HarnessVerdict ofLimits = ofLimits(figures, conditions);
        return base.map(earlier -> ofLimits.and(ofBase(figures, conditions, earlier))).orElse(ofLimits);
    }

    /** What to do about a machine too slow to judge anything on. */
    static String noneAt(MachineSpeedProbe.Reading machine) {
        return String.format(Locale.ROOT, "NO VERDICT: the machine reads %.2f times slow: run it again; twice in a row, stop and"
                + " say so (docs/TOOLING.md, \"Check the hardware before a run you judge\"; after a change of machine, delete %s)",
                machine.ratio().orElse(1.0), MachineSpeedProbe.bestFile());
    }

    private HarnessVerdict and(HarnessVerdict other) {
        List<String> both = new ArrayList<>(this.lines);
        both.addAll(other.lines);
        return new HarnessVerdict(both, this.outcome.compareTo(other.outcome) >= 0 ? this.outcome : other.outcome);
    }

    private static HarnessVerdict ofLimits(List<HarnessFigure> figures, Conditions conditions) {
        List<HarnessFigure> limited = figures.stream().filter(figure -> figure.limit().isPresent()).toList();
        if (limited.isEmpty()) {
            return new HarnessVerdict(List.of("NOT JUDGED: no game looks like this; it tells what a look costs in a crowd."),
                    Outcome.WITHIN);
        }
        List<HarnessFigure> over = limited.stream().filter(figure -> outcomeOf(figure, conditions.full()) == Outcome.OVER).toList();
        if (!over.isEmpty() && !conditions.machine().steady()) {
            return new HarnessVerdict(List.of(String.format(Locale.ROOT, "NO VERDICT: %s, but the machine reads %.2f times slow:"
                    + " run it again; twice in a row, stop and say so.", named(over), conditions.slowness())), Outcome.NO_VERDICT);
        }
        if (!over.isEmpty()) {
            return new HarnessVerdict(List.of("OVER: " + named(over) + ": fix it, or report it if the cause is not yours."),
                    Outcome.OVER);
        }
        List<HarnessFigure> close = limited.stream().filter(figure -> outcomeOf(figure, conditions.full()) == Outcome.CLOSE).toList();
        if (!close.isEmpty()) {
            return new HarnessVerdict(List.of("CLOSE: " + named(close) + ": run it again with --full, which decides. If that is"
                    + " within, judge later short runs by the base."), Outcome.CLOSE);
        }
        return new HarnessVerdict(List.of("WITHIN: " + limited.stream().max(Comparator.comparingDouble(HarnessFigure::ofLimit))
                .map(nearest -> named(List.of(nearest))).orElseThrow() + " is the nearest to one."), Outcome.WITHIN);
    }

    private static Outcome outcomeOf(HarnessFigure figure, boolean full) {
        double share = figure.ofLimit();
        if (full || figure.kind() == HarnessFigure.Kind.MEMORY) {
            return share > 1 ? Outcome.OVER : Outcome.WITHIN;
        }
        if (share > SURELY_OVER && figure.kind() == HarnessFigure.Kind.PAINT) {
            return Outcome.OVER;
        }
        return share > SURELY_WITHIN ? Outcome.CLOSE : Outcome.WITHIN;
    }

    private static HarnessVerdict ofBase(List<HarnessFigure> figures, Conditions conditions, HarnessBase base) {
        boolean oneSitting = base.isOfOneSittingWith(conditions.machine().nanos());
        double allowed = oneSitting ? 1 : ACROSS_SITTINGS;
        List<String> rows = figures.stream().filter(figure -> base.timesOf(figure).orElse(1) > allowed * figure.noise())
                .map(figure -> String.format(Locale.ROOT, "%s %+.0f %%", figure.name(), PERCENT * (base.timesOf(figure).orElse(1) - 1)))
                .toList();
        String beside = "the base of " + base.when() + (oneSitting ? "" : ", of another sitting, so only a large difference counts");
        if (rows.isEmpty()) {
            return new HarnessVerdict(List.of("No slower than " + beside + "."), Outcome.WITHIN);
        }
        if (!conditions.machine().steady()) {
            return new HarnessVerdict(List.of(String.format(Locale.ROOT, "NO VERDICT on the base: %s, but the machine reads %.2f"
                    + " times slow: run it again.", String.join(", ", rows), conditions.slowness())), Outcome.NO_VERDICT);
        }
        return new HarnessVerdict(List.of("SLOWER THAN THE BASE: " + String.join(", ", rows) + " (" + beside
                + "): a tick or a frame build gets a fix; report a paint with its size."), Outcome.SLOWER);
    }

    private static String named(List<HarnessFigure> figures) {
        return String.join(", ", figures.stream().map(figure -> String.format(Locale.ROOT, "%s at %.0f %% of its limit",
                figure.name(), PERCENT * figure.ofLimit())).toList());
    }
}
