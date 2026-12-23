package td.ui.render;

import td.term.Term;
import td.term.TermText;

import java.util.List;
import java.util.Optional;

/** One line of an {@link InfoSheet}. */
public sealed interface SheetLine {

    /** The tooltip this line opens under {@code key}, if it opens one. */
    default Optional<InfoSheet> tooltipFor(TooltipKey key) {
        return Optional.empty();
    }

    /** This line as a stat row, if it is one: a run of them shares columns. */
    default Optional<Row> statRow() {
        return Optional.empty();
    }

    /** The magazine this line shows, if it shows one. */
    default Optional<GaugeReadout.Shells> shells() {
        return Optional.empty();
    }

    /** A line that heads a sheet. */
    sealed interface Heading extends SheetLine {
    }

    /** The enemy's body glyph and name, with its rank badge and rank name on the right, which open the rank's rules. */
    record EnemyHeader(EnemyLook body, RankBadge badge, String name, Term rank) implements Heading {
    }

    /** A tower's body glyph and bold name, with its price or, small, its tier on the right; each empty for none. */
    record TowerHeader(TowerLook body, String name, String price, String tier) implements Heading {
    }

    /** A glyph and a bold name, with a value on the right, such as an upgrade node and its price. */
    record Title(Glyph glyph, ColorRole tone, String name, String value) implements Heading {
    }

    /** What a sheet's thing comes down to, large, side by side under its header. */
    record KeyFigures(List<KeyFigure> figures) implements Heading {

        public KeyFigures {
            figures = List.copyOf(figures);
        }

        @Override
        public Optional<InfoSheet> tooltipFor(TooltipKey key) {
            return this.figures.stream().map(KeyFigure::icon).filter(icon -> icon.key().equals(key)).map(SheetIcon::tooltip)
                    .findFirst();
        }
    }

    /**
     * One number that counts most, beside its face.
     *
     * @param unit the dim word after it; empty for none
     */
    record KeyFigure(SheetIcon icon, String value, String unit) {
    }

    /** A stat's mark and full name, bold: the head of a stat's hover. */
    record StatTitle(Glyph glyph, Optional<ColorRole> tone, Optional<IconFace> face, String name) implements Heading {
    }

    /**
     * A mark, a label and a right-aligned value with its unit and meaning. A {@code tone} colours the mark only, the
     * colour the board draws that thing in; a {@code face} is painted in place of the glyph.
     *
     * @param value   empty when the label says everything
     * @param unit    the dim word after the value; empty for none
     * @param meaning the dim words after the unit; empty for none
     * @param trend   whether the value is better or worse for the player than the thing's own base
     * @param arrow   which way the value moved from its base
     * @param tooltip what hovering the row opens, if anything
     */
    record Row(Glyph glyph, Optional<ColorRole> tone, Optional<IconFace> face, String label, String value, String unit,
               String meaning, Trend trend, Arrow arrow, Optional<SheetTooltip> tooltip) implements SheetLine {

        /** A row nothing on the board marks. */
        public static Row plain(Glyph glyph, String label, String value) {
            return new Row(glyph, Optional.empty(), Optional.empty(), label, value, "", "", Trend.NONE, Arrow.NONE,
                    Optional.empty());
        }

        /** Any glyph, in {@code tone}'s colour. */
        public static Row toned(Glyph glyph, ColorRole tone, String label, String value) {
            return new Row(glyph, Optional.of(tone), Optional.empty(), label, value, "", "", Trend.NONE, Arrow.NONE,
                    Optional.empty());
        }

        /** A term's face in place of a glyph. */
        public static Row faced(IconFace face, String label, String value) {
            return new Row(Glyph.DOT, Optional.empty(), Optional.of(face), label, value, "", "", Trend.NONE,
                    Arrow.NONE, Optional.empty());
        }

        public Row withTrend(Trend trend) {
            return new Row(this.glyph, this.tone, this.face, this.label, this.value, this.unit, this.meaning, trend,
                    this.arrow, this.tooltip);
        }

        public Row withArrow(Arrow arrow) {
            return new Row(this.glyph, this.tone, this.face, this.label, this.value, this.unit, this.meaning,
                    this.trend, arrow, this.tooltip);
        }

        /** The dim unit and meaning after the value. */
        public Row withGloss(String unit, String meaning) {
            return new Row(this.glyph, this.tone, this.face, this.label, this.value, unit, meaning, this.trend,
                    this.arrow, this.tooltip);
        }

        public Row withTooltip(TooltipKey key, InfoSheet sheet) {
            return new Row(this.glyph, this.tone, this.face, this.label, this.value, this.unit, this.meaning,
                    this.trend, this.arrow, Optional.of(new SheetTooltip(key, sheet)));
        }

        @Override
        public Optional<Row> statRow() {
            return Optional.of(this);
        }

        @Override
        public Optional<InfoSheet> tooltipFor(TooltipKey key) {
            return this.tooltip.filter(tooltip -> tooltip.key().equals(key)).map(SheetTooltip::sheet);
        }
    }

    /** Dimmed running text that wraps, such as a description. */
    record Prose(TermText text) implements SheetLine {
    }

    /**
     * Groups of terms beside each other, sharing the line's width in equal parts. Each term opens its own tooltip.
     */
    record TermBand(List<BandGroup> groups) implements SheetLine {

        public TermBand {
            groups = List.copyOf(groups);
        }

        /** {@code group} alone across the whole line. */
        public static TermBand of(BandGroup group) {
            return new TermBand(List.of(group));
        }

        /** Every term's icon, group after group. */
        public List<SheetIcon> icons() {
            return this.groups.stream().flatMap(group -> group.terms().stream()).map(TitledIcon::icon).toList();
        }

        @Override
        public Optional<InfoSheet> tooltipFor(TooltipKey key) {
            return this.icons().stream().filter(icon -> icon.key().equals(key)).map(SheetIcon::tooltip).findFirst();
        }
    }

    /**
     * Terms of one kind under their caption.
     *
     * @param caption empty for none
     * @param parts   how many of the band's {@link #PARTS} it takes
     * @param named   whether a term's title stands beside its face: what a thing is has its name, what is on it now is a
     *                face with its time and its count
     */
    record BandGroup(String caption, int parts, boolean named, List<TitledIcon> terms) {

        /** How many equal parts of a band's width its groups share. */
        public static final int PARTS = 3;

        public BandGroup {
            terms = List.copyOf(terms);
        }

        public static BandGroup named(String caption, int parts, List<TitledIcon> terms) {
            return new BandGroup(caption, parts, true, terms);
        }

        public static BandGroup faces(String caption, int parts, List<SheetIcon> icons) {
            return new BandGroup(caption, parts, false, icons.stream().map(icon -> new TitledIcon(icon, "")).toList());
        }
    }

    /**
     * What something holds, fills or winds up: its face, its name and beside them its readout.
     *
     * @param tooltip what hovering it opens; in a magazine, its face and name
     */
    record Gauge(IconFace face, String name, GaugeReadout readout, SheetTooltip tooltip) implements SheetLine {

        @Override
        public Optional<GaugeReadout.Shells> shells() {
            return this.readout.shells();
        }

        @Override
        public Optional<InfoSheet> tooltipFor(TooltipKey key) {
            return this.tooltip.key().equals(key) ? Optional.of(this.tooltip.sheet()) : this.readout.tooltipFor(key);
        }
    }

    /**
     * What the next shell drawn may be: a slice per shell, and what hovering them opens.
     *
     * @param slices each shell it may be, in the kinds' order
     */
    record NextShells(List<NextSlice> slices, Optional<SheetTooltip> tooltip) {

        public NextShells {
            slices = List.copyOf(slices);
        }
    }

    /**
     * One shell the next draw may be: its colour, the colour of the payload it carries, and its chance.
     *
     * @param share its chance, from 0 to 1
     */
    record NextSlice(ColorRole tone, Optional<ColorRole> carried, float share) {
    }

    /**
     * One shell in a magazine's row: its kind, the payload it carries a share of, whether the magazine holds it (a
     * volley's sneaked Normal it doesn't), and what hovering it opens; nothing for a kind about to leave it.
     */
    record MagazineSlot(LoadedShell shell, Optional<LoadedShell> carried, boolean fromMagazine,
                        Optional<SheetTooltip> tooltip) {
    }

    /** A face, a bold name in the face's tone, and a value on the right: the head of a tooltip. */
    record IconTitle(IconFace face, String name, ColorRole tone, String value) implements Heading {
    }

    /**
     * Running text that wraps, its mentions shown as icon and title.
     *
     * @param glyph a marker before the text, if any
     * @param tone  the marker's colour
     */
    record Sentence(TermText text, Optional<Glyph> glyph, Optional<ColorRole> tone) implements SheetLine {

        public static Sentence of(TermText text) {
            return new Sentence(text, Optional.empty(), Optional.empty());
        }

        public static Sentence marked(Glyph glyph, ColorRole tone, TermText text) {
            return new Sentence(text, Optional.of(glyph), Optional.of(tone));
        }
    }

    /** A thin line across the pane between groups. */
    record Divider() implements SheetLine {
    }

    /** A small vertical gap between groups. */
    record Gap() implements SheetLine {
    }

    enum Glyph {
        HOLLOW_DIAMOND,
        FILLED_DIAMOND,
        DOT,
        CHEVRON,
        /** A range or a radius. */
        RING,
        /** The four-point spark the board draws where a crit lands. */
        SPARK,
        SKULL,
        /** A slot pip, as under an upgraded tower on the board. */
        PIP,
        CHECK,
        CROSS,
        /** An exclusive choice: what a pick locks out, or what a made one was chosen over. */
        LOCK,
        /** A ring with a dot at its centre: a blast around where a shot lands. */
        RING_CENTRE,
        /** A ring with a gap: what lies too close to reach. */
        BROKEN_RING,
        /** A slice of a circle: a cone. */
        WEDGE,
        /** A short arrow through a line: what a hit ignores. */
        PIERCE,
        /** A ring and a cross with a filled centre: what aims true. */
        CROSSHAIR_FILLED,
        /** A ring and a cross: what evades aim. */
        CROSSHAIR,
        /** The crit spark's outline: what blunts crits. */
        HOLLOW_SPARK,
        /** A shield's outline: what mitigates a share. */
        HOLLOW_SHIELD,
        /** A solid shield: what takes a fixed amount off. */
        FILLED_SHIELD,
        /** A shield with a crack: what lets more through. */
        CRACKED_SHIELD,
        /** A plus: what heals. */
        PLUS,
        /** A dot with a short trail: what flies. */
        COMET,
        /** The credits icon's bare {@code $}: what sells back in full. */
        CASH
    }

    /** Which way a value moved from its base. */
    enum Arrow {
        NONE,
        UP,
        DOWN
    }

    /** How a value compares with its own base, or that it sits at its stat's default, where it does nothing. */
    enum Trend {
        NONE,
        BETTER,
        WORSE,
        IDLE
    }
}
