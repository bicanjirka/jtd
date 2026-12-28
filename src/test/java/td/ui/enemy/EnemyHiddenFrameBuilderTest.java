package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.ui.render.AffixLook;
import td.ui.render.BodyRow;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.PlacedDraw;
import td.ui.render.RankLook;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EnemyHiddenFrameBuilderTest {

    private static EnemyHiddenFrameBuilder.Living cloaked(float cloakProgress) {
        EnemyBodyDraw body = new EnemyBodyDraw(EnemyLook.CIRCLE, 50, 50, 0, 10, cloakProgress, RankLook.GRUNT, 0, 0, 0, AffixLook.NONE);
        return new EnemyHiddenFrameBuilder.Living(body, BodyRow.open(PlacedDraw.rowOf(body.y(), body.scale())));
    }

    private static List<PlacedDraw> outlines(EnemyHiddenFrameBuilder.Living behind, EnemyHiddenFrameBuilder.Living before) {
        List<PlacedDraw> outlines = new ArrayList<>();
        List<EnemyHiddenFrameBuilder.Living> both = List.of(behind, before);
        EnemyHiddenFrameBuilder.add(both, EnemyHiddenFrameBuilder.covers(both, List.of(), 32), outlines);
        return outlines;
    }

    @Test
    void anOutlineNeverGivesAwayAnInvisibleEnemy() {
        assertThat(outlines(cloaked(0), cloaked(0))).hasSize(1);
        assertThat(outlines(cloaked(1), cloaked(0))).isEmpty();
        assertThat(outlines(cloaked(0), cloaked(1))).isEmpty();
    }
}
