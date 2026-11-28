package td.enemy;

/**
 * The closed set of body shapes an {@link EnemyDefinition} is drawn as, and the size of each: what a hit and a
 * selection measure. The UI's look table owns every shape and colour.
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
    GLASS_SENTINEL;

    /** The board scale body radii are chosen at; a body keeps its share of a cell on any other. */
    private static final float BODY_RADIUS_BOARD_SCALE = 32f;

    /** Its body's radius in pixels on a board of {@code scale}, at {@code rank}, before any spawn multiplier. */
    float radiusOn(int scale, Rank rank) {
        return this.radiusAt(rank) * scale / BODY_RADIUS_BOARD_SCALE;
    }

    /** The body's radius on a board of {@link #BODY_RADIUS_BOARD_SCALE}, chosen per body by eye. */
    private float radiusAt(Rank rank) {
        return switch (this) {
            case MITE -> 4.5f;
            case EMBER, RAINDROP, MIRROR_IMAGE, SANDLING -> 5f;
            case CIRCLE, SALAMANDER, LARVA -> 6.5f;
            case YETI, MAGMA, GOLEM, ECLIPSE -> 8f;
            case HIVE_GUARD, RAINCLOUD, GLASS_SENTINEL -> 8.5f;
            case COCOON -> 10f;
            case WARDEN_EGG -> 11f;
            case MOLTEN_CORE -> 13f;
            case COLOSSUS, TALOS, LIGHTNING -> 15f;
            case MONOLITH -> 16.5f;
            case KEEPER -> 17f;
            case THUNDER -> 18f;
            case MINOTAUR -> 19f;
            // So it always reads as the biggest thing on the board.
            case WARDEN -> 22f;
            case SQUARE, TRIANGLE, GHOST, COURIER, SKIRMISHER, RELAY, TEMPLAR, REAVER, MIRAGE, HERALD, DRONE, NURSE, MENDER ->
                    radiusAtRank(rank, 6f, 6.6f, 7.4f, 8.6f, 11f);
            case HORNET, TIMEKEEPER -> radiusAtRank(rank, 6.2f, 6.8f, 7.6f, 9.4f, 13f);
            case JUGGERNAUT, BRONZE_BULL, GALE -> radiusAtRank(rank, 7f, 7.6f, 8.6f, 11f, 16f);
        };
    }

    private static float radiusAtRank(Rank rank, float grunt, float soldier, float veteran, float elite, float boss) {
        return switch (rank) {
            case GRUNT -> grunt;
            case SOLDIER -> soldier;
            case VETERAN -> veteran;
            case ELITE -> elite;
            case BOSS -> boss;
        };
    }
}
