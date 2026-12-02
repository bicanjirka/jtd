package td.ui.render;

/** One place in a nest: the missile it holds, whether it holds it, and how far a sending has run. */
public record NestEgg(LoadedMissile kind, State state, float progress) {

    /** What a place in the nest is doing. */
    public enum State {
        HELD,
        EMPTY,
        SENDING
    }
}
