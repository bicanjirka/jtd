package td.ui.hud;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import td.GameEngine;
import td.dev.DevControls;
import td.fixtures.EventDispatchThreadExtension;
import td.fixtures.FakeGameHost;
import td.ui.control.HudButton;
import td.ui.control.HudTextField;
import td.ui.control.HudToggleButton;

import java.awt.Container;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(EventDispatchThreadExtension.class)
class PanelDevTest {

    private final PanelDev panel = new PanelDev();

    @Test
    void holdingAltShowsEachControlsChipOverItAndLettingGoTakesThemAway() {
        HudButton killAll = within(this.panel, HudButton.class).filter(button -> "Kill all".equals(button.getText())).findFirst().orElseThrow();

        this.panel.revealChips(true);
        String held = killAll.face().chip();
        this.panel.revealChips(false);

        assertThat(held).isEqualTo("K");
        assertThat(killAll.face().overlay()).isTrue();
        assertThat(killAll.face().hasChip()).isFalse();
    }

    @Test
    void theTogglesAndTheHealthFieldSayWhatTheGameDoesWhoeverChangedIt() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        DevControls dev = new DevControls(engine.getGameWorld(), engine::cellHighlight, engine::roundsBefore);
        this.panel.setGameWorld(engine.getGameWorld(), dev);

        dev.setInfiniteLives(true);
        dev.setFreeBuild(true);
        dev.setUpgradeGatesIgnored(true);
        dev.setSpellsCastThemselves(true);
        dev.setSpellsWithoutCooldown(true);
        dev.setObserveSpawns(true);
        dev.setEnemyHealthPercent(250);
        this.panel.doTick(1);
        long lit = this.litToggles();
        List<String> withCheats = this.fieldTexts();
        dev.endCheats();
        dev.setObserveSpawns(false);
        this.panel.doTick(2);

        assertThat(lit).isEqualTo(6);
        assertThat(withCheats).contains("250");
        assertThat(this.litToggles()).isZero();
        assertThat(this.fieldTexts()).contains("100").doesNotContain("250");
    }

    private long litToggles() {
        return within(this.panel, HudToggleButton.class).filter(HudToggleButton::isSelected).count();
    }

    private List<String> fieldTexts() {
        return within(this.panel, HudTextField.class).map(HudTextField::getText).toList();
    }

    private static <T> Stream<T> within(Container root, Class<T> kind) {
        return Stream.of(root.getComponents()).flatMap(child -> Stream.concat(Stream.of(child).filter(kind::isInstance).map(kind::cast),
                child instanceof Container container ? within(container, kind) : Stream.empty()));
    }
}
