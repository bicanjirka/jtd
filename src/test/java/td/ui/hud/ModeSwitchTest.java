package td.ui.hud;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import td.fixtures.EventDispatchThreadExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(EventDispatchThreadExtension.class)
class ModeSwitchTest {

    private static final List<String> MODES = List.of("none", "some", "every");

    private final ModeSwitch<String> modes = new ModeSwitch<>(MODES, "some", Function.identity(),
            word -> Optional.of(word).filter(MODES::contains));
    private final List<String> reported = new ArrayList<>();

    @Test
    void aClickOnAModeChoosesItAloneAlsoWhenItIsChosenAlready() {
        this.modes.onChoice(this.reported::add);

        this.modes.buttons().getFirst().doClick();
        this.modes.buttons().getFirst().doClick();

        assertThat(this.reported).containsOnly("none");
        assertThat(this.modes.buttons()).extracting(button -> button.isSelected()).containsExactly(true, false, false);
    }

    @Test
    void aKeptChoiceIsShownAndReportedAndAWordThatNamesNoModeMeansTheFirst() {
        this.modes.onChoice(this.reported::add);

        this.modes.restore(Optional.of("every"));
        this.modes.restore(Optional.of("loud"));
        this.modes.restore(Optional.empty());

        assertThat(this.reported).containsExactly("every", "some", "some");
    }
}
