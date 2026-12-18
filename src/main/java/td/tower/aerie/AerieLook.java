package td.tower.aerie;

/** Which look the Aerie wears: the last stone it took, the gem of its second missile and then the stone of Tier IV. */
public enum AerieLook {
    PLAIN(0),
    RUBY(1),
    SHADE(1),
    MOONSTONE(2),
    BLOODSTONE(2);

    private final int stage;

    AerieLook(int stage) {
        this.stage = stage;
    }

    /** The look of the later stone of this and {@code other}: a tower wears its last look only. */
    public AerieLook laterOf(AerieLook other) {
        return other.stage > this.stage ? other : this;
    }
}
