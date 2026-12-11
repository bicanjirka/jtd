package td.ui.tower;

import td.enemy.PhaseTurn;
import td.stat.TowerFreeze;
import td.tower.Tower;
import td.ui.render.PlacedDraw;
import td.ui.render.TowerCutDraw;
import td.ui.render.TowerSeamDraw;
import td.ui.render.TowerSpriteDraw;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;

/** Describes a tower an enemy has cut off: the cut through it and the line it took. */
final class TowerCutFrameBuilder {

    private TowerCutFrameBuilder() {
    }

    /** Adds the cut through {@code tower}, which stands as {@code sprite}, and the line it took, if one holds it. */
    static void add(GameWorld world, Tower tower, TowerSpriteDraw sprite, int gameTime, double interpolationAlpha,
            List<PlacedDraw> draws) {
        if (!tower.isFrozen()) {
            return;
        }
        Optional<TowerFreeze> last = world.towerFreezes().lastOn(tower.origin(), tower.getX(), tower.getY());
        if (last.isPresent() && last.get().until() >= gameTime && last.get().make() == TowerFreeze.Make.CUT) {
            addCut(world, tower, last.get(), sprite, gameTime + (float) interpolationAlpha, draws);
        }
    }

    private static void addCut(GameWorld world, Tower tower, TowerFreeze cut, TowerSpriteDraw sprite, float now,
            List<PlacedDraw> draws) {
        // The turn it is made in stops the clock: what of it is over says how far the cut has run.
        float share = now <= cut.from() + 1 ? world.phaseTurn().share() : 1f;
        float threat = Math.min(1f, share / PhaseTurn.BREAK_SHARE);
        float struck = Math.max(0f, (share - PhaseTurn.BREAK_SHARE) / (1f - PhaseTurn.BREAK_SHARE));
        float left = Math.clamp((cut.until() - now) / (cut.until() - cut.from()), 0f, 1f);
        float y = (float) tower.getY();
        float reach = (float) Math.hypot(world.level().board().pixelWidth(), world.level().board().pixelHeight());
        draws.add(PlacedDraw.of(new TowerSeamDraw((float) cut.x(), (float) cut.y(), (float) tower.getX(), y, reach, threat,
                struck, left), y));
        if (struck > 0f) {
            draws.add(PlacedDraw.of(new TowerCutDraw(sprite, left), sprite.centerY()));
        }
    }
}
