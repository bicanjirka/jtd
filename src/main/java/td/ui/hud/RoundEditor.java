package td.ui.hud;

import td.dev.DevControls;
import td.dev.RoundCheck;
import td.dev.RoundSplit;
import td.dev.WaveSheet;
import td.dev.WaveSheet.OpenRound;
import td.dev.WaveSheet.Typing;
import td.ui.control.HudScroll;
import td.ui.paint.Hud;
import td.ui.sheet.GlyphPainter;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.wave.RoundDefinition;
import td.world.GameWorld;
import td.world.PathRuntime;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Point;
import java.awt.Rectangle;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

/**
 * The open round's fields: what it should pay, over how that splits up, and a {@link LaneEditor} for each lane. They say
 * what the file says until the player types; then they are the player's until the edit is applied, dropped or settled.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RoundEditor {

    private static final int LANE_GAP = 6;

    /** What the player does with the round typed. */
    record Acts(BiConsumer<Integer, RoundDefinition> typed, BiPredicate<Integer, RoundDefinition> apply, Runnable drop,
            Runnable releaseFocus) {
    }

    private final int width;
    private final Acts acts;
    private final TypedField.Acts field;
    private final CreditsField pays;
    private final JLabel title = new JLabel();
    private final JLabel count = PanelParts.label("");
    private final JLabel paysLabel = PanelParts.label("Round should pay");
    private final JLabel split = PanelParts.label(" ");
    private final JPanel head = new JPanel(new BorderLayout());
    private final Lanes lanes = new Lanes();
    private final JScrollPane scroll = HudScroll.around(this.lanes);
    private final List<LaneEditor> editors = new ArrayList<>();
    private final CandidateLooks looks;

    private Optional<GameWorld> world = Optional.empty();
    private Optional<DevControls> dev = Optional.empty();
    private Optional<TooltipLayer> tooltips = Optional.empty();
    private Optional<OpenRound> open = Optional.empty();
    private int rounds;
    /** An edit of these fields is open. */
    private boolean typing;
    /** The fields may say something else than the file does. */
    private boolean typedIn;

    /** @param width how wide a lane is */
    RoundEditor(int width, Acts acts) {
        this.width = width;
        this.acts = acts;
        this.field = new TypedField.Acts(this::typed, this::enter, this::apply, this::escape);
        this.pays = new CreditsField(WavePanelText.NO_NUMBER, this.field);
        this.looks = new CandidateLooks(() -> this.world.map(shown -> shown.getBoard().scale()).orElse(1), new GlyphPainter());
        this.title.setFont(Hud.font(Font.BOLD, Hud.TITLE));
        this.title.setForeground(Hud.FOREGROUND);
        this.count.setForeground(Hud.TEXT_DIM);
        this.split.setForeground(Hud.TEXT_DIM);
        this.split.setHorizontalAlignment(JLabel.RIGHT);
        this.head.setOpaque(false);
        this.head.add(PanelParts.line(this.title, this.count), BorderLayout.WEST);
        this.head.add(PanelParts.line(this.paysLabel, this.pays.component()), BorderLayout.EAST);
        this.head.add(this.split, BorderLayout.SOUTH);
        // The last round has no number: its line stays as tall as the others'.
        this.head.setPreferredSize(new Dimension(width, this.head.getPreferredSize().height));
    }

    /** The round's name, what it pays and how that splits up. */
    JComponent head() {
        return this.head;
    }

    /** The lanes, scrolled where they are taller than their room. */
    JComponent lanes() {
        return this.scroll;
    }

    void setGameWorld(GameWorld world, DevControls controls) {
        this.world = Optional.of(world);
        this.dev = Optional.of(controls);
        this.editors.forEach(editor -> editor.setGameWorld(world, controls));
    }

    void setTooltips(TooltipLayer layer) {
        this.tooltips = Optional.of(layer);
        this.editors.forEach(editor -> editor.setTooltips(layer));
        layer.watchSpots(this.paysLabel, _ -> Optional.of(PanelParts.spot(this.paysLabel, NamedTooltip.of("Round should pay",
                "What the round pays in all if nothing leaks, up to " + RoundDefinition.MOST_PAY + ". Above what its scripts are worth the"
                        + " rest is paid if nothing leaks; below it every kill pays less. Empty: every kill pays its price, those of"
                        + " enemies the fight brings too."))));
    }

    /** Whether the fields are behind {@code sheet}, whose edit was applied, dropped or settled. */
    private boolean isBehind(WaveSheet sheet) {
        return this.typedIn && sheet.stage().edits().typing() != Typing.ROUND;
    }

    /** Another level: whatever its round says is news. */
    void forget() {
        this.open = Optional.empty();
    }

    void show(WaveSheet sheet, boolean locked) {
        sheet.table().open().ifPresent(now -> {
            boolean other = this.open.filter(before -> before.round() == now.round()).isEmpty();
            boolean isNews = !this.open.equals(sheet.table().open()) || this.rounds != sheet.table().rows().size();
            if (this.isBehind(sheet) || (!this.typedIn && isNews)) {
                this.open = sheet.table().open();
                this.rounds = sheet.table().rows().size();
                this.fill(now);
            }
            if (other) {
                this.scroll.getViewport().setViewPosition(new Point(0, 0));
            }
        });
        this.pays.component().setEnabled(!locked);
        this.editors.forEach(editor -> editor.setLocked(locked));
    }

    private void fill(OpenRound now) {
        this.typing = false;
        this.typedIn = false;
        this.title.setText("Round " + now.round());
        this.count.setText("/" + this.rounds);
        this.paysLabel.setVisible(!this.isLast(now));
        this.pays.component().setVisible(!this.isLast(now));
        this.pays.fill(now.written().pays());
        int lanesNow = now.written().lanes().size();
        while (this.editors.size() < lanesNow) {
            this.addLane();
        }
        for (int lane = 0; lane < this.editors.size(); lane++) {
            this.editors.get(lane).setVisible(lane < lanesNow);
            this.editors.get(lane).fill(lane < lanesNow ? now.written().lane(lane) : "");
        }
        this.showSplit(now, now.split(), now.written().pays());
        this.showCheck(now, now.written(), true);
        this.lanes.revalidate();
    }

    private void addLane() {
        LaneEditor editor = new LaneEditor(this.field, this.looks);
        this.world.ifPresent(shown -> this.dev.ifPresent(controls -> editor.setGameWorld(shown, controls)));
        this.tooltips.ifPresent(editor::setTooltips);
        this.editors.add(editor);
        this.lanes.add(editor);
    }

    private boolean isLast(OpenRound now) {
        return now.round() == this.rounds;
    }

    private RoundDefinition said(OpenRound now) {
        return new RoundDefinition(this.editors.stream().limit(now.written().lanes().size()).map(LaneEditor::text).toList(),
                this.pays.credits().filter(_ -> !this.isLast(now)));
    }

    private void typed() {
        this.open.ifPresent(now -> {
            this.typing = true;
            this.typedIn = true;
            RoundDefinition said = this.said(now);
            this.acts.typed().accept(now.round(), said);
            this.showCheck(now, said, false);
        });
    }

    private void showCheck(OpenRound now, RoundDefinition said, boolean done) {
        this.dev.ifPresent(controls -> {
            RoundCheck check = controls.checkRound(now.round(), said);
            List<PathRuntime> lanes = this.world.map(shown -> shown.level().lanesAt(now.round() - 1)).orElse(List.of());
            for (int lane = 0; lane < check.lanes().size(); lane++) {
                this.editors.get(lane).show(check.lanes().get(lane), lanes, done);
            }
            check.split().ifPresent(known -> this.showSplit(now, known, said.pays()));
        });
    }

    private void showSplit(OpenRound now, RoundSplit known, Optional<Integer> number) {
        this.split.setText(WavePanelText.split(known, number, this.isLast(now)));
    }

    private void apply() {
        this.open.filter(_ -> this.typing).ifPresent(now -> {
            RoundDefinition said = this.said(now);
            if (this.acts.apply().test(now.round(), said)) {
                this.typing = false;
            } else {
                this.showCheck(now, said, true);
            }
        });
    }

    private void enter() {
        this.apply();
        if (!this.typing) {
            this.acts.releaseFocus().run();
        }
    }

    private void escape() {
        this.typing = false;
        this.acts.drop().run();
        this.acts.releaseFocus().run();
    }

    /** The lanes one under another, each as tall as its script. */
    private final class Lanes extends JPanel {

        @Serial
        private static final long serialVersionUID = 1L;

        Lanes() {
            super(null);
            this.setBackground(Hud.BACKGROUND);
        }

        @Override
        public Dimension getPreferredSize() {
            int height = RoundEditor.this.editors.stream().filter(LaneEditor::isVisible)
                    .mapToInt(editor -> editor.heightAt(RoundEditor.this.width) + LANE_GAP).sum();
            return new Dimension(RoundEditor.this.width, height);
        }

        @Override
        public void doLayout() {
            int y = 0;
            for (LaneEditor editor : RoundEditor.this.editors) {
                int height = editor.isVisible() ? editor.heightAt(RoundEditor.this.width) : 0;
                editor.setBounds(0, y, RoundEditor.this.width, height);
                y += editor.isVisible() ? height + LANE_GAP : 0;
            }
        }

        /** Follows the caret of the player alone: a field that is filled moves its own. */
        @Override
        public void scrollRectToVisible(Rectangle wanted) {
            if (RoundEditor.this.typedIn) {
                super.scrollRectToVisible(wanted);
            }
        }
    }
}
