package td.ui.being;

import td.util.ThreadConfined;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The one {@link BeingArt} of each being painted from one seed. It holds none of them: an art goes with its last holder,
 * so what is kept of beings is bounded by the budgets of the pictures made of them, not by a count of beings here.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class BeingArts {

    private final Map<BeingArt.Name, WeakReference<BeingArt>> arts = new WeakHashMap<>();
    /** The number of the next art. */
    private int nextNumber;

    /** The one art of {@code being} painted from {@code seed}, shared by equal beings painted from the same seed. */
    BeingArt of(Being being, long seed) {
        BeingArt.Name name = new BeingArt.Name(being, seed);
        WeakReference<BeingArt> named = this.arts.get(name);
        BeingArt known = named == null ? null : named.get();
        if (known != null) {
            return known;
        }
        BeingArt art = new BeingArt(name, this.nextNumber++);
        if (named != null) {
            // Never put over the entry of an art already gone: the map would keep that one's name as its key, which nobody holds.
            this.arts.remove(name);
        }
        this.arts.put(name, new WeakReference<>(art));
        return art;
    }

    /** How many are held by someone, and those let go lately. */
    int size() {
        return this.arts.size();
    }
}
