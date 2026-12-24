package td;

import td.path.Vec2;
import td.spell.CastRequest;
import td.spell.PlayerSpells;
import td.spell.SpellBar;
import td.spell.SpellSource;
import td.util.ThreadConfined;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * The player's hand on the spells: the keys, the tiles and the board's pointer go through the aiming machine, its
 * casts go to the book as requests, and the aim in hand is published for the frame. The bar it reads is the one the
 * game loop last published.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class SpellInput {

    /** The spell keys' digits: the digit row's and the numpad's, which the key events already join. */
    private static final int FIRST_KEY = 1;
    private static final int LAST_KEY = 9;

    private final PlayerSpells spells;
    private final Consumer<SpellSource> flash;
    private final Runnable endPlacing;
    private final LongSupplier clock;
    /** The spell keys down now, so a press the system repeats while one is held is told from a new one. */
    private final boolean[] down = new boolean[LAST_KEY + 1];

    private SpellAimMachine machine = SpellAimMachine.idle();
    // The aim in hand as the frame build reads it, replaced whole on every change.
    private volatile Optional<CastRequest> shown = Optional.empty();

    /**
     * @param flash      flashes a spell's tile, for a press it could not take
     * @param endPlacing ends the placing of a tower, which a spell in hand takes over
     * @param clock      the wall clock in milliseconds, for telling a tap from a hold
     */
    SpellInput(PlayerSpells spells, Consumer<SpellSource> flash, Runnable endPlacing, LongSupplier clock) {
        this.spells = spells;
        this.flash = flash;
        this.endPlacing = endPlacing;
        this.clock = clock;
    }

    /** Any thread: the cast the aim in hand would ask for now, which the frame shows; none while no spell is in hand. */
    Optional<CastRequest> shown() {
        return this.shown;
    }

    boolean aiming() {
        return this.machine.aiming();
    }

    /** Spell key {@code digit} went down; a press the system repeats while it is held is not a press. */
    void keyDown(int digit) {
        if (digit < FIRST_KEY || digit > LAST_KEY || this.down[digit]) {
            return;
        }
        this.down[digit] = true;
        this.sourceOf(digit).ifPresent(source -> this.take(this.machine.keyDown(source, this.spells.bar(),
                this.clock.getAsLong())));
    }

    /** Spell key {@code digit} came up. */
    void keyUp(int digit) {
        if (digit < FIRST_KEY || digit > LAST_KEY) {
            return;
        }
        this.down[digit] = false;
        this.sourceOf(digit).ifPresent(source -> this.take(this.machine.keyUp(source, this.spells.bar(),
                this.clock.getAsLong())));
    }

    /** A spell's tile was clicked. */
    void button(SpellSource source) {
        this.take(this.machine.button(source, this.spells.bar()));
    }

    /** The pointer moved over the board. */
    void moved(int boardX, int boardY) {
        this.settle(this.machine.moved(new Vec2(boardX, boardY)));
    }

    /** The pointer left the board. */
    void left() {
        this.settle(this.machine.left());
    }

    /** The board was pressed; whether the press is the spell's, which then is no click of the board's own. */
    boolean pressed(int boardX, int boardY) {
        boolean taken = this.machine.aiming();
        this.settle(this.machine.pressed(new Vec2(boardX, boardY)));
        return taken;
    }

    /** The board was let go. */
    void released(int boardX, int boardY) {
        this.take(this.machine.released(new Vec2(boardX, boardY), this.spells.lastAimLands()));
    }

    /** Puts the spell in hand down; whether there was one. */
    boolean cancel() {
        boolean was = this.machine.aiming();
        this.settle(this.machine.cancelled());
        return was;
    }

    /** The board's keys go elsewhere: none is down any more, and the spell in hand is put down. */
    void focusLost() {
        Arrays.fill(this.down, false);
        this.cancel();
    }

    private Optional<SpellSource> sourceOf(int digit) {
        char key = (char) ('0' + digit);
        return this.spells.bar().slots().stream().map(SpellBar.Slot::source).filter(source -> source.key() == key)
                .findFirst();
    }

    private void take(SpellAimMachine.Step step) {
        this.settle(step.next());
        step.cast().ifPresent(this.spells::request);
        step.flash().ifPresent(this.flash);
        if (step.endsPlacing()) {
            this.endPlacing.run();
        }
    }

    private void settle(SpellAimMachine next) {
        this.machine = next;
        Optional<CastRequest> now = next.shown();
        if (!now.equals(this.shown)) {
            this.shown = now;
        }
    }
}
