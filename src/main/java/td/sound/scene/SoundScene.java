package td.sound.scene;

import java.util.List;

/**
 * What can be heard at one moment: where the game stands, and all that sounds or has just happened. A game's is made on
 * the game loop at each render pulse, the menu's on the event dispatch thread as its places move. Whoever plays it compares
 * it with the scene before.
 *
 * @param game      which game it is of: it rises with each level loaded and each game put back, so that what an earlier
 *                  game held is never compared with this one
 * @param soundings at most one for each cue and source, the newest
 * @param silent    whether it stands for no scene of its game: none is described yet, or none can be. A game in which
 *                  nothing sounds has a scene all the same
 */
public record SoundScene(int game, Situation situation, List<Sounding> soundings, boolean silent) {

    /** The number of the menu, which no game has. */
    private static final int MENU = -1;

    public SoundScene {
        soundings = List.copyOf(soundings);
        if (silent && !soundings.isEmpty()) {
            throw new IllegalArgumentException("A silent scene lists nothing");
        }
    }

    /** What a game was found to be like, whatever it holds. */
    public static SoundScene of(int game, Situation situation, List<Sounding> soundings) {
        return new SoundScene(game, situation, soundings, false);
    }

    /** What the menu is like. */
    public static SoundScene ofMenu(Situation situation, List<Sounding> soundings) {
        return of(MENU, situation, soundings);
    }

    /** Whether the menu was found to be like this, and no game. */
    public boolean isOfMenu() {
        return this.game == MENU;
    }

    /** Nothing sounds. */
    public static SoundScene silent(int game) {
        return new SoundScene(game, Situation.menu(), List.of(), true);
    }
}
