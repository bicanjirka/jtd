package td.board;

import java.util.List;
import java.util.Optional;

/**
 * What a level's board is painted on and lit by: a floor colour, a motif drawn faintly over it in a second colour (both
 * plain {@code 0xRRGGBB}, so a frame can carry them without AWT), the level's {@link BoardLight}, and how far the floor
 * leans toward the light's haze at its far (north) edge, from 0 (not at all) to 1 (all haze), and the {@link GroundSign}
 * it bears for its boss, named by its id in {@code boss}, so the sign finds the boss's round and lane in the script, and
 * the {@link Landmark}s that stand or lie on it, which only a motif that draws them may have. {@link #plain()} is the black floor with no motif under the house light.
 */
public record BoardGround(int floorRgb, GroundMotif motif, int motifRgb, BoardLight light, float haze, GroundSign sign,
                          Optional<String> boss, List<Landmark> landmarks) {

    public BoardGround {
        landmarks = List.copyOf(landmarks);
        if (!landmarks.isEmpty() && !motif.drawsLandmarks()) {
            throw new IllegalArgumentException("No place on a ground of " + motif + " draws a landmark, so none may close cells there: " + landmarks.getFirst());
        }
    }

    private static final BoardGround PLAIN = of(0x000000, GroundMotif.NONE, 0x000000);

    public static BoardGround plain() {
        return PLAIN;
    }

    /** A floor of its own colour, with no motif. */
    public static BoardGround floor(int floorRgb) {
        return of(floorRgb, GroundMotif.NONE, floorRgb);
    }

    /** A floor with its motif, under the house light and with no haze. */
    public static BoardGround of(int floorRgb, GroundMotif motif, int motifRgb) {
        return new BoardGround(floorRgb, motif, motifRgb, BoardLight.house(), 0f, GroundSign.NONE, Optional.empty(), List.of());
    }

    public BoardGround withLight(BoardLight light) {
        return new BoardGround(this.floorRgb, this.motif, this.motifRgb, light, this.haze, this.sign, this.boss, this.landmarks);
    }

    public BoardGround withHaze(float haze) {
        return new BoardGround(this.floorRgb, this.motif, this.motifRgb, this.light, haze, this.sign, this.boss, this.landmarks);
    }

    /** The same ground bearing {@code sign} for its boss, the enemy of id {@code boss}. */
    public BoardGround withSign(GroundSign sign, String boss) {
        return new BoardGround(this.floorRgb, this.motif, this.motifRgb, this.light, this.haze, sign, Optional.of(boss), this.landmarks);
    }

    /** The same ground with no motif on its floor, and so with no landmark. */
    public BoardGround withoutMotif() {
        return new BoardGround(this.floorRgb, GroundMotif.NONE, this.motifRgb, this.light, this.haze, this.sign, this.boss,
                List.of());
    }

    /** The same ground with {@code landmarks} on it, in place of any it had. */
    public BoardGround withLandmarks(List<Landmark> landmarks) {
        return new BoardGround(this.floorRgb, this.motif, this.motifRgb, this.light, this.haze, this.sign, this.boss, landmarks);
    }

    /** The floor at its far (north) edge: the floor leant toward the haze. */
    public int farFloorRgb() {
        return mix(this.floorRgb, this.light.hazeRgb(), this.haze);
    }

    private static int mix(int from, int to, float share) {
        int r = Math.round((from >> 16 & 0xff) + ((to >> 16 & 0xff) - (from >> 16 & 0xff)) * share);
        int g = Math.round((from >> 8 & 0xff) + ((to >> 8 & 0xff) - (from >> 8 & 0xff)) * share);
        int b = Math.round((from & 0xff) + ((to & 0xff) - (from & 0xff)) * share);
        return r << 16 | g << 8 | b;
    }
}
