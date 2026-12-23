package td.ui.render;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** What a {@link SheetLine.Gauge} shows beside its name, always as wide as the row leaves it. */
public sealed interface GaugeReadout {

    /** The shells it shows, if it is a magazine's. */
    default Optional<Shells> shells() {
        return Optional.empty();
    }

    /** What {@code key} opens in it, apart from the gauge's own tooltip. */
    default Optional<InfoSheet> tooltipFor(TooltipKey key) {
        return Optional.empty();
    }

    /**
     * A bar filled as far as {@code fill}, with words at its end.
     *
     * @param tone  the fill's colour
     * @param fill  how full it is, 0 to 1
     * @param next  how full it will be a second from now; {@code fill} when it stands
     * @param units the whole units it is counted in, if it is
     * @param says  the number or the state it stands at, never empty: an empty bar still says why
     */
    record Meter(ColorRole tone, float fill, float next, Optional<Units> units, String says) implements GaugeReadout {

        public static Meter of(ColorRole tone, float fill, String says) {
            return new Meter(tone, fill, fill, Optional.empty(), says);
        }

        public Meter withNext(float next) {
            return new Meter(this.tone, this.fill, next, this.units, this.says);
        }

        public Meter withUnits(Units units) {
            return new Meter(this.tone, this.fill, this.next, Optional.of(units), this.says);
        }
    }

    /**
     * The units a meter is marked off in.
     *
     * @param face  what one unit is, drawn faint in each
     * @param count how many the whole bar holds
     * @param cost  how many one use takes, marked brighter
     * @param ready whether that many are in
     */
    record Units(IconFace face, int count, int cost, boolean ready) {
    }

    /**
     * A cell per place, each held unit in its own face.
     *
     * @param units  the face of each unit held, front first
     * @param places how many cells, at least as many as it holds
     * @param fading how far the last unit held is toward going, 0 to 1
     * @param coming how far the next unit is toward the first free place, 0 to 1
     */
    record Cells(List<IconFace> units, int places, float fading, float coming) implements GaugeReadout {

        public Cells {
            units = List.copyOf(units);
        }
    }

    /**
     * A magazine's shells, front first, the ones the next firing loads marked; each opens what its kind does.
     *
     * @param slots   the shells, in the order they are sent
     * @param loading how many front shells the next firing sends
     * @param sent    how many shells the magazine has fired so far: the row moves its shells as it rises
     * @param next    what the shell drawn behind the last one may be, beside the row where it joins
     */
    record Shells(List<SheetLine.MagazineSlot> slots, int loading, long sent, SheetLine.NextShells next)
            implements GaugeReadout {

        public Shells {
            slots = List.copyOf(slots);
        }

        @Override
        public Optional<Shells> shells() {
            return Optional.of(this);
        }

        @Override
        public Optional<InfoSheet> tooltipFor(TooltipKey key) {
            return Stream.concat(this.slots.stream().flatMap(slot -> slot.tooltip().stream()), this.next.tooltip().stream())
                    .filter(tooltip -> tooltip.key().equals(key)).map(SheetTooltip::sheet).findFirst();
        }
    }
}
