package td.sound.scene;

import java.util.List;

/**
 * What can be heard at one moment: where the game stands, and all that sounds or has just happened. Made on the game
 * loop at each render pulse and read by whoever plays it, which compares it with the scene before.
 *
 * @param game      which game it is of: it rises with each level loaded and each game put back, so that what an earlier
 *                  game held is never compared with this one
 * @param soundings at most one for each cue and source, the newest
 */
public record SoundScene(int game, Situation situation, List<Sounding> soundings) {

    public SoundScene {
        soundings = List.copyOf(soundings);
    }

    /** Nothing sounds, as in the menu. */
    public static SoundScene silent(int game) {
        return new SoundScene(game, Situation.menu(), List.of());
    }
}
