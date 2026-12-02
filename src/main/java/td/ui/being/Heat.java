package td.ui.being;

/** A burning being: darkened, with the heat's rim round it; {@code step} is how hot, {@code soul} a soul's fire. */
public record Heat(int step, boolean soul) implements Coat {

    @Override
    public float reach() {
        return 0f;
    }
}
