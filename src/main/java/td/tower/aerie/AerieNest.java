package td.tower.aerie;

import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * The missiles the Aerie holds ready, each of its kind, in the order they leave, and how long until the next may
 * launch.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class AerieNest {

    private final List<MissileKind> own = new ArrayList<>();
    private int gapLeft;

    /** The missiles it holds, the next to leave first. */
    public List<MissileKind> missiles() {
        return List.copyOf(this.own);
    }

    public int stored() {
        return this.own.size();
    }

    /** Whether its missiles fill fewer than {@code capacity}. */
    public boolean hasRoom(int capacity) {
        return this.own.size() < capacity;
    }

    /** Takes in one missile of {@code kind}, at the back of its own. */
    public void load(MissileKind kind) {
        this.own.add(kind);
    }

    /** Lets go every missile of a kind {@code owned} no longer holds, then the last ones past {@code capacity}. */
    public void keepOnly(Predicate<MissileKind> owned, int capacity) {
        this.own.removeIf(owned.negate());
        while (this.own.size() > capacity) {
            this.own.removeLast();
        }
    }

    /** One tick closer to the next launch. */
    public void tick() {
        if (this.gapLeft > 0) {
            this.gapLeft--;
        }
    }

    public boolean readyToLaunch() {
        return this.stored() > 0 && this.gapLeft == 0;
    }

    /** Takes the front missile out to launch, and starts a wait of {@code gapTicks} before the next. */
    public MissileKind launch(int gapTicks) {
        this.gapLeft = gapTicks;
        return this.own.removeFirst();
    }
}
