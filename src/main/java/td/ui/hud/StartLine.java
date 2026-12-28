package td.ui.hud;

import td.dev.WaveSheet;
import td.dev.WaveSheet.Typing;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JLabel;
import javax.swing.JPanel;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.io.Serial;
import java.util.Optional;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

/** The level's name and what it starts with, a sum to edit; while nothing can be edited, the reason in the sum's place. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class StartLine extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private final JLabel level = PanelParts.label("");
    private final JLabel creditsLabel = PanelParts.label("Start credits");
    private final CreditsField credits;
    private final JLabel creditsEdited = PanelParts.label("•");
    private final JLabel locked = PanelParts.label("");

    private boolean creditsTyped;
    private transient WaveSheet sheet = WaveSheet.none();
    private transient IntConsumer onTyped = _ -> {
    };
    private transient IntPredicate onApply = _ -> true;
    private transient Runnable onDrop = () -> {
    };
    private transient Runnable onReleaseFocus = () -> {
    };

    StartLine() {
        super(new BorderLayout());
        this.credits = new CreditsField("", new TypedField.Acts(this::typed, this::entered, this::apply, this::dropped));
        this.setOpaque(false);
        this.level.setFont(Hud.font(Font.BOLD, Hud.BODY));
        this.locked.setForeground(Hud.TEXT_DIM);
        this.add(PanelParts.line(this.level, this.creditsLabel, this.credits.component(), this.creditsEdited), BorderLayout.WEST);
        this.add(this.locked, BorderLayout.EAST);
        // As tall with no field in it.
        this.setPreferredSize(new Dimension(0, this.getPreferredSize().height));
    }

    /** The field says this sum by now; nothing is to change yet. */
    void onTyped(IntConsumer listener) {
        this.onTyped = listener;
    }

    /** The level is to start with this sum; answers whether that is settled. */
    void onApply(IntPredicate listener) {
        this.onApply = listener;
    }

    /** What is typed is given up. */
    void onDrop(Runnable listener) {
        this.onDrop = listener;
    }

    /** The keys are to go back to the board. */
    void onReleaseFocus(Runnable listener) {
        this.onReleaseFocus = listener;
    }

    void setTooltips(TooltipLayer tooltips) {
        tooltips.watchSpots(this.creditsLabel, _ -> Optional.of(PanelParts.spot(this.creditsLabel, NamedTooltip.of("Start credits",
                "What the level starts with, from its next start on. A dot after it: it was changed since the game was started."))));
        tooltips.watchSpots(this.locked, _ -> Optional.of(this.sheet.level()).filter(now -> !now.editable())
                .map(_ -> PanelParts.spot(this.locked, NamedTooltip.of("Read only", WavePanelText.WHY_READ_ONLY))));
    }

    /** @param lock why nothing can be edited; empty while it can */
    void show(WaveSheet now, String lock) {
        this.sheet = now;
        this.level.setText(now.level().name());
        this.locked.setText(lock);
        this.creditsLabel.setVisible(lock.isEmpty());
        this.credits.component().setVisible(lock.isEmpty());
        this.creditsEdited.setVisible(lock.isEmpty() && now.level().creditsEdited());
        if (now.stage().edits().typing() != Typing.CREDITS) {
            this.creditsTyped = false;
            this.credits.fill(Optional.of(now.level().startingCredits()));
        }
    }

    private void typed() {
        this.creditsTyped = true;
        this.credits.credits().ifPresent(this.onTyped::accept);
    }

    private void apply() {
        if (this.creditsTyped) {
            this.credits.credits().ifPresentOrElse(this.onApply::test, this.onDrop);
        }
    }

    private void entered() {
        this.apply();
        this.onReleaseFocus.run();
    }

    private void dropped() {
        this.creditsTyped = false;
        this.onDrop.run();
        this.onReleaseFocus.run();
    }
}
