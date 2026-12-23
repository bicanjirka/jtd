package td.ui.render;

import td.term.Term;
import td.term.TermText;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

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

    /** A line that heads a sheet. */
    sealed interface Heading extends SheetLine {
    }

    /** The enemy's body glyph and name, with its rank badge and rank name on the right, which open the rank's rules. */
    record EnemyHeader(EnemyLook body, RankBadge badge, String name, Term rank) implements Heading {
    }

    /** A tower's body glyph and bold name, with a value on the right such as its price. */
    record TowerHeader(TowerLook body, String name, String value) implements Heading {
    }

    /** A glyph and a bold name, with a value on the right, such as an upgrade node and its price. */
    record Title(Glyph glyph, ColorRole tone, String name, String value) implements Heading {
    }

    /**
     * A health bar, with a strip of the shields it holds under it, and on its right what the enemy is worth while it
     * lives or what became of it.
     *
     * @param tallies the bounty and lives, each a face and its number; shown while it lives
     * @param fate    killed, leaked or hatched: the bar dims and this says which
     * @param shields what its shields hold, in points; {@link Shields#none()} draws no strip
     */
    record HealthBar(int health, int maxHealth, List<Tally> tallies, Optional<String> fate, Shields shields)
            implements SheetLine {

        public HealthBar {
            tallies = List.copyOf(tallies);
        }

        /** A bar with no shield strip. */
        public HealthBar(int health, int maxHealth, List<Tally> tallies, Optional<String> fate) {
            this(health, maxHealth, tallies, fate, Shields.none());
        }

        public HealthBar withShields(Shields shields) {
            return new HealthBar(this.health, this.maxHealth, this.tallies, this.fate, shields);
        }
    }

    /**
     * What an enemy's shields hold, in points, by the damage they take.
     *
     * @param any          what the shields that take every type hold
     * @param physicalOnly what the shields that take only physical damage hold
     * @param magicOnly    what the shields that take only magic damage hold
     */
    record Shields(float any, float physicalOnly, float magicOnly) {

        private static final Shields NONE = new Shields(0f, 0f, 0f);

        public static Shields none() {
            return NONE;
        }

        public float total() {
            return this.any + this.physicalOnly + this.magicOnly;
        }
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

    /** A painted face and the number beside it: {@code [$]5}. */
    record Tally(IconFace face, String value) {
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
     * Icon faces in a row, a label before them: the effects, abilities or perk lines of one kind. Each face opens
     * its own tooltip.
     */
    record IconRow(String label, List<SheetIcon> icons) implements SheetLine {

        public IconRow {
            icons = List.copyOf(icons);
        }

        @Override
        public Optional<InfoSheet> tooltipFor(TooltipKey key) {
            return this.icons.stream().filter(icon -> icon.key().equals(key)).map(SheetIcon::tooltip).findFirst();
        }
    }

    /**
     * Terms of one kind under their caption, each its face with its title beside it, in columns.
     */
    record TermGroup(String caption, List<TitledIcon> terms) implements SheetLine {

        public TermGroup {
            terms = List.copyOf(terms);
        }

        @Override
        public Optional<InfoSheet> tooltipFor(TooltipKey key) {
            return this.terms.stream().map(TitledIcon::icon).filter(icon -> icon.key().equals(key)).map(SheetIcon::tooltip)
                    .findFirst();
        }
    }

    /**
     * An ability: its face and name, and on the right its bar, one cell per unit it holds when full, each with a faint
     * picture of the currency behind it. A costlier ability's bar is longer.
     *
     * @param currency the currency's face, drawn faint in every cell
     * @param capacity how many units the bar holds
     * @param cost     how many of them one cast takes
     * @param fill     what it holds now, in units
     * @param tooltip  what hovering it opens: its numbers
     */
    record AbilityRow(IconFace face, String name, IconFace currency, int capacity, int cost, float fill,
                      SheetTooltip tooltip) implements SheetLine {

        @Override
        public Optional<InfoSheet> tooltipFor(TooltipKey key) {
            return this.tooltip.key().equals(key) ? Optional.of(this.tooltip.sheet()) : Optional.empty();
        }
    }

    /**
     * What a tower holds of something it uses up: its face and name, and beside them a bar as long as it holds when full
     * next to the most any upgrade gives.
     *
     * @param perSecond what it gains a second, below 0 what it loses, which the bar marks off
     * @param tone      the bar's colour, the board's own for what it holds
     * @param tooltip   what hovering it opens
     */
    record FillRow(IconFace face, String name, float held, float capacity, float most, float perSecond, ColorRole tone,
                   SheetTooltip tooltip) implements SheetLine {

        @Override
        public Optional<InfoSheet> tooltipFor(TooltipKey key) {
            return this.tooltip.key().equals(key) ? Optional.of(this.tooltip.sheet()) : Optional.empty();
        }
    }

    /**
     * A spell an enemy takes time to cast: its face and name, and beside them a bar that fills as it winds up.
     *
     * @param fill    how far it is wound up, 0 to 1
     * @param says    what is written across the bar; empty for nothing
     * @param tooltip what hovering it opens: its numbers
     */
    record CastRow(IconFace face, String name, float fill, String says, SheetTooltip tooltip) implements SheetLine {

        @Override
        public Optional<InfoSheet> tooltipFor(TooltipKey key) {
            return this.tooltip.key().equals(key) ? Optional.of(this.tooltip.sheet()) : Optional.empty();
        }
    }

    /**
     * A count a tower holds in places: its face and name, and a cell per place, each it holds in its unit's face.
     *
     * @param units   the face of each unit it holds, front first
     * @param places  how many cells, at least as many as it holds
     * @param fading  how far the last unit it holds is toward going, 0 to 1
     * @param coming  how far the next unit is toward the first free place, 0 to 1
     * @param tooltip what hovering it opens
     */
    record CountRow(IconFace face, String name, List<IconFace> units, int places, float fading, float coming,
                    SheetTooltip tooltip) implements SheetLine {

        public CountRow {
            units = List.copyOf(units);
        }

        @Override
        public Optional<InfoSheet> tooltipFor(TooltipKey key) {
            return this.tooltip.key().equals(key) ? Optional.of(this.tooltip.sheet()) : Optional.empty();
        }
    }

    /**
     * A magazine's face and name, then its shells, front first, the ones the next firing loads marked; each shell opens
     * what its kind does.
     *
     * @param label   what hovering the face and name opens
     * @param slots   the shells, in the order they are sent
     * @param loading how many front shells the next firing sends
     * @param sent    how many shells the magazine has fired so far: the row moves its shells as it rises
     * @param next    what the shell drawn behind the last one may be, beside the row where it joins
     */
    record MagazineRow(IconFace face, String name, SheetTooltip label, List<MagazineSlot> slots, int loading, long sent,
                       NextShells next) implements SheetLine {

        public MagazineRow {
            slots = List.copyOf(slots);
        }

        @Override
        public Optional<InfoSheet> tooltipFor(TooltipKey key) {
            return Stream.of(Stream.of(this.label), this.slots.stream().flatMap(slot -> slot.tooltip().stream()),
                            this.next.tooltip().stream()).flatMap(tooltips -> tooltips)
                    .filter(tooltip -> tooltip.key().equals(key)).map(SheetTooltip::sheet).findFirst();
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
