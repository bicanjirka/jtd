package td.spell;

import td.board.Landmark;
import td.path.Vec2;

/**
 * One splash, for the board: out of which {@code pond}, the middle of its cells {@code at}, how far it wets, since which
 * tick, and on which its water starts to run back and is in the pond again.
 *
 * @param radius in board pixels
 */
public record SplashMark(Landmark pond, Vec2 at, float radius, int from, int ebbs, int home) implements LevelSpellMark {

    /** One that bursts on tick {@code from}, its water back when the spell brings it. */
    static SplashMark burst(Landmark pond, Vec2 at, float radius, int from) {
        int ebbs = from + SplashSpell.EBB_TICKS;
        return new SplashMark(pond, at, radius, from, ebbs, ebbs + SplashSpell.SWEEP_TICKS);
    }
}
