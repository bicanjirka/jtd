package td.ui.hud;

import td.dev.DevControls;
import td.dev.RoundCheck;
import td.dev.WaveSheet.Note;
import td.ui.control.HudTextArea;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.wave.WaveScript.Fault;
import td.wave.WaveScriptSuggestions.Result;
import td.world.GameWorld;
import td.world.PathRuntime;

import javax.swing.JPanel;

import java.io.Serial;
import java.util.List;
import java.util.Optional;

/**
 * One lane of a round: its enemies as pictures over its script, in a field that wraps and completes words. What is wrong
 * with the script takes the pictures' place and is underlined in it. A word is not wrong while it is being typed.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LaneEditor extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int GAP = 2;

    private final PathWaveRow pictures = new PathWaveRow();
    private final NoteLines problem = new NoteLines(true);
    private final HudTextArea script = new HudTextArea();
    private final TypedField typed;
    private final FieldCompleter completer;

    private transient Optional<DevControls> dev = Optional.empty();
    private transient RoundCheck.Lane check = new RoundCheck.Lane(Optional.empty(), Optional.empty());
    /** Whether the player is done with the script for now, so what is wrong with it is said wherever it is. */
    private boolean done = true;

    LaneEditor(TypedField.Acts acts, CandidateLooks looks) {
        super(null);
        this.setBackground(Hud.BACKGROUND);
        this.typed = new TypedField(this.script, acts);
        // After the edit's keys, which it takes first. A script filled in with nobody at it needs no suggestions.
        this.completer = new FieldCompleter(this.script, (text, caret) -> this.dev.filter(_ -> this.script.isFocusOwner())
                .map(controls -> controls.suggestWaveScript(text, caret)).orElseGet(Result::none), looks);
        this.script.addCaretListener(_ -> this.showFault());
        this.add(this.pictures);
        this.add(this.problem);
        this.add(this.script);
        this.showFault();
    }

    void setGameWorld(GameWorld world, DevControls controls) {
        this.pictures.setGameWorld(world);
        this.dev = Optional.of(controls);
    }

    void setTooltips(TooltipLayer tooltips) {
        this.pictures.setTooltips(tooltips);
        this.completer.setTooltips(tooltips);
        this.problem.setTooltips(tooltips);
    }

    String text() {
        return this.script.getText();
    }

    void fill(String text) {
        this.typed.fill(text);
    }

    /**
     * @param of     what the script comes to
     * @param lanes  the lanes of its round
     * @param isDone whether the player is done with it for now
     */
    void show(RoundCheck.Lane of, List<PathRuntime> lanes, boolean isDone) {
        this.check = of;
        this.done = isDone;
        of.wave().ifPresent(wave -> this.pictures.setWave(wave, lanes));
        this.showFault();
    }

    /** A field that takes no input can't have the focus either. */
    void setLocked(boolean locked) {
        this.script.setEnabled(!locked);
    }

    private void showFault() {
        Optional<Fault> told = this.check.fault().filter(fault -> !this.isBeingTyped(fault));
        told.ifPresentOrElse(fault -> {
            this.problem.show(Note.problem(fault.problem(), fault.whole()));
            this.script.markProblem(fault.start(), fault.end());
        }, this.script::clearProblem);
        this.problem.setVisible(told.isPresent());
        this.pictures.setVisible(told.isEmpty());
    }

    /** The word at the caret is not finished, and neither is a script that ends too early while it is typed. */
    private boolean isBeingTyped(Fault fault) {
        int caret = this.script.getCaretPosition();
        return !this.done && this.script.isFocusOwner()
                && (fault.start() == fault.end() || (caret >= fault.start() && caret <= fault.end()));
    }

    int heightAt(int width) {
        return PanelEnemy.HEIGHT + GAP + this.script.heightAt(width);
    }

    @Override
    public void doLayout() {
        int width = this.getWidth();
        this.pictures.setBounds(0, 0, width, PanelEnemy.HEIGHT);
        this.problem.setBounds(0, PanelEnemy.HEIGHT - NoteLines.HEIGHT, width, NoteLines.HEIGHT);
        this.script.setBounds(0, PanelEnemy.HEIGHT + GAP, width, this.script.heightAt(width));
    }
}
