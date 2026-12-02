package td.ui.being;

/** The solid being with a crisp rim of colour {@code rgb} on the inner edge of its outline. */
public record Rimmed(int rgb) implements Coat {

    @Override
    public float reach() {
        return 0f;
    }
}
