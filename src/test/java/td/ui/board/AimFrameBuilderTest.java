package td.ui.board;

import org.junit.jupiter.api.Test;
import td.path.Path;
import td.path.Vec2;
import td.spell.AimSight;
import td.tower.spell.AimMark;
import td.ui.render.AimDraw;
import td.ui.render.AimGroundDraw;
import td.ui.render.AimSignDraw;
import td.ui.render.PlacedDraw;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class AimFrameBuilderTest {

    private static final int SCALE = 32;
    private static final Path LANE = new Path(List.of(new Vec2(0, 16), new Vec2(320, 16)));

    private static List<PlacedDraw> build(boolean valid, AimMark... marks) {
        return AimFrameBuilder.build(new AimSight(valid, Optional.empty(), List.of(marks)), List.of(LANE), SCALE, 1,
                0f);
    }

    private static AimGroundDraw ground(List<PlacedDraw> placed) {
        return placed.stream().map(PlacedDraw::draw).filter(AimGroundDraw.class::isInstance)
                .map(AimGroundDraw.class::cast).findFirst().orElseThrow();
    }

    private static AimSignDraw sign(List<PlacedDraw> placed) {
        return placed.stream().map(PlacedDraw::draw).filter(AimSignDraw.class::isInstance)
                .map(AimSignDraw.class::cast).findFirst().orElseThrow();
    }

    @Test
    void eachStretchIsDrawnAsItsMarkSaysWhateverElseTheAimShows() {
        List<PlacedDraw> placed = build(true, new AimMark.Cell(2, 3),
                new AimMark.Stretch(0, 32, 96, AimMark.StretchRole.PREY),
                new AimMark.Stretch(0, 128, 192, AimMark.StretchRole.CROWD));

        assertThat(ground(placed).trails()).extracting(AimDraw.Trail::role)
                .containsExactly(AimDraw.TrailRole.PREY, AimDraw.TrailRole.CROWD);
    }

    @Test
    void onlyWhereAShellLandsIsItsMiddleMarkedOverTheBodies() {
        List<PlacedDraw> placed = build(true, new AimMark.Ring(new Vec2(40, 40), 64, AimMark.Role.REACH),
                new AimMark.Ring(new Vec2(40, 40), 48, AimMark.Role.SNAP),
                new AimMark.Ring(new Vec2(100, 40), 20, AimMark.Role.LANDING),
                new AimMark.Ring(new Vec2(140, 40), 20, AimMark.Role.CALLED),
                new AimMark.Ring(new Vec2(180, 40), 30, AimMark.Role.NUKE));

        assertThat(ground(placed).rings()).extracting(AimDraw.Ring::role).containsExactly(AimDraw.RingRole.REACH,
                AimDraw.RingRole.SNAP, AimDraw.RingRole.LANDING, AimDraw.RingRole.CALLED, AimDraw.RingRole.NUKE);
        assertThat(sign(placed).landings()).extracting(AimDraw.Ring::role)
                .containsExactly(AimDraw.RingRole.LANDING, AimDraw.RingRole.CALLED, AimDraw.RingRole.NUKE);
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
