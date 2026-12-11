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
 * Which towers that light others enemies keep dark, for each enemy that does: all but as many as it has lost hold of. A
 * tower that lights others asks each tick, which is how it is known here; what is built meanwhile is dark too.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class Blackouts {

    /** In the order they first asked, so of two as near the first comes first. */
    private final Map<AttackOrigin, Lamp> lamps = new LinkedHashMap<>();
    /** By the enemy that put them out: those it let light again. */
    private final Map<Long, Set<AttackOrigin>> relit = new LinkedHashMap<>();
    private double lastX;
    private double lastY;

    /**
     * How one tower that lights others stands.
     *
     * @param since the tick it last went dark or lit again
     * @param x     where the enemy that did it stood
     */
    public record Light(boolean isDark, int since, double x, double y) {
    }

    private static final class Lamp {
        private double x;
        private double y;
        private int asked;
        private Light light = new Light(false, 0, 0, 0);
    }

    /** The enemy {@code by} puts out every tower that lights others, from ({@code x}, {@code y}). */
    public void putOut(long by, double x, double y) {
        this.relit.put(by, new HashSet<>());
        this.from(x, y);
    }

    /**
     * Of the towers the enemy {@code by} put out, {@code share} of all that stand now light again in all, the nearest
     * to ({@code x}, {@code y}) first; none it let go goes dark again.
     */
    public void relight(long by, float share, double x, double y, int tick) {
        Set<AttackOrigin> again = this.relit.get(by);
        if (again == null) {
            return;
        }
        List<Map.Entry<AttackOrigin, Lamp>> standing = this.lamps.entrySet().stream()
                .filter(lamp -> lamp.getValue().asked >= tick - 1).toList();
        int lit = (int) standing.stream().filter(lamp -> again.contains(lamp.getKey())).count();
        standing.stream().filter(lamp -> !again.contains(lamp.getKey()))
                .sorted(Comparator.comparingDouble(lamp -> Math.hypot(lamp.getValue().x - x, lamp.getValue().y - y)))
                .limit(Math.max(0, Math.round(share * standing.size()) - lit))
                .forEach(lamp -> again.add(lamp.getKey()));
        this.from(x, y);
    }

    /** The enemy {@code by}, at ({@code x}, {@code y}), keeps none dark any more. */
    public void relightAll(long by, double x, double y) {
        this.relit.remove(by);
        this.from(x, y);
    }

    private void from(double x, double y) {
        this.lastX = x;
        this.lastY = y;
    }

    /** Whether the tower whose hits come from {@code tower}, which lights others from ({@code x}, {@code y}), is dark at {@code tick}. */
    public boolean isDark(AttackOrigin tower, double x, double y, int tick) {
        if (this.relit.isEmpty() && !this.lamps.containsKey(tower)) {
            return false;
        }
        Lamp lamp = this.lamps.computeIfAbsent(tower, _ -> new Lamp());
        lamp.x = x;
        lamp.y = y;
        lamp.asked = tick;
        boolean dark = this.relit.values().stream().anyMatch(again -> !again.contains(tower));
        if (dark != lamp.light.isDark()) {
            lamp.light = new Light(dark, tick, this.lastX, this.lastY);
        }
        return dark;
    }

    /** How that tower stands; empty for one no blackout has reached. */
    public Optional<Light> lightOf(AttackOrigin tower) {
        return Optional.ofNullable(this.lamps.get(tower)).map(lamp -> lamp.light).filter(light -> light.since() > 0);
    }

    void clear() {
        this.lamps.clear();
        this.relit.clear();
    }
}
