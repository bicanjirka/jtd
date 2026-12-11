package td.stat;

import td.damage.AttackOrigin;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Where enemies have frozen towers. An enemy lays a freeze once and it runs out by itself; a tower asks whether one
 * holds it. Neither side knows the other.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class TowerFreezes {

    /** How long past its end one is kept, which is longer than it shows as it thaws. */
    private static final int KEPT_TICKS = Math.round(10f * TickRate.TICKS_PER_SECOND);

    /** Asked about one tower at a time, never gone through. */
    private final Map<AttackOrigin, TowerFreeze> onTowers = new IdentityHashMap<>();
    private final List<TowerFreeze> around = new ArrayList<>();
    private final Blackouts blackouts = new Blackouts();

    /** Freezes the tower whose hits come from {@code tower}; of two on one tower, the one that lasts longer holds. */
    public void freeze(AttackOrigin tower, TowerFreeze freeze) {
        this.onTowers.merge(tower, freeze, TowerFreeze::longer);
    }

    /** Freezes every tower in {@code freeze}'s reach, one built there meanwhile included. */
    public void freezeAround(TowerFreeze freeze) {
        this.around.removeIf(old -> old.until() + KEPT_TICKS < freeze.from());
        this.around.add(freeze);
    }

    /** Whether the tower whose hits come from {@code tower}, at ({@code x}, {@code y}), is frozen at {@code tick}. */
    public boolean isFrozen(AttackOrigin tower, double x, double y, int tick) {
        Optional<TowerFreeze> last = this.lastOn(tower, x, y);
        return last.isPresent() && last.get().holds(tick);
    }

    /** The freeze that holds that tower longest, or held it longest and has thawed. */
    public Optional<TowerFreeze> lastOn(AttackOrigin tower, double x, double y) {
        Optional<TowerFreeze> last = Optional.ofNullable(this.onTowers.get(tower));
        for (int i = 0; i < this.around.size(); i++) {
            TowerFreeze each = this.around.get(i);
            if (each.covers(x, y)) {
                last = Optional.of(last.isPresent() ? last.get().longer(each) : each);
            }
        }
        return last;
    }

    /** Every freeze laid on all the towers near its caster, in the order they were laid. */
    public List<TowerFreeze> around() {
        return List.copyOf(this.around);
    }

    /** Which towers that light others are kept dark, which freezes them too. */
    public Blackouts blackouts() {
        return this.blackouts;
    }

    /** Thaws every tower. */
    public void clear() {
        this.onTowers.clear();
        this.around.clear();
        this.blackouts.clear();
    }
}
