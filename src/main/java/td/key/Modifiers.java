package td.key;

/** The modifiers held down as the key arrived. */
public record Modifiers(boolean alt, boolean ctrl, boolean meta) {

    public static Modifiers none() {
        return new Modifiers(false, false, false);
    }
}
