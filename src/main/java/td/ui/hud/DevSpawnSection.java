package td.ui.hud;

import td.dev.DevControls;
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
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static td.ui.hud.DevParts.button;
import static td.ui.hud.DevParts.label;
import static td.ui.hud.DevParts.row;
import static td.ui.hud.DevParts.toggle;
import static td.ui.hud.DevParts.widthFollowsPanel;
import static td.ui.hud.DevShortcuts.alt;
import static td.ui.hud.DevShortcuts.altShift;

/**
 * The dev panel's Spawn row: a wave script with the rank and path it spawns on, its preview as it is typed, or its
 * problem, and whether what it spawns is observed.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevSpawnSection {

    /** A rank's badge as it shows in the info pane, and a path's chevron beside it. */
    private static final int GLYPH_ICON = 11;
    private static final float PATH_CHEVRON_SIZE = 4f;
    private static final Color PROBLEM = new Color(255, 140, 120);
    private static final String CARD_PREVIEW = "preview";
    private static final String CARD_PROBLEM = "problem";
    /** The preview strip is as tall as its enemy slots plus their padding. */
    private static final int PREVIEW_WIDTH = 160;
    private static final int PREVIEW_HEIGHT = PanelEnemy.HEIGHT;

    private final Supplier<DevControls> dev;
    private final DevShortcuts shortcuts;
    private final Consumer<String> status;
    private final HudTextField script = new HudTextField("3 walker", 14);
    private final GlyphPainter glyphPainter = new GlyphPainter();
    private final CandidateLooks candidateLooks = new CandidateLooks(this::cellPixels, this.glyphPainter);
    private final ChoiceButton<Rank> rankChoice = new ChoiceButton<>(new Choices<>(List.of(Rank.values()),
            Comparator.naturalOrder(), TermNumbers::titleCase, _ -> "", this.candidateLooks::rank), Rank.GRUNT, this::choiceClosed);
    private final ChoiceButton<Integer> pathChoice = new ChoiceButton<>(this.pathChoices(1), 0, this::choiceClosed);
    private final HudToggleButton observeSpawns = toggle("Observe");
    private final PathWaveRow preview = new PathWaveRow();
    private final JLabel problem = label("");
    private final CardLayout previewCards = new CardLayout();
    private final JPanel previewArea = new JPanel(this.previewCards);
    private final FieldCompleter scriptCompleter;
    private final JComponent component;

    private GameWorld world;
    private Consumer<String> onInfoText = _ -> {
    };

    DevSpawnSection(Supplier<DevControls> dev, DevShortcuts shortcuts, Consumer<String> status) {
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
        this.observeSpawns.addActionListener(_ -> dev.get().setObserveSpawns(this.observeSpawns.isSelected()));
        shortcuts.releaseFocusOnEscape(this.script);
        this.scriptCompleter = new FieldCompleter(this.script,
                (text, caret) -> dev.get() == null ? Result.none() : dev.get().suggestWaveScript(text, caret),
                this.candidateLooks);

        this.problem.setForeground(PROBLEM);
        this.previewArea.setOpaque(false);
        this.previewArea.add(this.preview, CARD_PREVIEW);
        this.previewArea.add(this.problem, CARD_PROBLEM);
        this.previewArea.setPreferredSize(new Dimension(PREVIEW_WIDTH, PREVIEW_HEIGHT));
        widthFollowsPanel(this.problem);
        JPanel spawnRow = new JPanel(new GridBagLayout());
        spawnRow.setOpaque(false);
        HudButton snapshot = button("Snapshot", () -> {
            dev.get().snapshotObserved();
            status.accept("Writing a snapshot of every observed enemy");
        });
        HudButton spawn = button("Spawn", this::spawn);
        spawnRow.add(row(this.script, this.rankChoice.component(), this.pathChoice.component(), this.observeSpawns,
                spawn, snapshot));
        GridBagConstraints previewCell = new GridBagConstraints();
        previewCell.weightx = 1.0;
        previewCell.fill = GridBagConstraints.HORIZONTAL;
        previewCell.insets = new Insets(0, DevParts.CONTROL_GAP - 4, 0, 0);
        spawnRow.add(this.previewArea, previewCell);
        this.component = spawnRow;

        shortcuts.submitOnEnter(this.script, spawn, this::spawn);
        shortcuts.bind("Spawn", alt(KeyEvent.VK_S), "wave script", this.script);
        shortcuts.bind("Spawn", alt(KeyEvent.VK_R), "choose the rank", this.rankChoice);
        shortcuts.bind("Spawn", alt(KeyEvent.VK_P), "choose the path", this.pathChoice);
        shortcuts.bind("Spawn", altShift(KeyEvent.VK_S), "observe what it spawns", this.observeSpawns);
        shortcuts.bind("Spawn", altShift(KeyEvent.VK_M), "snapshot every observed enemy", snapshot);
    }

    JComponent component() {
        return this.component;
    }

    /** The layer the preview enemies' tooltips, and those of the script's suggestions, open on. */
    void setTooltips(TooltipLayer tooltips) {
        this.preview.setTooltips(tooltips);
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

    /** Whether a list this row opened has the keyboard focus. */
    boolean holdsFocus() {
        return this.rankChoice.holdsFocus() || this.pathChoice.holdsFocus();
    }

    /** Reads the installed level again: its paths are the ones the path picker offers. */
    void refresh() {
        int paths = this.dev.get() == null ? 1 : this.dev.get().pathCount();
        this.pathChoice.offer(this.pathChoices(paths), Math.min(this.pathChoice.chosen(), paths - 1));
        this.refreshPreview();
    }

    /** Animates the wave preview on the render pulse. */
    void doTick(int gameTime) {
        this.preview.doTick(gameTime);
    }

    private void refreshPreview() {
        if (this.dev.get() == null) {
            return;
        }
        DevControls.WaveScriptCheck check = this.dev.get().checkWaveScript(this.script.getText(), this.rankChoice.chosen(), this.pathChoice.chosen());
        check.wave().ifPresent(this.preview::setWave);
        this.problem.setText(check.problem());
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
            this.onInfoText.accept("Wave script problem\n\n" + check.problem());
            this.status.accept("Nothing spawned: the problem is in Info");
            return false;
        }
        this.status.accept(this.dev.get().spawnWave(this.script.getText(), this.rankChoice.chosen(), this.pathChoice.chosen()));
        return true;
    }
}
