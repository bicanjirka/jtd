package td;

import td.path.Vec2;
import td.spell.AimInput;
import td.spell.CastRequest;
import td.spell.SpellBar;
import td.spell.SpellSource;
import td.tower.spell.AimShape;

import java.util.Optional;
import java.util.function.Function;

/**
 * How the player aims a spell, as a value: a key held shows the aim and casts where the pointer is as it is let go; a
 * key tapped casts on the selection where the spell takes one unit and one is selected, and else leaves the aim up for
 * a click on the board, as a click on the spell's tile does. Every event that needs the time carries it; the machine
 * keeps no clock and touches no window.
 *
 * @param cursor where the pointer is on the board, in board pixels; empty while it is off it
 */
record SpellAimMachine(Aim aim, Optional<Vec2> cursor) {

    /** The longest press that is a tap. */
    static final long TAP_MILLIS = 200;

    private static final SpellAimMachine IDLE = new SpellAimMachine(new Aim.Idle(), Optional.empty());

    static SpellAimMachine idle() {
        return IDLE;
    }

    /** A spell in hand: whose, how it is aimed, and how often the player passed to the next ready tower. */
    record InHand(SpellSource source, AimShape shape, int skip) {

        InHand passed() {
            return new InHand(this.source, this.shape, this.skip + 1);
        }

        boolean is(SpellSource other) {
            return this.source.equals(other);
        }
    }

    /** What the player is doing with a spell. */
    sealed interface Aim {

        /** No spell in hand. */
        record Idle() implements Aim {
        }

        /** A spell's key is down since {@code since}; {@code start} is where the pointer was then, a free line's start. */
        record Held(InHand spell, long since, Optional<Vec2> start) implements Aim {
        }

        /** A spell waits for a click on the board; {@code start} is where the press under way began. */
        record Latched(InHand spell, Optional<Vec2> start) implements Aim {
        }
    }

    /**
     * What an event did: the machine after it, the cast it asks for, the spell whose tile flashes, and whether it ends
     * the placing of a tower.
     */
    record Step(SpellAimMachine next, Optional<CastRequest> cast, Optional<SpellSource> flash, boolean endsPlacing) {

        static Step to(SpellAimMachine next) {
            return new Step(next, Optional.empty(), Optional.empty(), false);
        }

        Step casting(CastRequest request) {
            return new Step(this.next, Optional.of(request), this.flash, this.endsPlacing);
        }

        Step flashing(SpellSource source) {
            return new Step(this.next, this.cast, Optional.of(source), this.endsPlacing);
        }

        Step endingPlacing() {
            return new Step(this.next, this.cast, this.flash, true);
        }
    }

    /** Whether a spell is in hand. */
    boolean aiming() {
        return this.inHand().isPresent();
    }

    /** The spell in hand, if one is. */
    private Optional<InHand> inHand() {
        return switch (this.aim) {
            case Aim.Idle _ -> Optional.empty();
            case Aim.Held held -> Optional.of(held.spell());
            case Aim.Latched latched -> Optional.of(latched.spell());
        };
    }

    /** The cast the aim in hand would ask for now, which the frame shows; none while no spell is in hand. */
    Optional<CastRequest> shown() {
        return switch (this.aim) {
            case Aim.Idle _ -> Optional.empty();
            case Aim.Held held -> Optional.of(this.requestAt(held.spell(), held.start()));
            case Aim.Latched latched -> Optional.of(this.clickOf(latched));
        };
    }

    /**
     * The cast a click on the board asks for: where its press was, however far the pointer went since, or along the free
     * line drawn from there; before a press, at the pointer.
     */
    private CastRequest clickOf(Aim.Latched latched) {
        InHand spell = latched.spell();
        SpellAimMachine aimed = latched.start().filter(_ -> spell.shape() != AimShape.LINE_FREE).map(this::moved)
                .orElse(this);
        return aimed.requestAt(spell, latched.start());
    }

    /** {@code spell} cast at the pointer: along a free line from {@code start} to it, or at the point it is at. */
    private CastRequest requestAt(InHand spell, Optional<Vec2> start) {
        AimInput input = this.cursor.<AimInput>map(at -> spell.shape() == AimShape.LINE_FREE
                ? new AimInput.Drawn(start.orElse(at), at) : new AimInput.AtPoint(at)).orElse(new AimInput.None());
        return new CastRequest(spell.source(), spell.skip(), input);
    }

    /**
     * A spell's key goes down: a spell that isn't ready only flashes; a spell that takes no aim casts; the key of the
     * spell already waiting for a click passes it to the next ready tower; any other spell is taken in hand. A press the
     * system repeats while the key is held changes nothing.
     */
    Step keyDown(SpellSource source, SpellBar bar, long now) {
        return switch (this.aim) {
            case Aim.Held held when held.spell().is(source) -> Step.to(this);
            case Aim.Latched latched when latched.spell().is(source) && readyIn(bar, source).isPresent() ->
                    Step.to(this.with(new Aim.Latched(latched.spell().passed(), latched.start())));
            case Aim.Idle _, Aim.Held _, Aim.Latched _ -> this.takeUp(source, bar,
                    spell -> new Aim.Held(spell, now, this.cursor));
        };
    }

    /** A spell's tile is clicked: as its key tapped, but it never casts on the selection. */
    Step button(SpellSource source, SpellBar bar) {
        return switch (this.aim) {
            case Aim.Latched latched when latched.spell().is(source) && readyIn(bar, source).isPresent() ->
                    Step.to(this.with(new Aim.Latched(latched.spell().passed(), latched.start())));
            case Aim.Idle _, Aim.Held _, Aim.Latched _ -> this.takeUp(source, bar,
                    spell -> new Aim.Latched(spell, Optional.empty()));
        };
    }

    /**
     * Takes {@code source}'s spell in hand as {@code taken} makes it, if it is ready: a spell that takes no aim
     * casts at once instead. One that isn't ready only flashes.
     */
    private Step takeUp(SpellSource source, SpellBar bar, Function<InHand, Aim> taken) {
        return readyIn(bar, source).map(offer -> {
            if (offer.shape() == AimShape.GLOBAL) {
                return Step.to(this.with(new Aim.Idle())).casting(new CastRequest(source, 0, new AimInput.None()))
                        .endingPlacing();
            }
            return Step.to(this.with(taken.apply(new InHand(source, offer.shape(), 0)))).endingPlacing();
        }).orElseGet(() -> Step.to(this).flashing(source));
    }

    /**
     * A spell's key comes up. A tap casts on the selection where it can, and else leaves the spell waiting for a click; a
     * longer hold casts where the pointer is.
     */
    Step keyUp(SpellSource source, SpellBar bar, long now) {
        return switch (this.aim) {
            case Aim.Held held when held.spell().is(source) -> now - held.since() <= TAP_MILLIS
                    ? this.tapped(held, bar) : this.letGo(held);
            case Aim.Idle _, Aim.Held _, Aim.Latched _ -> Step.to(this);
        };
    }

    private Step tapped(Aim.Held held, SpellBar bar) {
        InHand spell = held.spell();
        boolean onSelection = spell.shape().takesOneUnit()
                && slotIn(bar, spell.source()).filter(SpellBar.Slot::castsOnSelection).isPresent();
        return onSelection
                ? Step.to(this.with(new Aim.Idle())).casting(new CastRequest(spell.source(), spell.skip(),
                        new AimInput.AtSelection()))
                : Step.to(this.with(new Aim.Latched(spell, Optional.empty())));
    }

    private Step letGo(Aim.Held held) {
        Step ended = Step.to(this.with(new Aim.Idle()));
        CastRequest cast = this.requestAt(held.spell(), held.start());
        return switch (cast.aim()) {
            case AimInput.None _ -> ended.flashing(cast.source());
            case AimInput.AtPoint _, AimInput.Drawn _, AimInput.AtSelection _ -> ended.casting(cast);
        };
    }

    /** The pointer moved to {@code at} on the board. */
    SpellAimMachine moved(Vec2 at) {
        return new SpellAimMachine(this.aim, Optional.of(at));
    }

    /** The pointer left the board: the spell stays in hand and aims at nothing. */
    SpellAimMachine left() {
        return new SpellAimMachine(this.aim, Optional.empty());
    }

    /** The board is pressed at {@code at}: a spell waiting for a click takes the press as where it aims. */
    SpellAimMachine pressed(Vec2 at) {
        SpellAimMachine moved = this.moved(at);
        return switch (this.aim) {
            case Aim.Latched latched -> moved.with(new Aim.Latched(latched.spell(), Optional.of(at)));
            case Aim.Idle _, Aim.Held _ -> moved;
        };
    }

    /**
     * The board is let go at {@code at}. A spell waiting for a click casts where the press was, or along the line drawn
     * from it; on a spot the last frame showed it cannot land on ({@code lands} false), its tile flashes and it goes on
     * waiting.
     */
    Step released(Vec2 at, boolean lands) {
        SpellAimMachine moved = this.moved(at);
        return switch (this.aim) {
            case Aim.Latched latched -> latched.start().map(_ -> lands
                    ? Step.to(moved.with(new Aim.Idle())).casting(moved.clickOf(latched))
                    : Step.to(moved.with(new Aim.Latched(latched.spell(), Optional.empty())))
                            .flashing(latched.spell().source())).orElseGet(() -> Step.to(moved));
            case Aim.Idle _, Aim.Held _ -> Step.to(moved);
        };
    }

    /** Esc, a secondary click, a tower's key, the window losing the focus, or the level going: the spell is put down. */
    SpellAimMachine cancelled() {
        return this.with(new Aim.Idle());
    }

    private SpellAimMachine with(Aim next) {
        return new SpellAimMachine(next, this.cursor);
    }

    private static Optional<SpellBar.Slot> slotIn(SpellBar bar, SpellSource source) {
        return bar.slots().stream().filter(slot -> slot.source().equals(source)).findFirst();
    }

    /** What {@code source}'s slot offers, if it is ready. */
    private static Optional<SpellBar.Offering> readyIn(SpellBar bar, SpellSource source) {
        return slotIn(bar, source).filter(slot -> slot.state() == SpellBar.State.READY)
                .flatMap(SpellBar.Slot::offering);
    }
}
