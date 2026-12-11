package td.enemy;

/**
 * The closed set of body shapes an {@link EnemyDefinition} is drawn as, and the size of each: what a hit and a
 * selection measure. The UI's beings own every shape and colour.
 */
public enum BodyArchetype {
    CIRCLE,
    SQUARE,
    TRIANGLE,
    GHOST,
    WARDEN,
    WARDEN_EGG,
    MENDER,
    JUGGERNAUT,
    MITE,
    COURIER,
    SALAMANDER,
    YETI,
    MAGMA,
    GOLEM,
    SKIRMISHER,
    RELAY,
    TEMPLAR,
    REAVER,
    COLOSSUS,
    MOLTEN_CORE,
    EMBER,
    MONOLITH,
    ECLIPSE,
    MIRAGE,
    MIRROR_IMAGE,
    HERALD,
    TALOS,
    MINOTAUR,
    BRONZE_BULL,
    DRONE,
    HIVE_GUARD,
    NURSE,
    LARVA,
    COCOON,
    HORNET,
    THUNDER,
    LIGHTNING,
    RAINCLOUD,
    RAINDROP,
    GALE,
    KEEPER,
    TIMEKEEPER,
    SANDLING,
    GLASS_SENTINEL,
    LONG_WINTER,
    CALDERA,
    CITADEL,
    LANDSLIDE,
    UNTOUCHABLE,
    VIGIL,
    PILGRIMAGE,
    GRANDMASTER,
    REGROWTH,
    REGROWTH_TAIL,
    LAST_LAP,
    HAUNTING,
    SHADE,
    BLACKOUT,
    IMMACULATE;

    /** The board scale body radii are chosen at; a body keeps its share of a cell on any other. */
    private static final float BODY_RADIUS_BOARD_SCALE = 32f;

    /** Its body's radius in pixels on a board of {@code scale}, at {@code rank}, before any spawn multiplier. */
    float radiusOn(int scale, Rank rank) {
        return this.radiusAt(rank) * scale / BODY_RADIUS_BOARD_SCALE;
    }

    /**
     * The body's radius on a board of {@link #BODY_RADIUS_BOARD_SCALE}, chosen per body by eye: the art of a being is
     * drawn to fill it, so a click, a hit's mark and what wraps a body all measure what is seen.
     */
    private float radiusAt(Rank rank) {
        return switch (this) {
            case MITE -> 6f;
            case EMBER, RAINDROP, MIRROR_IMAGE, SANDLING -> 6.8f;
            case SALAMANDER, LARVA -> 8.8f;
            case CIRCLE -> 9.4f;
            case REGROWTH_TAIL -> 9f;
            case GOLEM -> 9.6f;
            case YETI, MAGMA, ECLIPSE -> 10.5f;
            case HIVE_GUARD, RAINCLOUD, GLASS_SENTINEL -> 11f;
            case COCOON -> 12f;
            case WARDEN_EGG -> 13f;
            case MOLTEN_CORE -> 15f;
            case TALOS, LIGHTNING, LONG_WINTER, CALDERA, UNTOUCHABLE, LAST_LAP -> 17f;
            case PILGRIMAGE, IMMACULATE -> 18f;
            case MONOLITH -> 18.5f;
            case KEEPER, VIGIL, GRANDMASTER, REGROWTH, HAUNTING, BLACKOUT -> 19f;
            case THUNDER -> 20f;
            case MINOTAUR, COLOSSUS -> 21f;
            case LANDSLIDE -> 22f;
            case CITADEL -> 22.5f;
            // So it always reads as the biggest thing on the board.
            case WARDEN -> 23f;
            case SQUARE, TRIANGLE, GHOST, SHADE, COURIER, SKIRMISHER, RELAY, TEMPLAR, REAVER, MIRAGE, HERALD, DRONE, NURSE, MENDER ->
                    radiusAtRank(rank, 8.7f, 9.6f, 10.7f, 12.5f, 16f);
            case HORNET -> radiusAtRank(rank, 8.1f, 8.8f, 9.9f, 12.2f, 16.9f);
            case TIMEKEEPER -> radiusAtRank(rank, 9.7f, 10.6f, 11.9f, 14.6f, 20.3f);
            case JUGGERNAUT, GALE -> radiusAtRank(rank, 9.5f, 10.3f, 11.6f, 14.9f, 21.6f);
            // The small cousin of a bigger beast: even as a Champion it stands clearly below it.
            case BRONZE_BULL -> radiusAtRank(rank, 9.2f, 9.9f, 10.8f, 12.4f, 14.5f);
        };
    }

    // A Boss's body is its own; one on a ladder's look stands as big as its Champion.
    private static float radiusAtRank(Rank rank, float grunt, float soldier, float veteran, float elite, float champion) {
        return switch (rank) {
            case GRUNT -> grunt;
            case SOLDIER -> soldier;
            case VETERAN -> veteran;
            case ELITE -> elite;
            case CHAMPION, BOSS -> champion;
        };
    }
}
