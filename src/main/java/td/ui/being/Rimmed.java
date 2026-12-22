package td.ui.being;

/** A crisp rim of colour {@code rgb} on the inner edge of the being's outline, alone, laid over the being's own picture. */
public record Rimmed(int rgb) implements Coat {

    @Override
    public float reach() {
        return 0f;
    }
}
