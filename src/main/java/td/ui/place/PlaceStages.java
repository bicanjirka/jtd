package td.ui.place;

import td.board.BoardGeometry;
import td.board.GroundMotif;
import td.board.GroundStir;
import td.path.Path;
import td.path.Vec2;
import td.ui.render.GroundSignDraw;
import td.ui.render.PlaceStage;
import td.ui.render.Scenery;
import td.ui.render.SceneryPiece;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The stages a level's place goes through, one for each count of its rounds that are over, each with what stands on the
 * place in it; none for a level that has no place yet.
 */
public final class PlaceStages {

    private final List<Optional<PlaceStage>> stages;
    /** What stands in each stage: the same object for stages one after another that stand the same pieces. */
    private final List<Scenery> standing;
    /** What each stage's ground changes that a sound tells. */
    private final List<Optional<GroundStir>> changes;
    private final boolean bare;
    private final int width;
    private final int scale;

    private PlaceStages(List<Optional<PlaceStage>> stages, List<Scenery> standing, List<Optional<GroundStir>> changes, BoardGeometry board) {
        this.stages = List.copyOf(stages);
        this.standing = List.copyOf(standing);
        this.bare = standing.stream().allMatch(scenery -> scenery.draws().isEmpty());
        this.changes = List.copyOf(changes);
        this.width = board.maxX();
        this.scale = board.scale();
    }

    /** Those of {@code level}, whose sign lays {@code signs} and whose sign's boss comes in the round {@code bossRound}, if it does. */
    public static PlaceStages of(LoadedLevel level, List<GroundSignDraw> signs, OptionalInt bossRound) {
        GroundMotif motif = level.ground().motif();
        if (!hasPlace(motif) || level.roads().isEmpty()) {
            return new PlaceStages(List.of(Optional.empty()), List.of(Scenery.none()), List.of(Optional.empty()), level.board());
        }
        List<Path> lanes = new ArrayList<>();
        for (PathRuntime lane : level.roads()) {
            lanes.add(lane.lane().authored());
        }
        List<Vec2> marks = new ArrayList<>();
        for (GroundSignDraw sign : signs) {
            switch (sign) {
                case GroundSignDraw.Star star -> marks.add(new Vec2(star.x(), star.y()));
                case GroundSignDraw.Sand sand -> marks.add(new Vec2(sand.x(), sand.y()));
                case GroundSignDraw.Seam _, GroundSignDraw.Soot _, GroundSignDraw.StandMark _ -> {
                }
            }
        }
        int rounds = level.waveCount();
        PlaceStage first = PlaceStage.of(motif, lanes, rounds).withMarks(marks).withLandmarks(level.ground().landmarks());
        List<Optional<PlaceStage>> stages = new ArrayList<>();
        List<Scenery> standing = new ArrayList<>();
        List<Optional<GroundStir>> changes = new ArrayList<>();
        List<SceneryPiece> last = List.of();
        int began = 0;
        int changed = 0;
        PlaceStage before = first;
        for (int past = 0; past <= rounds; past++) {
            boolean opened = motif == GroundMotif.FISSURES && bossRound.isPresent() && past > bossRound.getAsInt();
            LoadedLevel then = level.inRound(past);
            int act = then.acts().now();
            if (past > 0 && act != before.act()) {
                began = past;
            }
            if (past > 0 && (act != before.act() || then.pathCount() != before.open())) {
                changed = past;
            }
            // Its first act keeps one ground until a road opens; from the turn on each round tells.
            int counted = motif == GroundMotif.COMB && act == 0 ? changed : past;
            PlaceStage stage = first.after(told(motif, counted, rounds, opened), opened)
                    .inAct(act, began, lanesBefore(then, act), then.pathCount());
            changes.add(motif == GroundMotif.COMB ? HiveStirs.changeTo(stage, before, level.board().scale()) : Optional.empty());
            before = stage;
            List<SceneryPiece> pieces = standingIn(stage);
            if (pieces.isEmpty()) {
                standing.add(Scenery.none());
            } else if (pieces.equals(last)) {
                standing.add(standing.getLast());
            } else {
                standing.add(Scenery.of(pieces, lanes, level.board().scale()));
            }
            stages.add(Optional.of(stage));
            last = pieces;
        }
        return new PlaceStages(stages, standing, changes, level.board());
    }

    /** How many lanes the acts of {@code level} before its act {@code act} have: where that act's begin among all of them. */
    private static int lanesBefore(LoadedLevel level, int act) {
        int lanes = 0;
        for (int before = 0; before < act; before++) {
            lanes += level.acts().all().get(before).lanes().size();
        }
        return lanes;
    }

    /** What the ground changes, as a sound tells it, as it comes to its stage with {@code past} rounds over. */
    Optional<GroundStir> changeAt(int past) {
        return this.changes.get(Math.clamp(past, 0, this.changes.size() - 1));
    }

    /** How many pixels wide a cell of its board is. */
    int scale() {
        return this.scale;
    }

    /** How many pixels wide its board is. */
    int width() {
        return this.width;
    }

    /** What the ground tells of {@code past} rounds: stages alike are equal, so that no ground is laid again to look the same. */
    private static int told(GroundMotif motif, int past, int rounds, boolean opened) {
        if (motif == GroundMotif.DUNES) {
            return 0;
        }
        return opened ? rounds : past;
    }

    private static boolean hasPlace(GroundMotif motif) {
        return switch (motif) {
            case COMB, RAIN, DUNES, FISSURES -> true;
            case NONE, PLATES, FLAGSTONES -> false;
        };
    }

    /**
     * What stands on the place in {@code stage}, back to front where two sort alike: none on a place that is all ground. A
     * place that stands anything is entered here and in {@link GroundMotif#drawsLandmarks}, and is a {@link SceneryPlace}.
     */
    private static List<SceneryPiece> standingIn(PlaceStage stage) {
        return switch (stage.motif()) {
            case COMB -> HiveStanding.of(stage.landmarks());
            case RAIN, DUNES, FISSURES, NONE, PLATES, FLAGSTONES -> List.of();
        };
    }

    /** The one with {@code past} rounds over: the same object for the same count, so the ground's kept picture holds. */
    Optional<PlaceStage> at(int past) {
        return this.stages.get(Math.clamp(past, 0, this.stages.size() - 1));
    }

    /**
     * How many of the lanes in play the ground bore before it came to its stage with {@code past} rounds over: all those open
     * then, where that stage opened none or began an act; none on a level with no place.
     */
    public int laidBefore(int past) {
        Optional<PlaceStage> now = this.at(past);
        if (now.isEmpty()) {
            return 0;
        }
        PlaceStage before = this.at(past - 1).orElseThrow();
        return before.act() == now.get().act() ? before.open() : now.get().open();
    }

    /** Whether nothing stands on the place in any stage, as on a level with no place. */
    public boolean standsNothing() {
        return this.bare;
    }

    /** What stands on the place with {@code past} rounds over; nothing on a level with no place. */
    public Scenery standing(int past) {
        return this.standing.get(Math.clamp(past, 0, this.standing.size() - 1));
    }
}
