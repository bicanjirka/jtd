package td.ui.tower;

import td.stat.Blackouts;
import td.tower.Tower;
import td.ui.paint.MomentLength;
import td.ui.render.PlacedDraw;
import td.ui.render.TowerDarkDraw;
import td.ui.render.TowerSpriteDraw;
import td.ui.render.TowerWakeDraw;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Describes the Beacons a blackout keeps dark, and the light that runs from whoever put them out to each it wakes. */
final class BlackoutTowersFrameBuilder {

    private static final int GOES_OUT_TICKS = MomentLength.BEAT.ticks();
    private static final float CELLS_A_TICK = 0.9f;
    private static final int FLARE_TICKS = MomentLength.SLOW.ticks();

    private BlackoutTowersFrameBuilder() {
    }

    /** Those of {@code world}, which stand as {@code sprites}. */
    static List<PlacedDraw> build(GameWorld world, List<TowerSpriteDraw> sprites, int gameTime, double interpolationAlpha) {
        List<PlacedDraw> draws = new ArrayList<>();
        for (Tower tower : world.towers().all()) {
            Optional<Blackouts.Light> light = world.towerFreezes().blackouts().lightOf(tower.origin());
            light.ifPresent(how -> sprites.stream()
                    .filter(sprite -> sprite.boardX() == tower.getBoardX() && sprite.boardY() == tower.getBoardY())
                    .findFirst().ifPresent(sprite -> add(draws, sprite, how, world.getBoard().scale(),
                            gameTime + (float) interpolationAlpha - how.since())));
        }
        return draws;
    }

    private static void add(List<PlacedDraw> draws, TowerSpriteDraw sprite, Blackouts.Light light, float cell, float since) {
        float foot = sprite.centerY();
        if (light.isDark()) {
            draws.add(PlacedDraw.of(new TowerDarkDraw(sprite.centerX(), sprite.centerY(), cell, Math.min(1f, since / GOES_OUT_TICKS),
                    sprite.lifeSeconds()), foot));
            return;
        }
        float arrives = (float) Math.hypot(light.x() - sprite.centerX(), light.y() - sprite.centerY()) / (cell * CELLS_A_TICK);
        if (since < arrives) {
            draws.add(PlacedDraw.of(new TowerDarkDraw(sprite.centerX(), sprite.centerY(), cell, 1f, sprite.lifeSeconds()), foot));
        }
        if (since < arrives + FLARE_TICKS) {
            draws.add(PlacedDraw.of(new TowerWakeDraw((float) light.x(), (float) light.y(), sprite.centerX(), sprite.centerY(), cell,
                    Math.min(1f, since / Math.max(1f, arrives)), Math.max(0f, (since - arrives) / FLARE_TICKS)), foot));
        }
    }
}
