package td.wave;

import td.enemy.Affix;
import td.enemy.AffixContext;
import td.enemy.BossPower;
import td.enemy.CarriedAffix;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.SpawnParameters;
import td.util.GameStartupException;

import java.io.Serial;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The wave script as a grammar of rules over an immutable {@link Cursor}; each rule returns what it
 * read and the cursor after it. The brackets still open are the one thing carried from rule to rule, in
 * {@link OpenGroups}.
 * <pre>
 * script := spacing? item*
 * </pre>
 * {@link #RULES} states a script and an item; every fault repeats it, so a script typed in the dev panel shows the order
 * it broke. A spacing is the script's first word, since it times the whole wave. An item is a slot, or a group of items
 * in brackets. A group's rank and affixes are the defaults of everything inside it: an inner rank replaces them, inner
 * affixes add to them, and a slot no rank reaches takes the fallback rank. A Boss's power is written on its rank word,
 * {@code boss140}, and travels with it. The count before a slot or a group repeats it; the one after a shape is its
 * member count.
 * <p>
 * {@link #script} reads a whole script; {@link #next} reads the start of one and says what the same rules would
 * accept after it.
 */
final class WaveScriptGrammar {

    static final String RULES = "script := w<n>? item*; item := count? rank? (shape count?)? affix* (enemy | e)"
            + " | count? rank? affix* ( item+ ); rank := grunt | soldier | veteran | elite | champion | boss<power>?";

    private final Rank fallbackRank;
    private final EnemyCatalog catalog;

    WaveScriptGrammar(Rank fallbackRank, EnemyCatalog catalog) {
        this.fallbackRank = fallbackRank;
        this.catalog = catalog;
    }

    WaveContent script(String script) throws ScriptFault {
        Parsed<Float> spacing = spacing(Cursor.over(script));
        OpenGroups groups = this.noGroups();
        Cursor at = spacing.rest();
        while (!at.atEnd()) {
            if (at.peek().equals(WaveScript.GROUP_END)) {
                at = groups.close(at);
            } else {
                Parsed<Words> words = words(at, groups.defaults());
                at = this.item(words.rest(), words.value(), groups);
            }
        }
        if (groups.isNested()) {
            throw at.fail("A '" + WaveScript.GROUP_START + "' is never closed");
        }
        return new WaveContent(groups.slots(), spacing.value());
    }

    /** What may follow {@code typed}, the start of a script; fails where the start already does. */
    NextWords next(String typed) throws ScriptFault {
        Cursor start = Cursor.over(typed);
        OpenGroups groups = this.noGroups();
        Cursor at = spacing(start).rest();
        while (!at.atEnd()) {
            if (at.peek().equals(WaveScript.GROUP_END)) {
                at = groups.close(at);
            } else {
                Parsed<Words> words = words(at, groups.defaults());
                if (words.rest().atEnd()) {
                    return nextInItem(groups.defaults(), words.value());
                }
                at = this.item(words.rest(), words.value(), groups);
            }
        }
        NextWords next = nextInItem(groups.defaults(), Words.none());
        if (start.atEnd()) {
            return next.with(NextWords.Kind.SPACING);
        }
        return groups.canClose() ? next.with(NextWords.Kind.GROUP_END) : next;
    }

    private OpenGroups noGroups() {
        return new OpenGroups(new Defaults(this.fallbackRank, Optional.empty(), List.of()));
    }

    private static Parsed<Float> spacing(Cursor at) throws ScriptFault {
        if (at.atEnd() || !WaveScript.isSpacingToken(at.peek())) {
            return new Parsed<>(SpawnParameters.DEFAULT_DELAY_TICKS_PER_SLOT, at);
        }
        float ticks = WaveScript.spacingTicks(at.peek());
        if (ticks <= 0f) {
            throw at.fail("Spacing token '" + at.peek() + "' must be greater than zero");
        }
        return new Parsed<>(ticks, at.next());
    }

    /** What an item says before the token it spawns or the bracket it opens; it stops there or at the end. */
    private static Parsed<Words> words(Cursor at, Defaults defaults) throws ScriptFault {
        Parsed<Optional<String>> count = count(at);
        Parsed<Optional<Integer>> repeat = new Parsed<>(count.value().flatMap(NumberedWord::numberOf), count.rest());
        at.refuse(count.value().filter(_ -> repeat.value().filter(times -> times <= WaveScript.MAX_REPEAT).isEmpty())
                .map(digits -> "Repeat count " + digits + " is more than the most a slot may repeat, "
                        + WaveScript.MAX_REPEAT));
        Parsed<Optional<RankKeyword.Written>> rank = rank(repeat.rest());
        repeat.rest().refuse(rank.value().flatMap(WaveScriptGrammar::numberProblem));
        Cursor afterRank = rank.rest();
        afterRank.refuse(rank.value().filter(_ -> isRank(afterRank))
                .map(_ -> "Rank token '" + afterRank.peek() + "' follows another rank token with no id between them"));
        Parsed<Optional<ShapeKeyword>> shape = shape(afterRank);
        Parsed<Optional<String>> memberCount = shape.value().map(_ -> count(shape.rest()))
                .orElseGet(() -> Parsed.nothing(shape.rest()));
        Cursor afterShape = memberCount.rest();
        afterShape.refuse(shape.value().filter(_ -> isRank(afterShape))
                .map(keyword -> "Rank token '" + afterShape.peek() + "' follows spawn-type token '" + keyword.token()
                        + "' - a rank token must come before the spawn-type token it shapes, not after"));
        afterShape.refuse(shape.value().filter(_ -> isShape(afterShape))
                .map(keyword -> "Spawn-type token '" + afterShape.peek() + "' follows '" + keyword.token()
                        + "' with no enemy id between them"));
        Parsed<List<CarriedAffix>> affixes = affixes(afterShape, defaults.affixes());
        Cursor target = affixes.rest();
        if (!affixes.value().isEmpty() && (isRank(target) || isShape(target))) {
            throw target.fail("'" + target.peek() + "' follows an affix - affixes go right before the enemy id or the"
                    + " bracket, after the rank and spawn type");
        }
        return new Parsed<>(new Words(repeat.value(), rank.value().map(written -> written.keyword().rank()),
                rank.value().flatMap(written -> written.word().number()).map(BossPower::new),
                shape.value().map(keyword -> new ShapeWords(keyword, memberCount.value())), affixes.value()), target);
    }

    /** What is wrong with the number written on a rank word, if anything: only a Boss takes one, its power. */
    private static Optional<String> numberProblem(RankKeyword.Written written) {
        String token = written.keyword().token();
        return written.word().digits().flatMap(digits -> {
            if (written.keyword().rank() != Rank.BOSS) {
                return Optional.of("Rank token '" + token + digits + "' takes no number: only 'boss' does, for its"
                        + " power, e.g. 'boss140 walker'");
            }
            return written.word().number().filter(BossPower::allows).isPresent() ? Optional.empty()
                    : Optional.of("Boss power " + digits + " is not from " + BossPower.LEAST + " to " + BossPower.MOST
                            + "; 'boss' alone is " + BossPower.standard().percent());
        });
    }

    /**
     * The affix words from here on, each checked against {@code held} (the open groups') and the ones read before it;
     * the result holds only the ones read here.
     */
    private static Parsed<List<CarriedAffix>> affixes(Cursor at, List<CarriedAffix> held) throws ScriptFault {
        Parsed<List<AffixWords.Written>> read = at.many(AffixWords::read);
        List<Affix> carried = new ArrayList<>(held.stream().map(CarriedAffix::affix).toList());
        List<CarriedAffix> written = new ArrayList<>();
        Cursor here = at;
        for (AffixWords.Written word : read.value()) {
            here.refuse(word.problem());
            here.refuse(AffixRules.refusal(word.affix(), carried));
            carried.add(word.affix());
            written.add(word.carried());
            here = here.next();
        }
        return new Parsed<>(written, read.rest());
    }

    /** The affixes {@link #affixes} would still accept on a slot that carries {@code carried}. */
    private static List<Affix> allowedAffixes(List<CarriedAffix> written) {
        List<Affix> carried = written.stream().map(CarriedAffix::affix).toList();
        return Affix.all().stream().filter(affix -> AffixRules.refusal(affix, carried).isEmpty()).toList();
    }

    /** What {@code words} lead to: the group they open, or the slot they describe, added to the innermost group. */
    private Cursor item(Cursor at, Words words, OpenGroups groups) throws ScriptFault {
        if (!at.atEnd() && at.peek().equals(WaveScript.GROUP_START)) {
            at.refuse(words.shape().map(shape -> "Spawn-type token '" + shape.keyword().token()
                    + "' shapes one enemy, so it cannot go on brackets"));
            groups.open(words);
            return at.next();
        }
        Parsed<WaveSlot> slot = this.slot(at, groups.defaults(), words);
        groups.add(at, List.of(slot.value()), words.repeatTimes());
        return slot.rest();
    }

    private Parsed<WaveSlot> slot(Cursor at, Defaults defaults, Words words) throws ScriptFault {
        if (at.atEnd()) {
            throw at.fail("Wave ends with " + leftOver(words));
        }
        String token = at.peek();
        if (token.equals(WaveScript.GROUP_END)) {
            throw at.fail("Brackets close after " + leftOver(words));
        }
        if (WaveScript.isSpacingToken(token)) {
            throw at.fail("Spacing token '" + token + "' times the whole wave, so it is the script's first word, e.g. '"
                    + token + " 3 walker'");
        }
        if (WaveScript.isCountToken(token)) {
            throw at.fail("A count goes first in its slot, to repeat it, or right after a spawn type, for its members:"
                    + " e.g. '2 elite swarm 4 walker'");
        }
        if (token.equals(WaveScript.EMPTY_TOKEN)) {
            at.refuse(words.shape().map(shape -> "The spacer 'e' cannot follow spawn-type token '"
                    + shape.keyword().token() + "'"));
            at.refuse(words.rank().map(rank -> "The spacer 'e' cannot follow rank token '" + rank + "'"));
            if (!words.affixes().isEmpty()) {
                throw at.fail("The spacer 'e' cannot follow affix '" + AffixWords.word(words.affixes().getLast()) + "'");
            }
            return new Parsed<>(new EmptySlot(), at.next());
        }
        if (this.catalog.contains(token)) {
            return new Parsed<>(this.enemySlot(at, defaults, words), at.next());
        }
        throw at.fail("Unknown word '" + token + "'",
                ": expected a bracket, a spawn-type, rank or affix keyword (" + WaveScript.RESERVED_TOKENS
                        + "), a repeat count, or an id registered in the enemy catalog (" + this.catalog.ids() + ")");
    }

    /** What {@code words} leave hanging when nothing they could describe follows them. */
    private static String leftOver(Words words) {
        if (!words.affixes().isEmpty()) {
            return "affix '" + AffixWords.word(words.affixes().getLast()) + "' and no enemy id";
        }
        return words.shape().map(shape -> "spawn-type token '" + shape.keyword().token() + "' and no enemy id")
                .or(() -> words.rank().map(rank -> "rank token '" + rank + "' and no enemy id"))
                .orElseGet(() -> "count " + words.repeat().orElseThrow() + " and nothing for it to repeat");
    }

    /** What may come next in an item after {@code words}, under {@code defaults}. */
    private NextWords nextInItem(Defaults defaults, Words words) {
        Optional<ShapeWords> shape = words.shape();
        if (shape.filter(ShapeWords::awaitsMembers).isPresent()) {
            return new NextWords(EnumSet.of(NextWords.Kind.MEMBER_COUNT), List.of());
        }
        List<CarriedAffix> carried = Stream.concat(defaults.affixes().stream(), words.affixes().stream()).toList();
        Set<NextWords.Kind> kinds = EnumSet.of(NextWords.Kind.ENEMY);
        boolean bare = words.affixes().isEmpty() && shape.isEmpty();
        if (bare && words.rank().isEmpty()) {
            kinds.add(NextWords.Kind.RANK);
            kinds.add(NextWords.Kind.SPACER);
        }
        if (bare) {
            kinds.add(NextWords.Kind.SHAPE);
        }
        if (shape.isEmpty()) {
            kinds.add(NextWords.Kind.GROUP_START);
        }
        if (carried.isEmpty() && words.rank().filter(rank -> rank != Rank.BOSS).isEmpty()) {
            kinds.add(NextWords.Kind.UNIQUE_ENEMY);
        }
        boolean swarm = shape.filter(written -> written.keyword() == ShapeKeyword.SWARM).isPresent();
        return new NextWords(kinds, allowedAffixes(carried).stream()
                .filter(affix -> !swarm || !affix.refusedOnSwarm()).toList());
    }

    private WaveSlot enemySlot(Cursor at, Defaults defaults, Words words) throws ScriptFault {
        RankedEnemy enemy = this.catalog.ranked(at.peek());
        at.refuse(words.rank().filter(rank -> enemy.isUnique() && rank != Rank.BOSS)
                .map(rank -> "'" + at.peek() + "' is unique and comes only at Boss rank, not " + rank));
        List<CarriedAffix> affixes = Stream.concat(defaults.affixes().stream(), words.affixes().stream()).toList();
        Rank requested = words.rank().orElse(defaults.rank());
        Optional<BossPower> power = words.rank().isPresent() ? words.power() : defaults.power();
        Rank rank = enemy.effectiveRank(requested);
        at.refuse(power.filter(_ -> rank != Rank.BOSS).map(_ -> "'" + at.peek() + "' has no Boss of its own and comes"
                + " as its " + rank + " here, so it takes no boss power"));
        if (rank == Rank.BOSS && !affixes.isEmpty()) {
            throw at.fail("'" + at.peek() + "' comes as a Boss here, and a Boss takes no affix");
        }
        EnemyDefinition authored = enemy.definitionFor(requested);
        EnemyDefinition definition = rank == Rank.BOSS
                ? authored.atPower(power.orElseGet(BossPower::standard), this.catalog) : authored;
        boolean swarm = words.shape().filter(shape -> shape.keyword() == ShapeKeyword.SWARM).isPresent();
        for (CarriedAffix carried : affixes) {
            Affix affix = carried.affix();
            if (swarm && affix.refusedOnSwarm()) {
                throw at.fail("Affix '" + affix.word() + "' acts on what is near it, so it cannot go on a swarm,"
                        + " whose every member would cast it");
            }
            at.refuse(affix.problemWith(definition)
                    .map(problem -> "Affix '" + affix.word() + "' cannot go on '" + at.peek() + "': " + problem));
        }
        at.refuse(words.shape().flatMap(ShapeWords::countProblem));
        SpawnShape spawnShape = words.shape().map(ShapeWords::shape).orElseGet(SpawnShape::normal);
        EnemyDefinition affixed = affixes.isEmpty() ? definition : definition.withAffixes(affixes,
                new AffixContext(rank, spawnShape.healthMultiplier() / definition.healthDivisor()));
        return new EnemySlot(affixed, rank, spawnShape);
    }

    private static Parsed<Optional<RankKeyword.Written>> rank(Cursor at) {
        return at.optional(RankKeyword::read);
    }

    private static Parsed<Optional<ShapeKeyword>> shape(Cursor at) {
        return at.optional(ShapeKeyword::of);
    }

    /** The digits of a count, as written. */
    private static Parsed<Optional<String>> count(Cursor at) {
        return at.optional(token -> Optional.of(token).filter(WaveScript::isCountToken));
    }

    private static boolean isRank(Cursor at) {
        return rank(at).value().isPresent();
    }

    private static boolean isShape(Cursor at) {
        return shape(at).value().isPresent();
    }

    /**
     * What the rules accept next: the kinds of token, and which affixes. {@link Kind#MEMBER_COUNT} stands alone, since
     * a shape that needs one takes nothing else first.
     */
    record NextWords(Set<Kind> kinds, List<Affix> affixes) {

        NextWords {
            kinds = Set.copyOf(kinds);
            affixes = List.copyOf(affixes);
        }

        enum Kind {
            SPACING, GROUP_START, GROUP_END, RANK, SPACER, SHAPE, MEMBER_COUNT, ENEMY, UNIQUE_ENEMY
        }

        boolean accepts(Kind kind) {
            return this.kinds.contains(kind);
        }

        /** This, accepting {@code kind} too. */
        NextWords with(Kind kind) {
            Set<Kind> more = EnumSet.of(kind);
            more.addAll(this.kinds);
            return new NextWords(more, this.affixes);
        }
    }

    /** A script that breaks a rule, at the token {@link Cursor#fail} marks. */
    static final class ScriptFault extends Exception {
        @Serial
        private static final long serialVersionUID = 1L;

        private final transient WaveScript.Fault fault;

        ScriptFault(WaveScript.Fault fault) {
            super(fault.whole());
            this.fault = fault;
        }

        WaveScript.Fault fault() {
            return this.fault;
        }

        GameStartupException asStartupFailure() {
            return new GameStartupException(this.getMessage(), this);
        }
    }

    private record Parsed<T>(T value, Cursor rest) {

        /** An optional production that is not there: nothing read, and the input untouched. */
        static <T> Parsed<Optional<T>> nothing(Cursor at) {
            return new Parsed<>(Optional.empty(), at);
        }
    }

    /**
     * What the brackets round an item give it: the rank it takes unless it names one, with the power written on it, and
     * affixes it carries.
     */
    private record Defaults(Rank rank, Optional<BossPower> power, List<CarriedAffix> affixes) {

        /** The defaults inside a group that {@code words} stand before. */
        Defaults within(Words words) {
            return new Defaults(words.rank().orElse(this.rank), words.rank().isPresent() ? words.power() : this.power,
                    Stream.concat(this.affixes.stream(), words.affixes().stream()).toList());
        }
    }

    /** A group not yet closed, or the script itself: its defaults, how often it repeats, and what it holds so far. */
    private record Group(Defaults defaults, int repeat, List<WaveSlot> slots) {
    }

    /** The groups open at a point of a script, the innermost on top and the script itself at the bottom. */
    private static final class OpenGroups {

        private final Deque<Group> groups = new ArrayDeque<>();

        OpenGroups(Defaults outermost) {
            this.groups.push(new Group(outermost, 1, new ArrayList<>()));
        }

        Defaults defaults() {
            return this.groups.element().defaults();
        }

        boolean isNested() {
            return this.groups.size() > 1;
        }

        boolean canClose() {
            return this.isNested() && !this.groups.element().slots().isEmpty();
        }

        void open(Words words) {
            this.groups.push(new Group(this.defaults().within(words), words.repeatTimes(), new ArrayList<>()));
        }

        /** Repeats the innermost group into the one round it; {@code at} is its closing bracket. */
        Cursor close(Cursor at) throws ScriptFault {
            if (!this.isNested()) {
                throw at.fail("'" + WaveScript.GROUP_END + "' closes no '" + WaveScript.GROUP_START + "'");
            }
            if (!this.canClose()) {
                throw at.fail("Brackets need at least one slot between them");
            }
            Group closed = this.groups.pop();
            this.add(at, closed.slots(), closed.repeat());
            return at.next();
        }

        /** Adds {@code slots}, {@code times} over, to the innermost group; checked before any of them is added. */
        void add(Cursor at, List<WaveSlot> slots, int times) throws ScriptFault {
            List<WaveSlot> into = this.groups.element().slots();
            if (into.size() + (long) slots.size() * times > WaveScript.MAX_SLOTS) {
                throw at.fail("A wave has at most " + WaveScript.MAX_SLOTS + " slots");
            }
            for (int i = 0; i < times; i++) {
                into.addAll(slots);
            }
        }

        /** The script's own slots, once every group is closed. */
        List<WaveSlot> slots() {
            return this.groups.element().slots();
        }
    }

    /** What an item says before the token it spawns or the bracket it opens. */
    private record Words(Optional<Integer> repeat, Optional<Rank> rank, Optional<BossPower> power,
            Optional<ShapeWords> shape, List<CarriedAffix> affixes) {

        static Words none() {
            return new Words(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), List.of());
        }

        int repeatTimes() {
            return this.repeat.orElse(1);
        }
    }

    /** A spawn-type keyword and the digits of the member count written after it, if any. */
    private record ShapeWords(ShapeKeyword keyword, Optional<String> members) {

        boolean awaitsMembers() {
            return this.keyword.takesMemberCount() && this.members.isEmpty();
        }

        /** What is wrong with the member count written, or not written, after the keyword. */
        Optional<String> countProblem() {
            String token = this.keyword.token();
            if (!this.keyword.takesMemberCount()) {
                return this.members.map(_ -> "Spawn type '" + token + "' has a fixed member count and cannot take"
                        + " one; to repeat it, put the count before the keyword, e.g. '3 " + token + " walker'");
            }
            if (this.members.isEmpty()) {
                return Optional.of("Spawn type '" + token + "' needs a member count, e.g. '" + token + " 3 walker'");
            }
            return this.members.filter(digits -> NumberedWord.numberOf(digits)
                            .filter(count -> count >= 1 && count <= SpawnShape.MAX_MEMBERS).isEmpty())
                    .map(digits -> "Spawn type '" + token + "' takes from 1 to " + SpawnShape.MAX_MEMBERS + " members, not "
                            + digits);
        }

        /** The shape, once {@link #countProblem} has found nothing; a fixed-count shape is built from one member. */
        SpawnShape shape() {
            return this.keyword.shape(this.members.flatMap(NumberedWord::numberOf).orElse(1));
        }
    }

    /**
     * A position in the non-blank tokens, each bracket a token of its own; moving it makes a new one.
     *
     * @param marks where in the script each token stands
     */
    private record Cursor(List<String> tokens, List<MatchResult> marks, int index) {

        private static final Pattern TOKEN = Pattern.compile("[()]|[^() ]+");

        static Cursor over(String script) {
            List<MatchResult> marks = TOKEN.matcher(script).results().filter(mark -> !mark.group().isBlank()).toList();
            return new Cursor(marks.stream().map(MatchResult::group).toList(), marks, 0);
        }

        boolean atEnd() {
            return this.index >= this.tokens.size();
        }

        String peek() {
            return this.tokens.get(this.index);
        }

        Cursor next() {
            return new Cursor(this.tokens, this.marks, this.index + 1);
        }

        /** {@code read}'s production at this token, or nothing and this cursor unmoved. */
        <T> Parsed<Optional<T>> optional(Function<String, Optional<T>> read) {
            return this.atEnd() ? Parsed.nothing(this) : read.apply(this.peek())
                    .map(value -> new Parsed<>(Optional.of(value), this.next()))
                    .orElseGet(() -> Parsed.nothing(this));
        }

        /** {@code read}'s production, as many times in a row as it reads one from here. */
        <T> Parsed<List<T>> many(Function<String, Optional<T>> read) {
            List<T> values = this.tokens.subList(this.index, this.tokens.size()).stream().map(read)
                    .takeWhile(Optional::isPresent).flatMap(Optional::stream).toList();
            return new Parsed<>(values, new Cursor(this.tokens, this.marks, this.index + values.size()));
        }

        /** Fails here for {@code reason}, if there is one. */
        void refuse(Optional<String> reason) throws ScriptFault {
            // A lambda cannot throw the checked fault, so the optional is walked as the zero or one reason it holds.
            for (String why : reason.stream().toList()) {
                throw this.fail(why);
            }
        }

        ScriptFault fail(String problem) {
            return this.fail(problem, "");
        }

        /**
         * Names this position and shows the script with it marked, so the fix is a look away; {@code more} is what only the
         * whole message adds to {@code problem}.
         */
        ScriptFault fail(String problem, String more) {
            String message = problem + more;
            String before = String.join(" ", this.tokens.subList(0, Math.min(this.index, this.tokens.size())));
            if (atEnd()) {
                int end = this.marks.isEmpty() ? 0 : this.marks.getLast().end();
                return new ScriptFault(new WaveScript.Fault(problem,
                        "Wave script ends early, in \"" + before + " »«\": " + message + ". " + RULES, end, end));
            }
            String after = String.join(" ", this.tokens.subList(this.index + 1, this.tokens.size()));
            MatchResult mark = this.marks.get(this.index);
            return new ScriptFault(new WaveScript.Fault(problem, "Wave script token " + (this.index + 1) + " '" + peek() + "', in \""
                    + before + " »" + peek() + "« " + after + "\": " + message + ". " + RULES, mark.start(), mark.end()));
        }
    }
}
