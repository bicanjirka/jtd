package td.ui.place;

import td.board.GroundMotif;
import td.path.Path;
import td.path.Vec2;
import td.ui.render.GroundSignDraw;
import td.ui.render.PlaceStage;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** The stages a level's place goes through, one for each count of its rounds that are over; none for a level that has no place yet. */
public final class PlaceStages {

    private final List<Optional<PlaceStage>> stages;
    private final int width;

    private PlaceStages(List<Optional<PlaceStage>> stages, int width) {
        this.stages = List.copyOf(stages);
        this.width = width;
    }

    /** Those of {@code level}, whose sign lays {@code signs} and whose sign's boss comes in the round {@code bossRound}, if it does. */
    public static PlaceStages of(LoadedLevel level, List<GroundSignDraw> signs, OptionalInt bossRound) {
        GroundMotif motif = level.ground().motif();
        if (!hasPlace(motif) || level.roads().isEmpty()) {
            return new PlaceStages(List.of(Optional.empty()), level.board().maxX());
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
                case GroundSignDraw.Seam _, GroundSignDraw.Soot _, GroundSignDraw.Husks _, GroundSignDraw.StandMark _ -> {
                }
            }
        }
        int rounds = level.waveCount();
        List<Optional<PlaceStage>> stages = new ArrayList<>();
        for (int past = 0; past <= rounds; past++) {
            boolean opened = motif == GroundMotif.FISSURES && bossRound.isPresent() && past > bossRound.getAsInt();
            stages.add(Optional.of(new PlaceStage(motif, lanes, marks, told(motif, past, rounds, opened), rounds, opened)));
        }
        return new PlaceStages(stages, level.board().maxX());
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
            case RAIN, DUNES, FISSURES -> true;
            case NONE, COMB, PLATES, FLAGSTONES -> false;
        };
    }

    /** The one with {@code past} rounds over: the same object for the same count, so the ground's kept picture holds. */
    Optional<PlaceStage> at(int past) {
        return this.stages.get(Math.clamp(past, 0, this.stages.size() - 1));
    }
}
