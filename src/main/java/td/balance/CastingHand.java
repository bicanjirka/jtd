package td.balance;

import td.spell.AutoCaster;
import td.tower.SpellHolder;
import td.util.RandomSource;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * A hand that casts the player's spells of some towers at each tower's own aim, up to some seconds after each is ready. No
 * player casts on the tick, and a caster that did would meet a round's crowds, or miss them, with every cast alike.
 */
final class CastingHand {

    private final List<SpellHolder> towers;
    private final int longestWaitTicks;
    private final RandomSource random;
    // Asked for by tower and never gone through, so its order plays no part.
    private final Map<SpellHolder, Integer> dueAt = new IdentityHashMap<>();

    CastingHand(List<? extends SpellHolder> towers, int longestWaitTicks, RandomSource random) {
        this.towers = List.copyOf(towers);
        this.longestWaitTicks = longestWaitTicks;
        this.random = random;
    }

    /** Casts what is due at {@code tick}; a cast that finds no aim is tried again on the next. */
    void afterTick(int tick) {
        for (SpellHolder tower : this.towers) {
            if (!tower.spellReady()) {
                this.dueAt.remove(tower);
            } else if (tick >= this.dueAt.computeIfAbsent(tower, _ -> tick + this.random.nextIndex(this.longestWaitTicks + 1))) {
                AutoCaster.castAtOwnAim(tower);
            }
        }
    }
}
