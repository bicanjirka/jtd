package td.sound.scene;

import td.board.GroundMotif;
import td.board.LivingGround;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static java.util.Map.entry;

/** Describes what can be heard of the menu: the place that moves, by sounds the game has for its like. */
public final class MenuSoundings {

    private static final Row STILL = new Row(List.of(), List.of());

    private static final Map<GroundMotif, Row> ROWS = Map.ofEntries(
            entry(GroundMotif.COMB, new Row(List.of(Cue.BOSS_WARDEN_WINGS), List.of())),
            entry(GroundMotif.FLAGSTONES, new Row(List.of(Cue.LOOP_ZONE_FIRE), List.of(Cue.BOSS_MINOTAUR_ARRIVE))),
            entry(GroundMotif.DUNES, new Row(List.of(Cue.AMB_WIND), List.of(Cue.BOSS_KEEPER_TURNS))),
            entry(GroundMotif.RAIN, new Row(List.of(Cue.AMB_WIND, Cue.AMB_RAIN), List.of(Cue.BOSS_THUNDER_CLAP))),
            entry(GroundMotif.FISSURES, new Row(List.of(Cue.BOSS_MONOLITH_TEAR), List.of())),
            entry(GroundMotif.PLATES, new Row(List.of(Cue.BOSS_COLOSSUS_FURNACE), List.of())));

    private MenuSoundings() {
    }

    /**
     * @param loops   what goes on while the place moves
     * @param moments what sounds as its loud moment comes
     */
    private record Row(List<Cue> loops, List<Cue> moments) {

        /** A moment is listed while the place stands still too: one that is new to a scene would sound. */
        private Stream<Sounding> of(LivingGround place) {
            return Stream.concat(this.loops.stream().filter(_ -> place.isAwake()).map(cue -> Sounding.stands(cue, SoundSource.game())),
                    this.moments.stream().map(cue -> Sounding.happened(cue, SoundSource.game(), place.beats())));
        }
    }

    /** The scene of a menu that shows {@code places}, each on a ground of its own. */
    public static SoundScene sceneOf(List<LivingGround> places) {
        return SoundScene.ofMenu(Situation.menu(), places.stream()
                .flatMap(place -> ROWS.getOrDefault(place.motif(), STILL).of(place)).toList());
    }

    /** The scene of the menu from the choice of a level on the ground of {@code place} until that level is there. */
    public static SoundScene leavingFor(GroundMotif place) {
        return SoundScene.ofMenu(Situation.at(SoundPlace.of(place, 0)), List.of());
    }
}
