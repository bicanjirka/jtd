package td.ui.tower;

import td.enemy.PhaseTurn;
import td.stat.TowerFreeze;
import td.tower.Tower;
import td.ui.render.PlacedDraw;
import td.ui.render.TowerCutDraw;
import td.ui.render.TowerSeamDraw;
import td.ui.render.TowerSpriteDraw;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Describes the towers an enemy has cut off: the cut through each and the line it took, or the dark a blackout left it in. */
public final class TowerCutFrameBuilder {

    private TowerCutFrameBuilder() {
    }

    /** The cuts through the towers of {@code world} and the dark on them, which stand as {@code sprites}. */
    public static List<PlacedDraw> build(GameWorld world, List<TowerSpriteDraw> sprites, int gameTime, double interpolationAlpha) {
        List<PlacedDraw> draws = new ArrayList<>();
        List<Tower> towers = world.towers().all();
        for (int i = 0; i < towers.size(); i++) {
            Tower tower = towers.get(i);
            if (!tower.isFrozen()) {
                continue;
            }
            Optional<TowerFreeze> last = world.towerFreezes().lastOn(tower.origin(), tower.getX(), tower.getY());
            if (last.isPresent() && last.get().until() >= gameTime && last.get().make() == TowerFreeze.Make.CUT) {
                addCut(world, tower, last.get(), sprites, gameTime + (float) interpolationAlpha, draws);
            }
        }
        draws.addAll(BlackoutTowersFrameBuilder.build(world, sprites, gameTime, interpolationAlpha));
        return draws;
    }

    private static void addCut(GameWorld world, Tower tower, TowerFreeze cut, List<TowerSpriteDraw> sprites, float now,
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
        if (struck <= 0f) {
            return;
        }
        for (int i = 0; i < sprites.size(); i++) {
            TowerSpriteDraw sprite = sprites.get(i);
            if (sprite.boardX() == tower.getBoardX() && sprite.boardY() == tower.getBoardY()) {
                draws.add(PlacedDraw.of(new TowerCutDraw(sprite, left), sprite.centerY()));
            }
        }
    }
}
