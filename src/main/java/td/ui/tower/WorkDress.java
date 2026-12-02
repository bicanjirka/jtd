package td.ui.tower;

import java.util.List;

/**
 * What lies over a work's kept pictures in one frame: the marks of the cues that come and go and the lamps lit, each in
 * this frame's colour; how many times as far as usual a shot throws the head back ({@code kick}); and how far the head
 * is shaken along and across its aim, in cells; and how far the head sinks, in cells of height.
 */
public record WorkDress(List<WorkMark> marks, List<Lamp> lamps, double kick, double shakeAlong, double shakeAcross,
                        double sink) {

    public WorkDress {
        marks = List.copyOf(marks);
        lamps = List.copyOf(lamps);
    }

    /** {@code marks} and {@code lamps} over a work a shot throws back as usual, unshaken. */
    public static WorkDress of(List<WorkMark> marks, List<Lamp> lamps) {
        return new WorkDress(marks, lamps, 1, 0, 0, 0);
    }

    /** A work that shows no mark, its lamps as it was built with them. */
    public static WorkDress plain(Work work) {
        return of(List.of(), work.lamps());
    }

    /** This dress with a shot throwing the head back {@code times} as far as usual. */
    public WorkDress withKick(double times) {
        return new WorkDress(this.marks, this.lamps, times, this.shakeAlong, this.shakeAcross, this.sink);
    }

    /** This dress with the head shaken {@code along} and {@code across} its aim, in cells. */
    public WorkDress withShake(double along, double across) {
        return new WorkDress(this.marks, this.lamps, this.kick, along, across, this.sink);
    }

    /** This dress with the head sunk {@code height} cells down, below 0 raised. */
    public WorkDress withSink(double height) {
        return new WorkDress(this.marks, this.lamps, this.kick, this.shakeAlong, this.shakeAcross, height);
    }
}
