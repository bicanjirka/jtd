package td.ui.tower;

import td.enemy.PhaseTurn;
import td.stat.TowerFreeze;
import td.tower.Tower;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.world.GameWorld;

import java.util.Optional;

/**
 * How far the ice an enemy froze a tower with has grown. A freeze that a boss's phase begins with is laid before the
 * turn into that phase, which breaks out of the boss halfway: its ice shows from there.
 */
final class TowerFrost {

    private static final int GROW_TICKS = MomentLength.QUICK.ticks();
    /** How far behind a blizzard's front a tower is frozen over, as a share of its reach. */
    private static final float FRONT_SHARE = 0.2f;

    private TowerFrost() {
    }

    /** How far up {@code tower} its ice is, 0 to 1; 0 while it has none or none shows yet. */
    static float grown(GameWorld world, Tower tower, int gameTime, double interpolationAlpha) {
        if (!tower.isFrozen()) {
            return 0f;
        }
        Optional<TowerFreeze> held = world.towerFreezes().lastOn(tower.origin(), tower.getX(), tower.getY());
        if (held.isEmpty() || held.get().until() < gameTime) {
            return 0f;
        }
        TowerFreeze freeze = held.get();
        if (freeze.reach() <= 0f) {
            return (float) Math.clamp((gameTime - freeze.from() + interpolationAlpha) / GROW_TICKS, 0.0, 1.0);
        }
        double out = Math.hypot(tower.getX() - freeze.x(), tower.getY() - freeze.y()) / freeze.reach();
        return (float) Math.clamp((swept(world, freeze, gameTime) - out) / FRONT_SHARE, 0.0, 1.0);
    }

    /** How far out a freeze round its caster has swept, 0 to 1. */
    static float front(GameWorld world, TowerFreeze freeze, int gameTime) {
        return Math.min(1f, swept(world, freeze, gameTime));
    }

    /** As {@link #front}, going on past 1 until even the towers at its edge are frozen over. */
    private static float swept(GameWorld world, TowerFreeze freeze, int gameTime) {
        float share = gameTime > freeze.from() ? 1f : world.phaseTurn().share();
        return (1f + FRONT_SHARE) * (float) Easing.out(Math.max(0f, (share - PhaseTurn.BREAK_SHARE) / (1f - PhaseTurn.BREAK_SHARE)));
    }

    /** How near a freeze round its caster is to sweeping out, 0 to 1; 1 once it does. */
    static float gathered(GameWorld world, TowerFreeze freeze, int gameTime) {
        return gameTime > freeze.from() ? 1f : Math.min(1f, world.phaseTurn().share() / PhaseTurn.BREAK_SHARE);
    }
}
