package td.ui.hud;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.fixtures.EnemyFixtures;
import td.fixtures.EventDispatchThreadExtension;
import td.fixtures.LevelFixtures;
import td.fixtures.WorldFixtures;
import td.stat.StatWording;
import td.ui.sheet.EnemyInfoText;
import td.ui.sheet.TooltipSpot;
import td.wave.EnemySlot;
import td.wave.SpawnShape;
import td.wave.Wave;
import td.wave.WaveContent;
import td.wave.WaveSlot;
import td.world.GameWorld;
import td.world.LoadedLevel;

import java.awt.Point;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(EventDispatchThreadExtension.class)
class RoundGridTest {

    private static final int CELL = 40;
    private static final int WIDTH = 390;

    private final GameWorld world = WorldFixtures.newWorld();

    private Wave waveOf(List<EnemyDefinition> enemies) {
        List<WaveSlot> slots = new ArrayList<>();
        enemies.forEach(enemy -> slots.add(new EnemySlot(enemy, Rank.SOLDIER, SpawnShape.normal())));
        return new Wave(this.world, new WaveContent(slots), 1L);
    }

    /** Few kinds, a fuller row and too many: each is laid out its own way. */
    @Test
    void everyEnemyOfARoundOpensItsOwnPreviewWhereItStands() {
        for (int kinds : List.of(1, 5, 27)) {
            List<EnemyDefinition> enemies = IntStream.range(0, kinds)
                    .mapToObj(i -> EnemyFixtures.simpleDefinition("e" + i).withDisplayName("Enemy " + i)).toList();
            RoundGrid grid = new RoundGrid(WIDTH);
            LoadedLevel level = LevelFixtures.lanes(CELL, LevelFixtures.straightPath(CELL, 0, 4));
            grid.show(level, level.paths(), List.of(this.waveOf(enemies)));

            Set<Object> opened = new LinkedHashSet<>();
            for (int y = 0; y < 400; y += 5) {
                for (int x = 0; x < WIDTH; x += 5) {
                    grid.spotAt(new Point(x, y)).map(TooltipSpot::tooltip).ifPresent(tooltip -> opened.add(tooltip.sheet()));
                }
            }

            assertThat(opened).containsExactlyInAnyOrderElementsOf(enemies.stream()
                    .<Object>map(enemy -> PanelEnemy.previewMob(enemy, Rank.SOLDIER, this.world).accept(new EnemyInfoText(new StatWording(CELL))))
                    .toList());
        }
    }
}
