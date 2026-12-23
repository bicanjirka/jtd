package td.tower;

import td.path.Vec2;
import td.term.Term;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityState;
import td.tower.ability.AbilityUnits;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.OwnedMechanics;

import java.util.List;
import java.util.Optional;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The bars of the abilities a tower owns: they fill together from one currency, and only a cast that found its
 * target pays its cost. The bars live with the mechanics that bring them, so they start over when those are renewed,
 * but for the bars of abilities that keep them, which a save keeps too. The last spell the player cast is remembered
 * past a wave's end, for the presentation alone.
 */
public final class AbilityBars {

    private final Supplier<OwnedMechanics<? extends Mechanic>> mechanics;
    private final IntSupplier now;
    // A bar may earn on every tick: the charges are read again only when the mechanics change, and one value replaced
    // whole holds them with the list they were read from.
    private volatile Charges charges = new Charges(List.of(), List.of());
    private volatile Optional<CastMark> lastPlayerCast = Optional.empty();

    AbilityBars(Supplier<OwnedMechanics<? extends Mechanic>> mechanics, IntSupplier now) {
        this.mechanics = mechanics;
        this.now = now;
    }

    /**
     * Puts {@code earned} into every owned ability's bar at once: the abilities charge together from one currency, not
     * from a pool they share.
     */
    public void earn(AbilityUnits earned) {
        int gameTime = this.now.getAsInt();
        for (AbilityCharge charge : this.charges()) {
            charge.earn(earned, gameTime);
        }
    }

    /** The charge of every owned ability, in the order bought. */
    private List<AbilityCharge> charges() {
        List<? extends Mechanic> now = this.mechanics.get().all();
        Charges last = this.charges;
        if (last.mechanics() != now) {
            last = new Charges(now, now.stream().flatMap(mechanic -> mechanic.ability().stream()).toList());
            this.charges = last;
        }
        return last.charges();
    }

    /**
     * Casts every owned ability whose cost is in, in the order they were bought: {@code cast} tries one and says
     * whether it found a target and cast. Only a cast pays its cost; one with no target waits, full, for the next try.
     * An ability the player casts is never cast here.
     *
     * @param owned the tower's mechanics, read once for this action
     */
    public <M extends Mechanic> void castReady(List<M> owned, Predicate<M> cast) {
        for (M mechanic : owned) {
            mechanic.ability().filter(AbilityCharge::isReady).filter(charge -> !charge.ability().byPlayer())
                    .filter(_ -> cast.test(mechanic))
                    .ifPresent(AbilityCharge::payCast);
        }
    }

    /**
     * Pays with {@code charge} for the spell it charges, which the player cast, and remembers the cast; call it only for
     * a cast that happened. No caster can pay past it: Checkstyle keeps the charge's own payment to this class.
     *
     * @param at where the board first shows the cast, which need not be where it was aimed: the tower, for what leaves
     *           from it or has no aim
     */
    public void payForPlayerCast(AbilityCharge charge, Vec2 at) {
        this.payForPlayerCast(charge, charge.ability().term(), at);
    }

    /**
     * As {@link #payForPlayerCast(AbilityCharge, Vec2)}, for a charge that serves several spells.
     *
     * @param spell the one of them that was cast
     */
    public void payForPlayerCast(AbilityCharge charge, Term spell, Vec2 at) {
        charge.payCast();
        this.lastPlayerCast = Optional.of(new CastMark(spell, at, this.now.getAsInt()));
    }

    /** The last spell the player cast through the tower, while a moment is kept at {@code gameTime}. */
    Optional<CastMark> lastPlayerCast(int gameTime) {
        return this.lastPlayerCast.filter(cast -> !MomentMemory.forgets(cast.tick(), gameTime));
    }

    /** What each owned ability whose bar is kept holds now, in the order bought: what a save keeps of the bars. */
    List<AbilityUnits> kept() {
        return this.keptCharges().stream().map(charge -> charge.state().bar().fill()).toList();
    }

    /** Puts {@code saved}, what {@link #kept()} gave, back into the kept bars in the order bought; a bar past it stays. */
    void restoreKept(List<AbilityUnits> saved) {
        List<AbilityCharge> charges = this.keptCharges();
        for (int i = 0; i < Math.min(charges.size(), saved.size()); i++) {
            charges.get(i).restore(saved.get(i));
        }
    }

    private List<AbilityCharge> keptCharges() {
        return this.mechanics.get().all().stream()
                .flatMap(mechanic -> mechanic.ability().stream())
                .filter(charge -> charge.ability().kept())
                .toList();
    }

    /** Every owned ability, in the order bought, with its bar now. Game loop only. */
    List<AbilityState> states() {
        return this.mechanics.get().all().stream()
                .flatMap(mechanic -> mechanic.ability().stream())
                .map(AbilityCharge::state)
                .toList();
    }

    /** The charges {@code mechanics} bring, in their order. */
    private record Charges(List<? extends Mechanic> mechanics, List<AbilityCharge> charges) {
    }
}
