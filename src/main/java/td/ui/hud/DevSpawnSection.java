package td.ui.hud;

import td.dev.DevControls;
import td.dev.WaveSheet.Note;
import td.enemy.Rank;
import td.term.TermNumbers;
import td.ui.control.HudButton;
import td.ui.control.HudTextField;
import td.ui.control.HudToggleButton;
import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;
import td.ui.sheet.GlyphPainter;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.wave.WaveScriptSuggestions.Result;
import td.world.GameWorld;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static td.ui.hud.DevShortcuts.alt;
import static td.ui.hud.DevShortcuts.altShift;
import static td.ui.hud.PanelParts.button;
import static td.ui.hud.PanelParts.row;
import static td.ui.hud.PanelParts.rows;

/**
 * The dev panel's Spawn section: a wave script under the enemies it sends as it is typed, or under its problem, the rank and
 * the path it spawns on, and whether what it spawns is observed.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevSpawnSection {

    /** A rank's badge as it shows in the info pane, and a path's chevron beside it. */
    private static final int GLYPH_ICON = 11;
    private static final float PATH_CHEVRON_SIZE = 4f;
    private static final String CARD_PREVIEW = "preview";
    private static final String CARD_PROBLEM = "problem";

    private final Supplier<DevControls> dev;
    private final DevShortcuts shortcuts;
    private final Consumer<String> status;
    private final HudTextField script = new HudTextField("3 walker", 1);
    private final GlyphPainter glyphPainter = new GlyphPainter();
    private final CandidateLooks candidateLooks = new CandidateLooks(this::cellPixels, this.glyphPainter);
    private final ChoiceButton<Rank> rankChoice = new ChoiceButton<>(new Choices<>(List.of(Rank.values()),
            Comparator.naturalOrder(), TermNumbers::titleCase, _ -> "", this.candidateLooks::rank), Rank.GRUNT, this::choiceClosed);
    private final ChoiceButton<Integer> pathChoice = new ChoiceButton<>(this.pathChoices(1), 0, this::choiceClosed);
    private final PathWaveRow preview = new PathWaveRow();
    private final NoteLines problem = new NoteLines(true);
    private final CardLayout previewCards = new CardLayout();
    private final JPanel previewArea = new JPanel(this.previewCards);
    private final FieldCompleter scriptCompleter;
    private final JComponent component;

    private GameWorld world;
    /** The act and the number of its lanes the path picker offers. */
    private int offeredAct;
    private int offeredPaths = 1;
    private Consumer<String> onInfoText = _ -> {
    };

    DevSpawnSection(Supplier<DevControls> dev, DevShortcuts shortcuts, LiveControls live, Consumer<String> status) {
        this.dev = dev;
        this.shortcuts = shortcuts;
        this.status = status;
        this.script.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                DevSpawnSection.this.refreshPreview();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                DevSpawnSection.this.refreshPreview();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                DevSpawnSection.this.refreshPreview();
            }
        });
        shortcuts.releaseFocusOnEscape(this.script);
        this.scriptCompleter = new FieldCompleter(this.script,
                (text, caret) -> dev.get() == null ? Result.none() : dev.get().suggestWaveScript(text, caret),
                this.candidateLooks);

        // At the foot, by the script it is about.
        JPanel atFoot = new JPanel(new BorderLayout());
        atFoot.setOpaque(false);
        atFoot.add(this.problem, BorderLayout.SOUTH);
        this.previewArea.setOpaque(false);
        this.previewArea.add(this.preview, CARD_PREVIEW);
        this.previewArea.add(atFoot, CARD_PROBLEM);
        this.previewArea.setPreferredSize(new Dimension(0, PanelEnemy.HEIGHT));
        HudToggleButton observe = live.toggle("Observe", () -> dev.get().observesSpawns(), on -> dev.get().setObserveSpawns(on));
        HudButton snapshot = button("Snapshot", () -> {
            dev.get().snapshotObserved();
            status.accept("Writing a snapshot of every observed enemy");
        });
        HudButton spawn = button("Spawn", this::spawn);
        this.component = rows(this.previewArea, this.script, row(this.rankChoice.component(), this.pathChoice.component()),
                row(spawn, observe, snapshot));

        shortcuts.submitOnEnter(this.script, spawn, this::spawn);
        shortcuts.bind("Spawn", alt(KeyEvent.VK_S), "wave script", this.script);
        shortcuts.bind("Spawn", alt(KeyEvent.VK_R), "choose the rank", this.rankChoice);
        shortcuts.bind("Spawn", alt(KeyEvent.VK_P), "choose the path", this.pathChoice);
        shortcuts.bind("Spawn", altShift(KeyEvent.VK_S), "observe what it spawns", observe);
        shortcuts.bind("Spawn", altShift(KeyEvent.VK_M), "snapshot every observed enemy", snapshot);
    }

    JComponent component() {
        return this.component;
    }

    /** The layer the preview enemies' tooltips, and those of its script, open on. */
    void setTooltips(TooltipLayer tooltips) {
        this.preview.setTooltips(tooltips);
        this.problem.setTooltips(tooltips);
        this.scriptCompleter.setTooltips(tooltips);
    }

    /** The world whose level the preview and the path picker show. */
    void setGameWorld(GameWorld world) {
        this.world = world;
        this.preview.setGameWorld(world);
    }

    /** Called with a wave script's whole problem, for the info pane, where it wraps. */
    void onInfoText(Consumer<String> listener) {
        this.onInfoText = listener;
    }

    /** Whether a list this section opened has the keyboard focus. */
    boolean holdsFocus() {
        return this.rankChoice.holdsFocus() || this.pathChoice.holdsFocus();
    }

    /** Reads the installed level again: its paths are the ones the path picker offers. */
    void refresh() {
        this.offeredPaths = this.dev.get() == null ? 1 : this.dev.get().pathCount();
        this.offeredAct = this.world == null ? 0 : this.world.level().acts().now();
        this.pathChoice.offer(this.pathChoices(this.offeredPaths), Math.min(this.pathChoice.chosen(), this.offeredPaths - 1));
        this.refreshPreview();
    }

    /** Animates the wave preview on the render pulse, and offers the paths of a round that opened others. */
    void doTick(int gameTime) {
        if (this.world != null
                && (this.dev.get().pathCount() != this.offeredPaths || this.world.level().acts().now() != this.offeredAct)) {
            this.refresh();
        }
        this.preview.doTick(gameTime);
    }

    private void refreshPreview() {
        if (this.dev.get() == null) {
            return;
        }
        DevControls.WaveScriptCheck check = this.dev.get().checkWaveScript(this.script.getText(), this.rankChoice.chosen(), this.pathChoice.chosen());
        check.wave().ifPresent(wave -> this.preview.setWave(wave, this.world == null ? List.of() : this.world.level().paths()));
        this.problem.show(Note.problem(check.problem(), check.whole()));
        this.previewCards.show(this.previewArea, check.wave().isPresent() ? CARD_PREVIEW : CARD_PROBLEM);
    }

    /** The game board's cell size, asked only for an enemy's card, which the script field offers once a level is in. */
    private int cellPixels() {
        return this.world.getBoard().scale();
    }

    private Choices<Integer> pathChoices(int paths) {
        return new Choices<>(IntStream.range(0, paths).boxed().toList(), Comparator.naturalOrder(),
                path -> "Path " + (path + 1), _ -> "", this::pathLook);
    }

    /** A path shows the chevron its markers run with, in its colour. */
    private RowLook pathLook(int path) {
        Color color = this.pathColor(path);
        return new RowLook(new PaintedIcon(GLYPH_ICON, GLYPH_ICON,
                g2 -> this.glyphPainter.paintPathGlyph(g2, color, PATH_CHEVRON_SIZE)), color, color);
    }

    private void choiceClosed() {
        this.refreshPreview();
        this.shortcuts.releaseFocus();
    }

    private Color pathColor(int path) {
        if (this.world == null || path >= this.world.level().pathCount()) {
            return Hud.FOREGROUND;
        }
        return Hud.colorOf(this.world.level().paths().get(path).color());
    }

    /** A script with a problem puts the whole problem in the info pane, where it wraps. */
    private boolean spawn() {
        DevControls.WaveScriptCheck check = this.dev.get().checkWaveScript(this.script.getText(), this.rankChoice.chosen(), this.pathChoice.chosen());
        if (check.wave().isEmpty()) {
            this.onInfoText.accept("Wave script problem\n\n" + check.whole());
            this.status.accept("Nothing spawned: the problem is in Info");
            return false;
        }
        this.status.accept(this.dev.get().spawnWave(this.script.getText(), this.rankChoice.chosen(), this.pathChoice.chosen()));
        return true;
    }
}
