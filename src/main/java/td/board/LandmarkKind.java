package td.board;

/**
 * What may stand or lie on a level's board beside its roads: what the level's place knows how to draw. The last five
 * bar the road whose cells they take: they are there for as long as that road is closed, and gone once it opens.
 */
public enum LandmarkKind {
    CITY,
    CHAMBER,
    POND,
    RIVER,
    VILLAGE_HIVE,
    HOUSE,
    MILL,
    PEAK,
    TREE,
    BRIDGE,
    BARRICADE,
    HURDLE,
    CART,
    RUBBLE,
    WAX;

    /** Whether people live or work in it, so someone may stand on its roof. */
    public boolean isBuilding() {
        return this == HOUSE || this == MILL;
    }
}
