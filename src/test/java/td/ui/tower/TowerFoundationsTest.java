package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.ui.render.LoadedShell;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TowerFoundationsTest {

    @Test
    void aTableMissingALookIsRejectedByName() {
        Map<TowerLook, String> rows = new EnumMap<>(TowerLook.class);
        for (TowerLook look : TowerLook.values()) {
            rows.put(look, look.name());
        }
        rows.remove(TowerLook.AERIE);

        assertThatThrownBy(() -> TowerFoundations.checkedComplete(rows))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(TowerLook.AERIE.name());
    }

    @Test
    void everyLooksFoundationNeverShrinksAndEndsWiderThanItStarts() {
        for (TowerLook look : drawnByFoundations()) {
            for (int tier = 1; tier < TowerFoundations.TIERS; tier++) {
                TowerFoundations.Foundation lower = TowerFoundations.of(look, tier - 1);
                TowerFoundations.Foundation upper = TowerFoundations.of(look, tier);

                assertThat(upper.footprint()).as("%s tier %d", look, tier).isGreaterThanOrEqualTo(lower.footprint());
                assertThat(upper.parts()).as("%s tier %d", look, tier).isNotEmpty();
            }
            assertThat(TowerFoundations.of(look, TowerFoundations.TIERS - 1).footprint()).as(look.name())
                    .isGreaterThan(TowerFoundations.of(look, 0).footprint());
        }
    }

    @Test
    void aLookWhoseBodyIsStillBuildsTheSameBodyWhateverItHolds() {
        for (TowerLook look : drawnByFoundations()) {
            if (!TowerFoundations.stillBody(look)) {
                continue;
            }
            for (int tier = 0; tier < TowerFoundations.TIERS; tier++) {
                TowerFoundations.Foundation idle = TowerFoundations.of(look, tier);
                for (TowerPose pose : poses()) {
                    TowerFoundations.Foundation posed = TowerFoundations.of(look, tier, pose);
                    assertThat(outlines(posed.parts())).as("%s tier %d body in %s", look, tier, pose)
                            .isEqualTo(outlines(idle.parts()));
                    assertThat(outlines(posed.front())).as("%s tier %d front in %s", look, tier, pose)
                            .isEqualTo(outlines(idle.front()));
                }
            }
        }
    }

    @Test
    void everyLookIsBuiltAtEveryTierInEveryPose() {
        for (TowerLook look : drawnByFoundations()) {
            for (int tier = 0; tier < TowerFoundations.TIERS; tier++) {
                for (TowerPose pose : poses()) {
                    assertThat(TowerFoundations.of(look, tier, pose).parts()).as("%s tier %d in %s", look, tier, pose)
                            .isNotEmpty();
                }
            }
        }
    }

    @Test
    void aLookThatAimsShootsFromPastItsCentreAndOneThatDoesNotFromItsTop() {
        for (TowerLook look : drawnByFoundations()) {
            TowerFoundations.Foundation built = TowerFoundations.of(look, 0);
            if (built.aims()) {
                assertThat(built.anchors().muzzle()).as(look.name()).isPositive();
            } else {
                assertThat(built.anchors().muzzle()).as(look.name()).isZero();
                assertThat(built.anchors().muzzleHeight()).as(look.name()).isEqualTo(built.anchors().top());
            }
        }
    }

    @Test
    void posesThatDifferByLessThanAStepShareOneBuild() {
        TowerFoundations.Foundation one = TowerFoundations.of(TowerLook.MORTAR, 1, TowerPose.idle().refilling(0.52f));
        TowerFoundations.Foundation other = TowerFoundations.of(TowerLook.MORTAR, 1, TowerPose.idle().refilling(0.46f));

        assertThat(one).isSameAs(other);
    }

    @Test
    void aTierAboveTheLastWearsTheLastsFoundation() {
        TowerFoundations.Foundation last = TowerFoundations.of(TowerLook.MORTAR, TowerFoundations.TIERS - 1);

        assertThat(TowerFoundations.of(TowerLook.MORTAR, TowerFoundations.TIERS + 2)).isSameAs(last);
    }

    /** The looks no family draws as a work yet: the foundations paint them. */
    private static List<TowerLook> drawnByFoundations() {
        return Arrays.stream(TowerLook.values()).filter(look -> TowerWorks.designOf(look).isEmpty()).toList();
    }

    /** One pose per cue, every shell, a full rack, and the moments of a shot. */
    private static List<TowerPose> poses() {
        List<TowerPose> poses = new ArrayList<>();
        for (TowerCue cue : TowerCue.values()) {
            poses.add(TowerPose.idle().with(cue));
        }
        for (LoadedShell shell : LoadedShell.values()) {
            poses.add(TowerPose.idle().withLoad(List.of(shell)).with(TowerCue.VOLLEY));
        }
        poses.add(TowerPose.idle().fired());
        poses.add(TowerPose.idle().refilling(0f));
        poses.add(TowerPose.idle().reloading(0.5f));
        poses.add(TowerPose.idle().withStacks(3));
        poses.add(TowerPose.idle().withStacks(5));
        poses.add(TowerPose.idle().with(TowerCue.FRENZY).withBeat(1));
        for (int beat = 0; beat <= MortarFoundation.STRIDE_COCKED; beat++) {
            poses.add(TowerPose.idle().withBeat(beat).with(TowerCue.LONG_BARREL));
        }
        poses.add(TowerPose.idle().withStock(List.of(LoadedShell.values())).withLoad(List.of(LoadedShell.values()))
                .reloading(0.5f));
        poses.add(TowerPose.idle().withPanes(List.of(TowerLook.SNIPER, TowerLook.MORTAR)));
        return poses;
    }

    private static List<String> outlines(List<TowerFoundations.Part> parts) {
        return parts.stream().map(part -> part.kind() + " " + part.z0() + " " + part.height() + " "
                + part.shape().getBounds2D()).toList();
    }
}
