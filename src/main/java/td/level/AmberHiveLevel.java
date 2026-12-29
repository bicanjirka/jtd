package td.level;

import td.board.BoardGround;
import td.board.BoardLight;
import td.board.GroundMotif;
import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.PathColor;
import td.path.Point;
import td.path.smoothing.CornerSmoothing;
import td.spell.LevelSpell;
import td.spell.LevelSpellSet;
import td.wave.PathDefinition;

import java.util.List;
import java.util.stream.Stream;

/**
 * The Amber Hive: a story in two acts on one map. In the first the city's Order marches through a village to the queen
 * sealed in her amber; in the second the woken brood pours out along the same main road against the village and the city.
 * The side roads differ between the acts and open one by one.
 */
final class AmberHiveLevel {

    /** What its wave file is called. */
    static final String WAVES = "amber-hive";
    private static final String LEVEL_NAME = "The Amber Hive";
    private static final String LEVEL_DESCRIPTION = "The queen heals, sealed in amber. Guard her hive from the city - "
            + "then the city from her hive.";
    private static final int STARTING_LIVES = 5;
    /** The brood is met late, so it is tough by itself and its ranks rise as the act goes on, not because balance forces them. */
    private static final float BROOD_TOUGHNESS = 2f;
    /** A swarm is many bodies, so each pays what it did before it was made tougher. */
    private static final float BROOD_PAY = 1f;

    private static final CornerSmoothing SMOOTHING = CornerSmoothing.arc(0.22, 8);

    /** From the city's gate round the village into the queen's chamber; the brood walks it the other way. */
    private static final List<Point> MAIN_ROAD = List.of(
            new Point(17, 1), new Point(8, 1), new Point(7, 2), new Point(7, 6),
            new Point(9, 6), new Point(10, 4), new Point(12, 3), new Point(14, 3), new Point(16, 4), new Point(17, 6),
            new Point(17, 8), new Point(16, 10), new Point(14, 11), new Point(12, 11), new Point(10, 10),
            new Point(7, 10), new Point(2, 10), new Point(1, 9), new Point(1, 3), new Point(2, 2), new Point(4, 2),
            new Point(5, 3), new Point(5, 5), new Point(4, 6), new Point(3, 6));
    private static final List<Point> WAY_OUT = MAIN_ROAD.reversed();

    private static final PathColor HONEY_COLOR = PathColor.of(240, 175, 40);
    private static final PathDefinition CITY_ROAD = road(HONEY_COLOR, MAIN_ROAD);
    /** Under the bridge that carries the city road. */
    private static final PathDefinition MOUNTAIN_ROAD = road(PathColor.of(225, 130, 185),
            joining(MAIN_ROAD, new Point(14, 3), new Point(13, -1), new Point(13, 3)));
    private static final PathDefinition FARM_ROAD = road(PathColor.of(95, 185, 230),
            joining(MAIN_ROAD, new Point(17, 8), new Point(20, 7), new Point(18, 7)));

    private static final PathDefinition HIVE_ROAD = road(HONEY_COLOR, WAY_OUT);
    /** Off the main road before the village and back on it behind: the way the Order had barred. */
    private static final PathDefinition FOREST_TRACK = road(PathColor.of(140, 215, 100),
            Stream.concat(WAY_OUT.stream().limit(WAY_OUT.indexOf(new Point(7, 10)) + 1L),
                    joining(WAY_OUT, new Point(7, 6)).stream()).toList());
    private static final PathDefinition LOWER_OPENING = road(PathColor.of(60, 205, 190),
            joining(WAY_OUT, new Point(7, 10), new Point(-1, 12), new Point(5, 12), new Point(6, 11)));
    private static final PathDefinition VILLAGE_HIVE_ROAD = road(PathColor.of(190, 150, 240),
            joining(WAY_OUT, new Point(16, 10), new Point(18, 11), new Point(17, 11)));

    private static final List<ActDefinition> ACTS = List.of(
            ActDefinition.of("The Siege", LaneOpening.in(1, CITY_ROAD), LaneOpening.in(4, MOUNTAIN_ROAD),
                    LaneOpening.in(6, FARM_ROAD)).withSpells(LevelSpellSet.basic(LevelSpell.AMBER).withAdvanced(LevelSpell.HONEY, 4)),
            ActDefinition.of("The Swarming", LaneOpening.in(11, HIVE_ROAD), LaneOpening.in(11, FOREST_TRACK),
                    LaneOpening.in(12, LOWER_OPENING), LaneOpening.in(14, VILLAGE_HIVE_ROAD))
                    .withSpells(LevelSpellSet.basic(LevelSpell.ARCHERS).withAdvanced(LevelSpell.SPLASH, 4)));

    /** Those from the bridge on lie on roads, whose cells are closed without them; those before it lie beyond the far edge and close none. */
    private static final List<Landmark> LANDMARKS = List.of(
            Landmark.at(LandmarkKind.CITY, 17, 0).over(3, 4),
            Landmark.at(LandmarkKind.CHAMBER, 2, 5).over(2, 2),
            Landmark.at(LandmarkKind.POND, 12, 6).over(3, 3),
            Landmark.at(LandmarkKind.RIVER, 6, 0).over(1, 13),
            Landmark.at(LandmarkKind.VILLAGE_HIVE, 18, 10).over(2, 2),
            Landmark.at(LandmarkKind.HOUSE, 12, 5), Landmark.at(LandmarkKind.HOUSE, 15, 5),
            Landmark.at(LandmarkKind.HOUSE, 11, 8), Landmark.at(LandmarkKind.HOUSE, 15, 8),
            Landmark.at(LandmarkKind.HOUSE, 13, 10), Landmark.at(LandmarkKind.MILL, 18, 4),
            Landmark.at(LandmarkKind.HOUSE, 19, 8),
            Landmark.at(LandmarkKind.PEAK, 9, 0).over(2, 1), Landmark.at(LandmarkKind.PEAK, 15, 0).over(2, 1),
            Landmark.at(LandmarkKind.TREE, 8, 9), Landmark.at(LandmarkKind.TREE, 7, 11), Landmark.at(LandmarkKind.TREE, 8, 11), Landmark.at(LandmarkKind.TREE, 8, 12),
            Landmark.at(LandmarkKind.TREE, 6, -1).over(3, 1),
            Landmark.at(LandmarkKind.PEAK, 10, -1).over(3, 1), Landmark.at(LandmarkKind.PEAK, 14, -1).over(3, 1),
            Landmark.at(LandmarkKind.BRIDGE, 13, 1).over(1, 2),
            Landmark.at(LandmarkKind.BARRICADE, 7, 7).over(1, 3),
            Landmark.at(LandmarkKind.HURDLE, 17, 11),
            Landmark.at(LandmarkKind.CART, 19, 7),
            Landmark.at(LandmarkKind.RUBBLE, 13, 2),
            Landmark.at(LandmarkKind.WAX, 0, 12).over(6, 1));

    private AmberHiveLevel() {
    }

    /** The level with the waves its file holds. */
    static LevelDefinition of(LevelWaves written) {
        return LevelDefinition.inActs(LEVEL_NAME, 20, 13, ACTS, written.rounds())
                .withDescription(LEVEL_DESCRIPTION)
                .withStartingCredits(written.startingCredits())
                .withStartingLives(STARTING_LIVES)
                .withGround(BoardGround.of(0x27190E, GroundMotif.COMB, 0x302011)
                        .withLight(BoardLight.of(0xFFE0A0, 0x1E1430, 0x8A7450)).withHaze(0.2f)
                        .withLandmarks(LANDMARKS))
                .withCustomRankedEnemies(HiveBrood.withFlyingHornets(BROOD_TOUGHNESS, BROOD_PAY));
    }

    private static PathDefinition road(PathColor color, List<Point> corners) {
        return PathDefinition.smoothed(corners, SMOOTHING).withColor(color);
    }

    /** The corners of a side road that walks {@code own}, then {@code road} from its corner {@code at} on, to the same exit. */
    private static List<Point> joining(List<Point> road, Point at, Point... own) {
        return Stream.concat(Stream.of(own), road.stream().skip(road.indexOf(at))).toList();
    }
}
