package td.ui.enemy;

import td.enemy.EnemyMob;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.ui.render.BoardReadouts;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.Underpasses;
import td.world.GameWorld;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Builds one enemy's frame the way the board does, for the tests of what each place on it shows. */
final class EnemyFrameBuilds {

    private EnemyFrameBuilds() {
    }

    static GameWorld contextWithStraightPath() {
        GameWorld context = WorldFixtures.newWorldOnBoard(1, 1001, 1001);
        context.setPath(new Path(List.of(new Vec2(5, 5), new Vec2(105, 5))));
        return context;
    }

    static List<EnemyOverlayDraw> overlaysOf(EnemyMob enemy, int gameTime) {
        return builtAt(enemy, gameTime, 0.0).buildOverlays();
    }

    static EnemyFrameBuilder builtAt(EnemyMob enemy, int gameTime, double seconds) {
        EnemyFrameBuilder builder = new EnemyFrameBuilder(gameTime, 0.0, Optional.empty(), Set.of(), seconds,
                new EnemyFrameBuilder.HeatSources(), EnemyFrameBuilder.AuraBreaths.none(),
                new EnemyFrameBuilder.HexMarks(), BoardReadouts.ON,
                Map.of(), BossGround.none(), Underpasses.none(), Drenching.none());
        enemy.accept(builder);
        return builder;
    }
}
