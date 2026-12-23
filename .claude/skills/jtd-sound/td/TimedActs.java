package td;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** What a play does at set moments, planned in the order of time. Each act is told in words, then done. */
final class TimedActs {

    private record Act(double atSeconds, String words, Runnable does) {
    }

    private final Consumer<String> teller;
    private final List<Act> acts = new ArrayList<>();
    private int done;

    /** @param teller is given the words of each act as its moment comes */
    TimedActs(Consumer<String> teller) {
        this.teller = teller;
    }

    void plan(double atSeconds, String words, Runnable does) {
        this.acts.add(new Act(atSeconds, words, does));
    }

    /** Does all that is due {@code seconds} in and not done yet. */
    void doDue(double seconds) {
        while (this.done < this.acts.size() && seconds >= this.acts.get(this.done).atSeconds()) {
            Act act = this.acts.get(this.done++);
            this.teller.accept(act.words());
            act.does().run();
        }
    }
}
