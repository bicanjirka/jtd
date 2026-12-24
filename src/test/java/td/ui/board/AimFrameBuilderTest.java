package td.ui.board;

import org.junit.jupiter.api.Test;
import td.fixtures.FakeTerm;
import td.path.Lane;
import td.path.Path;
import td.path.Vec2;
import td.spell.AimSight;
import td.term.TermText;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.ui.render.AimSignDraw;
import td.ui.render.PlacedDraw;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AimFrameBuilderTest {

    private static final int SCALE = 32;
    private static final Path LANE = new Path(List.of(new Vec2(0, 16), new Vec2(320, 16)));

    private static List<PlacedDraw> build(boolean valid, AimMark... marks) {
        return AimFrameBuilder.build(AimSight.of(new FakeTerm("spell.fake", "Fake", TermText.of("does nothing")),
                AimPreview.of(valid, List.of(marks))), List.of(Lane.of(LANE)), SCALE,
                1, 0f);
    }

    private static AimSignDraw sign(List<PlacedDraw> placed) {
        return placed.stream().map(PlacedDraw::draw).filter(AimSignDraw.class::isInstance)
                .map(AimSignDraw.class::cast).findFirst().orElseThrow();
    }

    @Test
    void anAimThatCastsNothingIsCrossedWhereAnEnemyMustBeAndNotWhereACrowdWouldWait() {
        AimMark prey = new AimMark.Stretch(0, 32, 96, AimMark.StretchRole.PREY);
        AimMark crowd = new AimMark.Stretch(0, 128, 192, AimMark.StretchRole.CROWD);

        List<PlacedDraw> blocked = build(false, prey, crowd);
        List<PlacedDraw> valid = build(true, prey, crowd);

        assertThat(sign(blocked).crosses()).extracting(cross -> new Vec2(cross.x(), cross.y()))
                .containsExactly(new Vec2(32, 16));
        assertThat(valid).extracting(PlacedDraw::draw).noneMatch(AimSignDraw.class::isInstance);
    }
}
