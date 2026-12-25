package td.tower;

import td.path.Vec2;
import td.term.Term;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;
import td.tower.spell.AimShape;
import td.tower.spell.CooldownLeft;
import td.tower.spell.SpellOffer;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The cooldowns of the spells the player casts through a tower: they run by themselves while there are enemies to cast
 * on, the tower's own work shortens them, and a cast starts its own over. They live with the mechanics that bring them,
 * so they start over when those are renewed. The last spell the player cast is remembered past a wave's end, for the
 * presentation alone.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class SpellCooldowns {

    private final Supplier<OwnedMechanics<? extends Mechanic>> mechanics;
    private final IntSupplier now;
    private final BooleanSupplier running;
    private final BooleanSupplier waived;
    private volatile Optional<CastMark> lastPlayerCast = Optional.empty();
    private boolean roundOpens;

    /**
     * @param running whether time counts now: there are enemies to cast on and the level is not over
     * @param waived  whether a playtest has every cooldown over as soon as it stands
     */
    SpellCooldowns(Supplier<OwnedMechanics<? extends Mechanic>> mechanics, IntSupplier now, BooleanSupplier running,
                   BooleanSupplier waived) {
        this.mechanics = mechanics;
        this.now = now;
        this.running = running;
        this.waived = waived;
    }

    /** Each tick, whatever the tower does: a cooldown that starts now is {@code cutSeconds} shorter. */
    void run(float cutSeconds) {
        int cut = Cooldown.ticksOf(cutSeconds);
        int gameTime = this.now.getAsInt();
        boolean runs = this.running.getAsBoolean();
        this.roundOpens |= !runs;
        if (this.roundOpens) {
            this.each(SpellCooldown::openRound);
        }
        this.roundOpens = !runs;
        if (this.waived.getAsBoolean()) {
            this.each(cooldown -> cooldown.end(gameTime));
        } else if (runs) {
            this.each(cooldown -> cooldown.run(cut, gameTime));
        } else {
            this.each(cooldown -> cooldown.stand(cut));
        }
    }

    /** The wave is over: the next may be sent before a tick passes on which no cooldown runs. */
    void endWave() {
        this.roundOpens = true;
    }

    /** The tower's work takes {@code seconds} off every cooldown that runs. */
    public void shorten(float seconds) {
        if (this.running.getAsBoolean()) {
            int ticks = Cooldown.ticksOf(seconds);
            int gameTime = this.now.getAsInt();
            this.each(cooldown -> cooldown.shorten(ticks, gameTime));
        }
    }

    /** Ends every cooldown, as if its time had passed. */
    void endAll() {
        int gameTime = this.now.getAsInt();
        this.each(cooldown -> cooldown.end(gameTime));
    }

    /** The cooldown of the spell the player casts through the tower, the first bought; empty while it owns none. */
    public Optional<SpellCooldown> first() {
        List<? extends Mechanic> owned = this.mechanics.get().all();
        for (int i = 0; i < owned.size(); i++) {
            Optional<SpellCooldown> held = owned.get(i).cooldown();
            if (held.isPresent()) {
                return held;
            }
        }
        return Optional.empty();
    }

    private void each(Consumer<SpellCooldown> then) {
        List<? extends Mechanic> owned = this.mechanics.get().all();
        for (int i = 0; i < owned.size(); i++) {
            owned.get(i).cooldown().ifPresent(then);
        }
    }

    /**
     * Starts {@code spent} over for the spell the player cast, and remembers the cast; call it only for a cast that
     * took. No caster can start one over past it: Checkstyle keeps that to this class.
     *
     * @param at where the board first shows the cast, which need not be where it was aimed: the tower, for what leaves
     *           from it or has no aim
     */
    public void startOver(SpellCooldown spent, Vec2 at) {
        spent.castTook();
        this.lastPlayerCast = Optional.of(new CastMark(spent.state().term(), at, this.now.getAsInt()));
    }

    /** The last spell the player cast through the tower, while a moment is kept at {@code gameTime}. */
    Optional<CastMark> lastPlayerCast(int gameTime) {
        return this.lastPlayerCast.filter(cast -> !MomentMemory.forgets(cast.tick(), gameTime));
    }

    /**
     * What a tower offers of {@code spell}, aimed as {@code shape}: {@code ready} is the caster's own word, since a spell
     * whose cooldown is over may still wait for its last cast. {@code held} is empty when the node was sold meanwhile.
     */
    public static SpellOffer offer(Term spell, AimShape shape, boolean ready, Optional<SpellCooldown> held) {
        return new SpellOffer(spell, shape, ready, held.map(SpellCooldown::readySince).orElse(0),
                held.map(SpellCooldown::state).map(state -> new CooldownLeft(state.totalTicks(), state.remainingTicks()))
                        .orElse(CooldownLeft.none()));
    }
}
