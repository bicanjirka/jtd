package td.ui.being;

/** The being itself, solid or as its ghost: its silhouette in one pale tone. */
public enum Skin implements Coat {
    SOLID,
    GHOST;

    @Override
    public float reach() {
        return 0f;
    }
}
