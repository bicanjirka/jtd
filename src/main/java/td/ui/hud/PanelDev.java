package td.ui.hud;

import td.dev.CellReadout;
import td.dev.DevControls;
import td.dev.DevEffects;
import td.dev.DevSelection;
import td.effect.EffectKind;
import td.enemy.Rank;
import td.term.Side;
import td.term.TermNumbers;
import td.tower.TowerTerm;
import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.ui.control.HudControls;
import td.ui.control.HudTextField;
import td.ui.control.HudToggleButton;
import td.ui.control.PaintedIcon;
import td.ui.paint.Hud;
import td.ui.render.Palette;
import td.ui.sheet.GlyphPainter;
import td.ui.sheet.TermLooks;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.wave.WaveScriptSuggestions.Result;
import td.world.GameWorld;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.Serial;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;

/**
 * The hidden dev panel (Ctrl+Shift+D) for playtesting: set the economy, spawn any wave script,
 * move through the level, dial the game speed by ticks per second, push the selected tower or enemy about
 * and show the cell grid. Board changes go to {@link DevControls}; changes to the level's lifecycle
 * go up through the {@code onX} setters.
 * <p>
 * Every control has an Alt shortcut, which {@link #runShortcut} runs for the frame; holding Alt shows each one's
 * chip ({@link #revealChips}). A shortcut on a field gives it the focus; Enter applies it and hands the keys back to
 * the board, as Esc does, and while a field has the focus the button Enter presses shows the Enter chip.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class PanelDev extends JPanel implements CellReadout {

    @Serial
    private static final long serialVersionUID = 1L;

    /** A rank's badge as it shows in the info pane, and a path's chevron beside it. */
    private static final int GLYPH_ICON = 11;
    private static final float PATH_CHEVRON_SIZE = 4f;
    private static final Color PROBLEM = new Color(255, 140, 120);
    private static final Color MUTED = Hud.TEXT_PROSE;
    private static final String CARD_PREVIEW = "preview";
    private static final String CARD_PROBLEM = "problem";
    private static final String CARD_NOTHING = "nothing";
    private static final String CARD_TOWER = "tower";
    private static final String CARD_ENEMY = "enemy";
    private static final Choices<EffectKind> ENEMY_EFFECTS = Choices.ofTerms(DevEffects.enemyKinds(),
            Comparator.comparing(EffectKind::category), kind -> kind.category().label(),
            kind -> TermLooks.frameOf(kind.category()), TermLooks::faceOf, DevEffects::whyUnusable);
    private static final Choices<TowerTerm> TOWER_TERMS = Choices.ofTerms(DevEffects.towerTerms(),
            Comparator.comparing(TowerTerm::side), term -> sideLabel(term.side()), PanelDev::sideFrame,
            TermLooks::faceOf, DevEffects::whyUngrantable);
    /** A selected unit's name has this much room, a longer one ending in an ellipsis, so its row never widens the panel. */
    private static final int SELECTED_NAME_WIDTH = 72;
    /** Space between sections, and between unrelated controls in a row. */
    private static final int ROW_GAP = 3;
    private static final int CONTROL_GAP = 12;
    /** The preview strip is as tall as its enemy slots plus their padding. */
    private static final int PREVIEW_WIDTH = 160;
    private static final int PREVIEW_HEIGHT = PanelEnemy.HEIGHT;

    private final HudTextField credits = new HudTextField("10000", 6);
    private final HudTextField lives = new HudTextField("20", 4);
    private final HudTextField script = new HudTextField("3 walker", 14);
    private final HudTextField jumpTo = new HudTextField("1", 3);
    private final HudTextField xp = new HudTextField("150", 4);
    private final HudTextField enemyHealth = new HudTextField("100", 4);
    private final DevFieldSlots<EffectKind> effectFields = new DevFieldSlots<>(DevEffects.enemyKinds(),
            DevEffects::enemyFields, EffectKind.CHILL);
    private final DevFieldSlots<TowerTerm> buffFields = new DevFieldSlots<>(DevEffects.towerTerms(),
            DevEffects::towerFields, TowerTerm.HASTE);
    private final ChoiceButton<EffectKind> effectChoice = new ChoiceButton<>(ENEMY_EFFECTS, EffectKind.CHILL,
            () -> this.choiceClosed(this.effectFields, this.effectChoice));
    private final ChoiceButton<TowerTerm> buffChoice = new ChoiceButton<>(TOWER_TERMS, TowerTerm.HASTE,
            () -> this.choiceClosed(this.buffFields, this.buffChoice));
    private final JLabel towerSelected = label("");
    private final JLabel enemySelected = label("");
    private final CardLayout selectionCards = new CardLayout();
    private final JPanel selectionArea = new JPanel(this.selectionCards);
    private final GlyphPainter glyphRenderer = new GlyphPainter();
    private final CandidateLooks candidateLooks = new CandidateLooks(this::cellPixels);
    private final ChoiceButton<Rank> rankChoice = new ChoiceButton<>(new Choices<>(List.of(Rank.values()),
            Comparator.naturalOrder(), TermNumbers::titleCase, rank -> "", this.candidateLooks::rank), Rank.GRUNT, this::spawnChoiceClosed);
    private final ChoiceButton<Integer> pathChoice = new ChoiceButton<>(this.pathChoices(1), 0,
            this::spawnChoiceClosed);
    private final HudToggleButton cellGridToggle = toggle("Cell grid");
    private final HudToggleButton observeSpawns = toggle("Observe");
    private final HudToggleButton observeSelected = toggle("Observe");
    private final PathWaveRow preview = new PathWaveRow();
    private final JLabel problem = label("");
    private final CardLayout previewCards = new CardLayout();
    private final JPanel previewArea = new JPanel(this.previewCards);
    private final JLabel pointerCell = label("");
    private final JLabel clickedCell = label("");
    private final JLabel speed = label("");
    private final JLabel status = label(" ");
    private final List<Shortcut> shortcuts = new ArrayList<>();
    private final List<HudButton> submitButtons = new ArrayList<>();

    private GameWorld world;
    private DevControls dev;
    private FieldCompleter scriptCompleter;
    private DevSelection shownSelection = DevSelection.none();
    private long shownReport;
    private boolean chipsRevealed = false;
    private Optional<HudButton> enterTarget = Optional.empty();
    private Runnable onSkipWave = () -> {
    };
    private IntConsumer onJumpToWave = wave -> {
    };
    private Runnable onRestart = () -> {
    };
    private Runnable onStep = () -> {
    };
    private IntConsumer onNudgeSpeed = delta -> {
    };
    private Runnable onResetTower = () -> {
    };
    private Runnable onSaveGame = () -> {
    };
    private Runnable onLoadGame = () -> {
    };
    private Consumer<Boolean> onCellGrid = shown -> {
    };
    private Consumer<String> onInfoText = text -> {
    };
    private Runnable onReleaseFocus = () -> {
    };

    public PanelDev() {
        initComponents();
    }

    /** The layer the preview enemies' tooltips, and those of the effects and buffs to choose from, open on. */
    public void setTooltips(TooltipLayer tooltips) {
        this.preview.setTooltips(tooltips);
        this.effectChoice.setTooltips(tooltips);
        this.buffChoice.setTooltips(tooltips);
        this.scriptCompleter.setTooltips(tooltips);
    }

    public void setGameWorld(GameWorld world, DevControls dev) {
        this.world = world;
        this.dev = dev;
        this.preview.setGameWorld(world);
        this.refresh();
    }

    public void onSkipWave(Runnable listener) {
        this.onSkipWave = listener;
    }

    public void onJumpToWave(IntConsumer listener) {
        this.onJumpToWave = listener;
    }

    public void onRestart(Runnable listener) {
        this.onRestart = listener;
    }

    public void onStep(Runnable listener) {
        this.onStep = listener;
    }

    /** Called with how many ticks per second faster the game should run; negative slows it. */
    public void onNudgeSpeed(IntConsumer listener) {
        this.onNudgeSpeed = listener;
    }

    public void onResetTower(Runnable listener) {
        this.onResetTower = listener;
    }

    public void onSaveGame(Runnable listener) {
        this.onSaveGame = listener;
    }

    public void onLoadGame(Runnable listener) {
        this.onLoadGame = listener;
    }

    /** Called with whether the cell grid should show. */
    public void onCellGrid(Consumer<Boolean> listener) {
        this.onCellGrid = listener;
    }

    /** Called with text for the info pane: the help, or a wave script's whole problem. */
    public void onInfoText(Consumer<String> listener) {
        this.onInfoText = listener;
    }

    /** Called when Esc leaves a field, so the board's keys work again. */
    public void onReleaseFocus(Runnable listener) {
        this.onReleaseFocus = listener;
    }

    /** Whether one of this panel's fields, or a list it opened, has the keyboard focus. */
    public boolean holdsFocus() {
        Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        return (owner != null && SwingUtilities.isDescendingFrom(owner, this)) || this.rankChoice.holdsFocus()
                || this.pathChoice.holdsFocus() || this.effectChoice.holdsFocus() || this.buffChoice.holdsFocus();
    }

    public boolean isCellGridOn() {
        return this.cellGridToggle.isSelected();
    }

    /** Reads the installed level again: its paths are the ones the path picker offers. */
    public void refresh() {
        int paths = this.dev == null ? 1 : this.dev.pathCount();
        this.pathChoice.offer(this.pathChoices(paths), Math.min(this.pathChoice.chosen(), paths - 1));
        this.refreshPreview();
    }

    public void showMessage(String message) {
        this.status.setText(message);
    }

    @Override
    public void showPointerCell(int cellX, int cellY) {
        this.pointerCell.setText("Pointer  " + cellX + ", " + cellY);
    }

    @Override
    public void clearPointerCell() {
        this.pointerCell.setText("Pointer  -");
    }

    @Override
    public void showClickedCell(int cellX, int cellY) {
        this.clickedCell.setText("Clicked  " + cellX + ", " + cellY);
    }

    /** The game's live speed; 0 while paused. */
    public void showTicksPerSecond(int ticksPerSecond) {
        this.speed.setText(ticksPerSecond + " ticks/s");
    }

    /** Animates the wave preview on the render pulse. */
    public void doTick(int gameTime) {
        this.preview.doTick(gameTime);
        this.refreshSelection();
        this.refreshReport();
    }

    /** Shows what a queued change turned out to do, once the game loop has run it. */
    private void refreshReport() {
        if (this.dev == null) {
            return;
        }
        DevControls.Report report = this.dev.report();
        if (report.serial() == this.shownReport) {
            return;
        }
        this.shownReport = report.serial();
        this.showMessage(report.text());
    }

    /** Shows the card for what is selected now, and names it; only a change repaints. */
    private void refreshSelection() {
        if (this.dev == null) {
            return;
        }
        DevSelection selection = this.dev.selection();
        if (selection.equals(this.shownSelection)) {
            return;
        }
        this.shownSelection = selection;
        boolean tower = selection.kind() == DevSelection.Kind.TOWER;
        this.towerSelected.setText(tower ? selection.description() : "");
        this.enemySelected.setText(tower ? "" : selection.description());
        this.observeSelected.setSelected(selection.observed());
        this.selectionCards.show(this.selectionArea, switch (selection.kind()) {
            case NONE -> CARD_NOTHING;
            case TOWER -> CARD_TOWER;
            case ENEMY -> CARD_ENEMY;
        });
    }

    /**
     * Runs the control bound to {@code stroke}, if any. Only while the panel shows, so a hidden
     * panel takes no keys.
     *
     * @return whether a control ran
     */
    public boolean runShortcut(KeyStroke stroke) {
        if (!this.isShowing()) {
            return false;
        }
        Optional<Shortcut> match = this.shortcuts.stream().filter(s -> s.stroke().equals(stroke)).findFirst();
        match.ifPresent(s -> s.target().press().run());
        return match.isPresent();
    }

    /**
     * Shows every control's Alt chip while {@code revealed}, drawn over the controls so nothing moves; hidden, the
     * Enter chip comes back on the button of a focused field.
     */
    public void revealChips(boolean revealed) {
        if (revealed != this.chipsRevealed) {
            this.chipsRevealed = revealed;
            this.refreshChips();
        }
    }

    private void refreshChips() {
        this.submitButtons.forEach(button -> button.setFace(button.face().withOverlayChip("")));
        for (Shortcut shortcut : this.shortcuts) {
            shortcut.target().chip().accept(this.chipsRevealed ? chipLabel(shortcut.stroke()) : "");
        }
        if (!this.chipsRevealed) {
            this.enterTarget.ifPresent(button -> button.setFace(button.face().withOverlayChip(GameKey.CONFIRM.chip())));
        }
    }

    /** Every shortcut and what the panel's controls do, for the info pane. */
    String helpText() {
        StringBuilder text = new StringBuilder("""
                Dev panel - ctrl+shift+d
                Alt+key presses a control;
                hold alt to see each key on
                its control. On a field it
                takes the focus; enter applies
                it, and enter or esc gives the
                keys back to the board.
                """);
        String group = "";
        for (Shortcut shortcut : this.shortcuts) {
            if (!shortcut.group().equals(group)) {
                group = shortcut.group();
                text.append('\n').append(group).append('\n');
            }
            text.append(keyName(shortcut.stroke())).append("  ").append(shortcut.name()).append('\n');
        }
        text.append("""

                The script is a level's wave
                script, as in "3 elite swarm
                4 walker". Brackets repeat a
                group and give it a rank and
                affixes, as in "soldier armored
                (2 shielded knight)". The
                preview updates as you type;
                hover it to inspect.
                The script field suggests the
                next token: tab or right takes
                the grey completion, down or up
                opens the list, left and right
                move between its columns, enter
                takes the highlighted row, a
                click takes any row, hover a
                row with an icon for its card,
                esc closes it.
                Health % applies to enemies
                that walk in after it is set.
                Kill all pays bounty and XP,
                clear all pays nothing.

                Observe writes every hit,
                effect, heal and cast an
                enemy goes through to the
                log, one OBSERVE line each,
                until it ends. By the spawn
                box it observes what Spawn
                makes; on a selected enemy,
                that one. What an observed
                enemy spawns is observed
                too. Snapshot writes each
                observed enemy's stats.

                Selected: click a tower or an
                enemy on the board. A tower
                takes XP, a buff or debuff
                and a reset (reset rebuilds
                it with no upgrades or XP).
                Jammed holds a jam on it, as
                a nearby enemy would. An
                enemy takes
                an effect, a clear, a kill (pays
                bounty and XP), a heal to full
                or a removal (pays nothing).
                The status line then says
                whether the effect took hold.
                Each effect, buff and debuff
                shows its own fields, and keeps what was
                typed in them. A greyed-out
                one says why the panel can't
                apply it. Hover one in the
                list to see what it does.""");
        return text.toString();
    }

    private void initComponents() {
        setLayout(new GridBagLayout());
        setBackground(Hud.BACKGROUND);
        setBorder(HudControls.panelBorder("Dev · ctrl+shift+d · alt+h help"));

        this.script.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                PanelDev.this.refreshPreview();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                PanelDev.this.refreshPreview();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                PanelDev.this.refreshPreview();
            }
        });
        this.cellGridToggle.addActionListener(evt -> this.onCellGrid.accept(this.cellGridToggle.isSelected()));
        this.observeSpawns.addActionListener(evt -> this.dev.setObserveSpawns(this.observeSpawns.isSelected()));
        // The selection shows whether it is observed once the game loop has done it, so the toggle waits for that.
        this.observeSelected.addActionListener(evt -> {
            this.observeSelected.setSelected(this.shownSelection.observed());
            this.showMessage(this.dev.toggleObserveSelected());
        });
        List<HudTextField> fields = new ArrayList<>(List.of(this.credits, this.lives, this.script, this.jumpTo, this.xp,
                this.enemyHealth));
        fields.addAll(this.effectFields.textFields());
        fields.addAll(this.buffFields.textFields());
        fields.forEach(this::releaseFocusOnEscape);
        this.scriptCompleter = new FieldCompleter(this.script,
                (text, caret) -> this.dev == null ? Result.none() : this.dev.suggestWaveScript(text, caret),
                this.candidateLooks);

        this.addEconomySection();
        this.addLevelSection();
        this.addSpeedSection();
        this.addSpawnSection();
        this.addSelectedSection();
        this.addBoardSection();

        this.refresh();
    }

    private void addEconomySection() {
        HudButton setCredits = button("Set", this::setCredits);
        HudButton setLives = button("Set", this::setLives);
        HudToggleButton infiniteLives = toggle("∞ Lives");
        infiniteLives.addActionListener(evt -> this.dev.setInfiniteLives(infiniteLives.isSelected()));
        HudToggleButton freeBuild = toggle("Free build");
        freeBuild.addActionListener(evt -> this.dev.setFreeBuild(freeBuild.isSelected()));
        HudToggleButton ignoreGates = toggle("Ignore gates");
        ignoreGates.addActionListener(evt -> this.dev.setUpgradeGatesIgnored(ignoreGates.isSelected()));
        this.section(0, "Economy", row(label("Credits"), this.credits, setCredits, gap(),
                label("Lives"), this.lives, setLives, gap(), infiniteLives, freeBuild, ignoreGates));

        this.submitOnEnter(this.credits, setCredits, this::setCredits);
        this.submitOnEnter(this.lives, setLives, this::setLives);
        this.bind("Economy", alt(KeyEvent.VK_C), "credits", this.credits);
        this.bind("Economy", alt(KeyEvent.VK_L), "lives", this.lives);
        this.bind("Economy", alt(KeyEvent.VK_I), "infinite lives", infiniteLives);
        this.bind("Economy", alt(KeyEvent.VK_B), "free build", freeBuild);
        this.bind("Economy", alt(KeyEvent.VK_U), "ignore upgrade gates", ignoreGates);
    }

    private void addLevelSection() {
        HudButton skip = button("Skip wave", () -> this.onSkipWave.run());
        HudButton restart = button("Restart", () -> this.onRestart.run());
        HudButton killAll = button("Kill all", () -> this.dev.killAll());
        HudButton clearAll = button("Clear all", () -> this.dev.clearAll());
        HudButton save = button("Save", () -> this.onSaveGame.run());
        HudButton load = button("Load", () -> this.onLoadGame.run());
        HudButton go = button("Go", this::jump);
        HudButton setHealth = button("Set", this::setEnemyHealth);
        this.section(1, "Level", row(skip, gap(), label("Wave"), this.jumpTo, go, gap(),
                killAll, clearAll, gap(), label("Health %"), this.enemyHealth, setHealth,
                gap(), save, load, gap(), restart));

        this.submitOnEnter(this.jumpTo, go, this::jump);
        this.submitOnEnter(this.enemyHealth, setHealth, this::setEnemyHealth);
        this.bind("Level", alt(KeyEvent.VK_N), "skip wave", skip);
        this.bind("Level", altShift(KeyEvent.VK_R), "restart level", restart);
        this.bind("Level", alt(KeyEvent.VK_J), "jump to wave", this.jumpTo);
        this.bind("Level", alt(KeyEvent.VK_K), "kill all", killAll);
        this.bind("Level", altShift(KeyEvent.VK_K), "clear all", clearAll);
        this.bind("Level", alt(KeyEvent.VK_E), "enemy health %", this.enemyHealth);
        this.bind("Level", alt(KeyEvent.VK_V), "save the game between waves", save);
        this.bind("Level", alt(KeyEvent.VK_O), "load the saved game", load);
    }

    private void addSpeedSection() {
        HudButton step = button("Step", () -> this.onStep.run());
        HudButton slowerByFive = button("-5", () -> this.onNudgeSpeed.accept(-5));
        HudButton slower = button("-1", () -> this.onNudgeSpeed.accept(-1));
        HudButton faster = button("+1", () -> this.onNudgeSpeed.accept(1));
        HudButton fasterByFive = button("+5", () -> this.onNudgeSpeed.accept(5));
        // Sized for the widest rate, so the buttons after it stay put as the digits change.
        this.speed.setText("0000 ticks/s");
        this.speed.setPreferredSize(this.speed.getPreferredSize());
        this.speed.setHorizontalAlignment(SwingConstants.CENTER);
        this.section(2, "Speed", row(step, gap(), slowerByFive, slower, this.speed, faster, fasterByFive));

        this.bind("Speed", alt(KeyEvent.VK_T), "step one tick", step);
        this.bind("Speed", altShift(KeyEvent.VK_COMMA), "5 ticks/s slower", slowerByFive);
        this.bind("Speed", alt(KeyEvent.VK_COMMA), "1 tick/s slower", slower);
        this.bind("Speed", alt(KeyEvent.VK_PERIOD), "1 tick/s faster", faster);
        this.bind("Speed", altShift(KeyEvent.VK_PERIOD), "5 ticks/s faster", fasterByFive);
    }

    private void addSpawnSection() {
        this.problem.setForeground(PROBLEM);
        this.previewArea.setOpaque(false);
        this.previewArea.add(this.preview, CARD_PREVIEW);
        this.previewArea.add(this.problem, CARD_PROBLEM);
        this.previewArea.setPreferredSize(new Dimension(PREVIEW_WIDTH, PREVIEW_HEIGHT));
        widthFollowsPanel(this.problem);
        JPanel spawnRow = new JPanel(new GridBagLayout());
        spawnRow.setOpaque(false);
        HudButton snapshot = button("Snapshot", () -> {
            this.dev.snapshotObserved();
            this.showMessage("Writing a snapshot of every observed enemy");
        });
        HudButton spawn = button("Spawn", this::spawn);
        spawnRow.add(row(this.script, this.rankChoice.component(), this.pathChoice.component(), this.observeSpawns,
                spawn, snapshot));
        GridBagConstraints previewCell = new GridBagConstraints();
        previewCell.weightx = 1.0;
        previewCell.fill = GridBagConstraints.HORIZONTAL;
        previewCell.insets = new Insets(0, CONTROL_GAP - 4, 0, 0);
        spawnRow.add(this.previewArea, previewCell);
        this.section(3, "Spawn", spawnRow);

        this.submitOnEnter(this.script, spawn, this::spawn);
        this.bind("Spawn", alt(KeyEvent.VK_S), "wave script", this.script);
        this.bind("Spawn", alt(KeyEvent.VK_R), "choose the rank", this.rankChoice);
        this.bind("Spawn", alt(KeyEvent.VK_P), "choose the path", this.pathChoice);
        this.bind("Spawn", altShift(KeyEvent.VK_S), "observe what it spawns", this.observeSpawns);
        this.bind("Spawn", altShift(KeyEvent.VK_M), "snapshot every observed enemy", snapshot);
    }

    private void addSelectedSection() {
        for (JLabel name : List.of(this.towerSelected, this.enemySelected)) {
            name.setPreferredSize(new Dimension(SELECTED_NAME_WIDTH, name.getFontMetrics(Hud.LABEL_FONT).getHeight()));
        }
        HudButton grant = button("Grant", this::grantXp);
        HudButton reset = button("Reset", () -> this.onResetTower.run());
        HudButton applyBuff = button("Apply", this::applyBuff);
        HudButton applyEffect = button("Apply", this::applyEffect);
        HudButton clearEffects = button("Clear", () -> this.showMessage(this.dev.clearEnemyEffects()));
        HudButton kill = button("Kill", () -> this.showMessage(this.dev.killSelectedEnemy()));
        HudButton heal = button("Heal", () -> this.showMessage(this.dev.healSelectedEnemy()));
        HudButton remove = button("Remove", () -> this.showMessage(this.dev.removeSelectedEnemy()));
        this.selectionArea.setOpaque(false);
        this.selectionArea.add(row(label("Select a tower or an enemy on the board first.")), CARD_NOTHING);
        this.selectionArea.add(row(this.towerSelected, gap(), label("XP"), this.xp, grant, gap(),
                this.buffChoice.component(), this.buffFields.component(), applyBuff, gap(), reset), CARD_TOWER);
        this.selectionArea.add(row(this.enemySelected, gap(), this.effectChoice.component(),
                this.effectFields.component(), applyEffect, clearEffects, gap(), kill, heal, remove, gap(),
                this.observeSelected), CARD_ENEMY);
        this.selectionCards.show(this.selectionArea, CARD_NOTHING);
        this.section(4, "Selected", this.selectionArea);

        this.submitOnEnter(this.xp, grant, this::grantXp);
        this.effectFields.textFields().forEach(field -> this.submitOnEnter(field, applyEffect, this::applyEffect));
        this.buffFields.textFields().forEach(field -> this.submitOnEnter(field, applyBuff, this::applyBuff));
        this.bind("Tower", alt(KeyEvent.VK_X), "XP to grant", this.xp);
        this.bind("Tower", altShift(KeyEvent.VK_X), "reset", reset);
        this.bind("Tower", alt(KeyEvent.VK_Y), "choose the buff or debuff", this.buffChoice);
        this.bind("Tower", altShift(KeyEvent.VK_Y), "grant the buff or debuff", applyBuff);
        this.bind("Enemy", alt(KeyEvent.VK_F), "choose the effect", this.effectChoice);
        this.bind("Enemy", altShift(KeyEvent.VK_F), "apply the effect", applyEffect);
        this.bind("Enemy", alt(KeyEvent.VK_D), "clear its effects", clearEffects);
        this.bind("Enemy", alt(KeyEvent.VK_Q), "kill", kill);
        this.bind("Enemy", alt(KeyEvent.VK_W), "heal to full", heal);
        this.bind("Enemy", altShift(KeyEvent.VK_Q), "remove", remove);
        this.bind("Enemy", alt(KeyEvent.VK_M), "observe it", this.observeSelected);
    }

    private void addBoardSection() {
        widthFollowsPanel(this.status);
        this.pointerCell.setForeground(MUTED);
        this.clickedCell.setForeground(MUTED);
        this.clearPointerCell();
        this.clickedCell.setText("Clicked  -");
        HudButton help = button("? Help", () -> this.onInfoText.accept(this.helpText()));
        this.status.setForeground(Hud.FOREGROUND);
        JPanel boardRow = new JPanel(new GridBagLayout());
        boardRow.setOpaque(false);
        boardRow.add(row(this.cellGridToggle, this.pointerCell, this.clickedCell));
        GridBagConstraints statusCell = new GridBagConstraints();
        statusCell.weightx = 1.0;
        statusCell.fill = GridBagConstraints.HORIZONTAL;
        statusCell.insets = new Insets(0, CONTROL_GAP, 0, CONTROL_GAP);
        boardRow.add(this.status, statusCell);
        boardRow.add(help, new GridBagConstraints());
        this.section(5, "Board", boardRow);

        this.bind("Board", alt(KeyEvent.VK_G), "cell grid", this.cellGridToggle);
        this.bind("Board", alt(KeyEvent.VK_H), "this help", help);
    }

    private void refreshPreview() {
        if (this.dev == null) {
            return;
        }
        DevControls.WaveScriptCheck check = this.dev.checkWaveScript(this.script.getText(), this.rankChoice.chosen(), this.pathChoice.chosen());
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
                path -> "Path " + (path + 1), path -> "", this::pathLook);
    }

    /** A path shows the chevron its markers run with, in its colour. */
    private RowLook pathLook(int path) {
        Color color = this.pathColor(path);
        return new RowLook(new PaintedIcon(GLYPH_ICON, GLYPH_ICON,
                g2 -> this.glyphRenderer.paintPathGlyph(g2, color, PATH_CHEVRON_SIZE)), color, color);
    }

    private void spawnChoiceClosed() {
        this.refreshPreview();
        this.onReleaseFocus.run();
    }

    private Color pathColor(int path) {
        if (this.world == null || path >= this.world.level().pathCount()) {
            return Hud.FOREGROUND;
        }
        return Hud.colorOf(this.world.level().paths().get(path).color());
    }

    /**
     * Enter runs {@code action}, as pressing {@code button} does; once it applies, the keys go back to the board, so
     * a typed command reads like a shortcut. A field whose text didn't apply keeps the focus. While the field has the
     * focus, {@code button} shows the Enter chip.
     */
    private void submitOnEnter(HudTextField field, HudButton button, BooleanSupplier action) {
        field.addActionListener(evt -> {
            if (action.getAsBoolean()) {
                this.onReleaseFocus.run();
            }
        });
        if (!this.submitButtons.contains(button)) {
            this.submitButtons.add(button);
            button.setBorder(HudControls.paddingForChip(button, GameKey.CONFIRM.chip()));
        }
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent evt) {
                PanelDev.this.enterTarget = Optional.of(button);
                PanelDev.this.refreshChips();
            }

            @Override
            public void focusLost(FocusEvent evt) {
                PanelDev.this.enterTarget = Optional.empty();
                PanelDev.this.refreshChips();
            }
        });
    }

    private boolean setCredits() {
        OptionalInt amount = this.parsed(this.credits);
        amount.ifPresent(credits -> {
            this.dev.setCredits(credits);
            this.showMessage("Credits set to " + credits);
        });
        return amount.isPresent();
    }

    private boolean setLives() {
        OptionalInt amount = this.parsed(this.lives);
        amount.ifPresent(count -> {
            this.dev.setLives(count);
            this.showMessage("Lives set to " + count);
        });
        return amount.isPresent();
    }

    private boolean setEnemyHealth() {
        OptionalInt percent = this.parsed(this.enemyHealth);
        percent.ifPresent(value -> this.showMessage(this.dev.setEnemyHealthPercent(value)));
        return percent.isPresent();
    }

    /** A script with a problem puts the whole problem in the info pane, where it wraps. */
    private boolean spawn() {
        DevControls.WaveScriptCheck check = this.dev.checkWaveScript(this.script.getText(), this.rankChoice.chosen(), this.pathChoice.chosen());
        if (check.wave().isEmpty()) {
            this.onInfoText.accept("Wave script problem\n\n" + check.problem());
            this.showMessage("Nothing spawned: the problem is in Info");
            return false;
        }
        this.showMessage(this.dev.spawnWave(this.script.getText(), this.rankChoice.chosen(), this.pathChoice.chosen()));
        return true;
    }

    private boolean jump() {
        OptionalInt wave = this.parsed(this.jumpTo);
        wave.ifPresent(this.onJumpToWave::accept);
        return wave.isPresent();
    }

    private boolean grantXp() {
        OptionalInt amount = this.parsed(this.xp);
        amount.ifPresent(granted -> this.showMessage(this.dev.grantXpToSelected(granted)));
        return amount.isPresent();
    }

    private boolean applyEffect() {
        Optional<List<Float>> values = this.effectFields.values(this::showMessage);
        values.ifPresent(typed -> this.showMessage(this.dev.applyEffectToEnemy(this.effectChoice.chosen(), typed)));
        return values.isPresent();
    }

    private boolean applyBuff() {
        Optional<List<Float>> values = this.buffFields.values(this::showMessage);
        values.ifPresent(typed -> this.showMessage(this.dev.grantToSelectedTower(this.buffChoice.chosen(), typed)));
        return values.isPresent();
    }

    /** The chosen item's own fields take the slots, and the keys go back to the board. */
    private <T> void choiceClosed(DevFieldSlots<T> slots, ChoiceButton<T> choice) {
        slots.show(choice.chosen());
        this.onReleaseFocus.run();
    }

    private OptionalInt parsed(HudTextField field) {
        try {
            return OptionalInt.of(Integer.parseInt(field.getText().trim()));
        } catch (NumberFormatException e) {
            this.showMessage("Not a number: " + field.getText());
            return OptionalInt.empty();
        }
    }

    /** A shortcut that presses {@code control}; its chip shows on it. */
    private void bind(String group, KeyStroke stroke, String name, HudButton control) {
        this.shortcuts.add(new Shortcut(group, stroke, name, new ShortcutTarget(control::doClick,
                label -> control.setFace(control.face().withOverlayChip(label)))));
    }

    private void bind(String group, KeyStroke stroke, String name, HudToggleButton control) {
        this.shortcuts.add(new Shortcut(group, stroke, name, new ShortcutTarget(control::doClick,
                label -> control.setFace(control.face().withOverlayChip(label)))));
    }

    /** A shortcut that opens or closes {@code choice}'s list; its chip shows on the choice's button. */
    private void bind(String group, KeyStroke stroke, String name, ChoiceButton<?> choice) {
        this.shortcuts.add(new Shortcut(group, stroke, name, new ShortcutTarget(choice::toggle, choice::showChip)));
    }

    /** A shortcut that gives {@code field} the focus with its text selected; its chip shows on the field. */
    private void bind(String group, KeyStroke stroke, String name, HudTextField field) {
        this.shortcuts.add(new Shortcut(group, stroke, name, new ShortcutTarget(() -> {
            field.requestFocusInWindow();
            field.selectAll();
        }, field::showChip)));
    }

    /** A stroke as its chip shows it: the key, after ⇧ when Shift is part of it. */
    static String chipLabel(KeyStroke stroke) {
        boolean shift = (stroke.getModifiers() & InputEvent.SHIFT_DOWN_MASK) != 0;
        String key = switch (stroke.getKeyCode()) {
            case KeyEvent.VK_COMMA -> ",";
            case KeyEvent.VK_PERIOD -> ".";
            default -> KeyEvent.getKeyText(stroke.getKeyCode());
        };
        return (shift ? "⇧" : "") + key;
    }

    private static String sideLabel(Side side) {
        return side.name().toLowerCase(Locale.ROOT);
    }

    private static Palette sideFrame(TowerTerm term) {
        return switch (term.side()) {
            case BUFF -> Palette.TERM_FRAME_TOWER_BUFF;
            case DEBUFF -> Palette.TERM_FRAME_TOWER_DEBUFF;
        };
    }

    private void releaseFocusOnEscape(HudTextField field) {
        field.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "releaseFocus");
        field.getActionMap().put("releaseFocus", new AbstractAction() {
            @Serial
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent evt) {
                PanelDev.this.onReleaseFocus.run();
            }
        });
    }

    /**
     * A long text ends in an ellipsis instead of widening the panel, which would push the window
     * past what the board's layout can fit.
     */
    private static void widthFollowsPanel(JLabel label) {
        label.setPreferredSize(new Dimension(1, label.getPreferredSize().height));
    }

    private static KeyStroke alt(int keyCode) {
        return KeyStroke.getKeyStroke(keyCode, InputEvent.ALT_DOWN_MASK);
    }

    private static KeyStroke altShift(int keyCode) {
        return KeyStroke.getKeyStroke(keyCode, InputEvent.ALT_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
    }

    private static String keyName(KeyStroke stroke) {
        boolean shift = (stroke.getModifiers() & InputEvent.SHIFT_DOWN_MASK) != 0;
        return "alt+" + (shift ? "shift+" : "") + KeyEvent.getKeyText(stroke.getKeyCode()).toLowerCase(Locale.ROOT);
    }

    /** One row of the panel: a muted caption naming the section, then its controls. */
    private void section(int y, String caption, JComponent content) {
        JLabel title = label(caption);
        title.setForeground(MUTED);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(y == 0 ? 0 : ROW_GAP, 2, 0, CONTROL_GAP - 4);
        add(title, c);
        c = new GridBagConstraints();
        c.gridx = 1;
        c.gridy = y;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(y == 0 ? 0 : ROW_GAP, 0, 0, 0);
        add(content, c);
    }

    private static JPanel row(Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 1));
        row.setOpaque(false);
        for (Component component : components) {
            row.add(component);
        }
        return row;
    }

    /** Extra room in a row between controls that do unrelated things. */
    private static Component gap() {
        JPanel gap = new JPanel();
        gap.setOpaque(false);
        gap.setPreferredSize(new Dimension(CONTROL_GAP, 1));
        return gap;
    }

    private static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Hud.LABEL_FONT);
        label.setForeground(Hud.FOREGROUND);
        return label;
    }

    private static HudButton button(String text, Runnable action) {
        HudButton button = new HudButton(text);
        button.addActionListener(evt -> action.run());
        return button;
    }

    private static HudToggleButton toggle(String text) {
        HudToggleButton toggle = new HudToggleButton();
        toggle.setText(text);
        return toggle;
    }

    /** A key and the control it presses. */
    private record Shortcut(String group, KeyStroke stroke, String name, ShortcutTarget target) {
    }

    /** What a shortcut presses, and how it shows a chip on that control, or takes it away given "". */
    private record ShortcutTarget(Runnable press, Consumer<String> chip) {
    }
}
