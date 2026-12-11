package td.stat;

import td.damage.AttackOrigin;
import td.util.ThreadConfined;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Which towers that light others enemies keep dark, for each enemy that does: all but as many as it has lost hold of.
 * It keeps them dark anew each tick, so however it comes to its end they light again. A tower that lights others asks
 * each tick, which is how it is known here; what is built meanwhile is dark too.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class Blackouts {

    /** In the order they first asked, so of two as near the first comes first. */
    private final Map<AttackOrigin, Lamp> lamps = new LinkedHashMap<>();
    /** By the enemy that put them out. */
    private final Map<Long, Hold> holds = new LinkedHashMap<>();

    /**
     * How one tower that lights others stands.
     *
     * @param since the tick it last went dark or lit again
     * @param x     where the enemy that did it stood
     */
    public record Light(boolean isDark, int since, double x, double y) {
    }

    /** What one enemy keeps dark: all but those it let light again. */
    private static final class Hold {
        private final Set<AttackOrigin> relit = new HashSet<>();
        private double x;
        private double y;
        private int kept;

        private void keep(double x, double y, int tick) {
            this.x = x;
            this.y = y;
            this.kept = tick;
        }

        private boolean darkens(AttackOrigin tower, int tick) {
            return this.kept >= tick && !this.relit.contains(tower);
        }
    }

    private static final class Lamp {
        private double x;
        private double y;
        private int asked;
        /** What last kept it dark. */
        private Optional<Hold> hold = Optional.empty();
        /** Empty for one no blackout has reached. */
        private Optional<Light> light = Optional.empty();
    }

    /** The enemy {@code by}, at ({@code x}, {@code y}), puts out every tower that lights others for as long as it {@link #keep}s them. */
    public void putOut(long by, double x, double y, int tick) {
        this.holds.put(by, new Hold());
        this.keep(by, x, y, tick);
    }

    /** Once per live tick of an enemy: what {@code by}, at ({@code x}, {@code y}), has put out stays dark through {@code tick}. */
    public void keep(long by, double x, double y, int tick) {
        Hold hold = this.holds.get(by);
        if (hold != null) {
            hold.keep(x, y, tick);
        }
    }

    /**
     * Of the towers the enemy {@code by} put out, {@code share} of all that stand now light again in all, the nearest
     * to ({@code x}, {@code y}) first; none it let go goes dark again.
     */
    public void relight(long by, float share, double x, double y, int tick) {
        if (!this.holds.containsKey(by)) {
            return;
        }
        Set<AttackOrigin> again = this.holds.get(by).relit;
        List<Map.Entry<AttackOrigin, Lamp>> standing = this.lamps.entrySet().stream()
                .filter(lamp -> lamp.getValue().asked >= tick - 1).toList();
        int lit = (int) standing.stream().filter(lamp -> again.contains(lamp.getKey())).count();
        standing.stream().filter(lamp -> !again.contains(lamp.getKey()))
                .sorted(Comparator.comparingDouble(lamp -> Math.hypot(lamp.getValue().x - x, lamp.getValue().y - y)))
                .limit(Math.max(0, Math.round(share * standing.size()) - lit))
                .forEach(lamp -> again.add(lamp.getKey()));
        this.keep(by, x, y, tick);
    }

    /** Whether the tower whose hits come from {@code tower}, which lights others from ({@code x}, {@code y}), is dark at {@code tick}. */
    public boolean isDark(AttackOrigin tower, double x, double y, int tick) {
        if (this.holds.isEmpty() && !this.lamps.containsKey(tower)) {
            return false;
        }
        Lamp lamp = this.lamps.computeIfAbsent(tower, _ -> new Lamp());
        lamp.x = x;
        lamp.y = y;
        lamp.asked = tick;
        Optional<Hold> dark = this.holds.values().stream().filter(hold -> hold.darkens(tower, tick)).findFirst();
        lamp.hold = dark.or(() -> lamp.hold);
        if (dark.isPresent() != lamp.light.filter(Light::isDark).isPresent()) {
            lamp.hold.ifPresent(hold -> lamp.light = Optional.of(new Light(dark.isPresent(), tick, hold.x, hold.y)));
        }
        return dark.isPresent();
    }

    /** How that tower stands; empty for one no blackout has reached. */
    public Optional<Light> lightOf(AttackOrigin tower) {
        return Optional.ofNullable(this.lamps.get(tower)).flatMap(lamp -> lamp.light);
    }

    void clear() {
        this.lamps.clear();
        this.holds.clear();
    }
}
