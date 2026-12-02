package td.ui.being;

/** A being lit from one side: a rim toward a light that lies at bearing {@code bearingStep}. */
public record Lit(int bearingStep) implements Coat {

    @Override
    public float reach() {
        return 0f;
    }
}
