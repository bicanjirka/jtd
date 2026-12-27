package td.enemy;

import td.effect.ActiveEffects;
import td.effect.EffectKind;
import td.effect.EffectTransitions;
import td.util.ThreadConfined;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * The tick each {@link Moment} last happened to one mob, when each effect kind was last gained or lost or gained a
 * stack, its last cast, its last strike at the towers and what it is casting now, and how much of its shield the last
 * hit on one took. A moment that happens where no game time is known (a hit lands from another phase of the tick) is marked
 * pending and stamped by the next {@link #capturePending}. So is a death: a tower can kill a mob after the mob's own
 * tick ran, and what fires on death reads the stamp on the tick it is made, so it fires exactly once and never during
 * the fade. Until then the death moment is empty, like any moment that hasn't happened.
 * <p>
 * The mob hands this part out as it is: readers outside the package see only its queries, which the frame build makes
 * for every kind of every enemy, so each takes its window and builds no answer outside it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobMoments {

    /** How many of its last ticks it remembers the effects of. */
    public static final int TICKS_REMEMBERED = MobPast.TICKS;

    private static final EffectKind[] KINDS = EffectKind.values();

    private final Map<Moment, Integer> lastTick = new EnumMap<>(Moment.class);
    private final Set<Moment> pending = EnumSet.noneOf(Moment.class);
    private final EffectTransitions effects = new EffectTransitions();
    private final Map<EffectKind, Integer> stackGainedTick = new EnumMap<>(EffectKind.class);
    // By kind ordinal, the stacks each kind had at the last look; 0 for one that was not active.
    private final int[] seenStacks = new int[EffectKind.values().length];
    private final MobPast past;
    private final MobCasting casting = new MobCasting();

    // Null until the first cast; never exposed as null.
    private AbilityCast lastAbilityCast;
    // Null until the first; never exposed as null.
    private AbilityCast lastStrike;
    private ShieldHit lastShieldHit = ShieldHit.none();
    private int ticksInPhase;
    private boolean wasHidden;

    MobMoments(MobPast past) {
        this.past = past;
    }

    /** What it is casting and how its last cast ended. */
    public MobCasting casting() {
        return this.casting;
    }

    void markPending(Moment moment) {
        this.pending.add(moment);
    }

    void capturePending(int gameTime) {
        for (Moment moment : this.pending) {
            this.lastTick.put(moment, gameTime);
        }
        this.pending.clear();
    }

    void record(Moment moment, int gameTime) {
        if (moment == Moment.PHASE_BEGAN) {
            this.ticksInPhase = 0;
        }
        this.lastTick.put(moment, gameTime);
    }

    void recordAbilityCast(AbilityCast cast) {
        this.lastAbilityCast = cast;
        if (cast.family() == CastFamily.HEX) {
            this.lastStrike = cast;
        }
    }

    /** Takes over the last casts of {@code replaced}, the caster this mob replaces, so they show on the replacement. */
    void inherit(MobMoments replaced) {
        this.lastAbilityCast = replaced.lastAbilityCast;
        this.lastStrike = replaced.lastStrike;
    }

    void recordShieldHit(ShieldHit hit) {
        this.lastShieldHit = hit;
    }

    /**
     * Stamps every kind gained or lost, and every kind whose stacks rose, and remembers which are active, since the last
     * call; once per live tick, after expired effects are gone.
     */
    void observeEffects(ActiveEffects live, int gameTime) {
        Set<EffectKind> nowActive = live.activeKinds();
        this.effects.observe(nowActive, gameTime);
        for (int i = 0; i < KINDS.length; i++) {
            int stacks = nowActive.contains(KINDS[i]) ? live.stacks(KINDS[i]) : 0;
            if (stacks > this.seenStacks[i]) {
                this.stackGainedTick.put(KINDS[i], gameTime);
            }
            this.seenStacks[i] = stacks;
        }
        this.past.addEffects(nowActive);
        this.ticksInPhase++;
    }

    /** Stamps that it can be aimed at again, whether something shows it or its hiding is over; once per live tick, after its effects. */
    void observeHiding(boolean hidden, int gameTime) {
        if (this.wasHidden && !hidden) {
            this.lastTick.put(Moment.UNHIDDEN, gameTime);
        }
        this.wasHidden = hidden;
    }

    /** The kinds it had at the last {@link #observeEffects}. */
    Set<EffectKind> lastObserved() {
        return this.effects.lastActive();
    }

    /** Whether it had {@code kind} as its last tick began: what an ability gave or took since is not in it yet. */
    public boolean hadAsItsTickBegan(EffectKind kind) {
        return this.effects.wasActive(kind);
    }

    /** What it remembers of its last ticks. */
    MobPast past() {
        return this.past;
    }

    /** How many live ticks the phase of its fight that began last has run. */
    int ticksInPhase() {
        return this.ticksInPhase;
    }

    /** {@code kinds} ordered by the tick each was last gained, oldest first, ties in kind order. */
    List<EffectKind> inGainedOrder(Collection<EffectKind> kinds) {
        return this.effects.inGainedOrder(kinds);
    }

    /** Empty if it never happened, or is still pending. */
    public OptionalInt ticksSince(Moment moment, int gameTime) {
        Integer tick = this.lastTick.get(moment);
        return tick == null ? OptionalInt.empty() : OptionalInt.of(gameTime - tick);
    }

    /** Whether {@code moment} ever came, one that is still pending aside. */
    boolean hasHappened(Moment moment) {
        return this.lastTick.containsKey(moment);
    }

    /**
     * Whether {@code moment} came no earlier than the tick {@code since} last came; whether it ever came, if {@code since}
     * never did.
     */
    boolean cameSince(Moment moment, Moment since) {
        Integer tick = this.lastTick.get(moment);
        Integer from = this.lastTick.get(since);
        return tick != null && (from == null || tick >= from);
    }

    /** Whether {@code moment} came, or was captured, on this very tick. */
    boolean isNow(Moment moment, int gameTime) {
        Integer tick = this.lastTick.get(moment);
        return tick != null && tick == gameTime;
    }

    /** Empty if {@code kind} was never gained. */
    public OptionalInt ticksSinceEffectGained(EffectKind kind, int gameTime) {
        return this.effects.ticksSinceGained(kind, gameTime);
    }

    /** Empty if {@code kind} never gained a stack; a kind gained with stacks gained them then. */
    public OptionalInt ticksSinceStackGained(EffectKind kind, int gameTime) {
        Integer tick = this.stackGainedTick.get(kind);
        return tick == null ? OptionalInt.empty() : OptionalInt.of(gameTime - tick);
    }

    ShieldHit lastShieldHit() {
        return this.lastShieldHit;
    }

    /** How long ago {@code kind} was last lost, if no more than {@code ticks} ago. */
    public OptionalInt effectLostWithin(EffectKind kind, int gameTime, int ticks) {
        return this.effects.lostWithin(kind, gameTime, ticks);
    }

    public Optional<AbilityCast> lastAbilityCast() {
        return Optional.ofNullable(this.lastAbilityCast);
    }

    /** Its last strike at the towers, whatever it cast since, if no more than {@code ticks} before {@code gameTime}. */
    public Optional<AbilityCast> strikeWithin(int gameTime, int ticks) {
        AbilityCast strike = this.lastStrike;
        return strike != null && gameTime - strike.tick() <= ticks ? Optional.of(strike) : Optional.empty();
    }

    /**
     * What can happen to a mob at a tick. One that comes outside the mob's own tick is {@link #markPending pending} until
     * that next runs.
     */
    public enum Moment {
        DAMAGE_TAKEN,
        CRITICAL_HIT,
        DODGE,
        /** Health was turned back at once. */
        REWIND,
        /** A hit landed on a shield. */
        SHIELD_HIT,
        /** A hit broke the last shield it met; running out of time isn't breaking. */
        SHIELD_BROKEN,
        /**
         * Recorded once: a dead mob takes no further hits. Stamped on the tick after it, so the fade follows the
         * simulation clock rather than the repaint rate.
         */
        DEATH,
        /** A phase of its fight began, its first as it entered. */
        PHASE_BEGAN,
        /** It had lost one more tenth of its health than it ever had. */
        TENTH_LOST,
        /** The last of its candles lit. */
        CANDLES_LIT,
        /** It was hidden, and towers can aim at it again. */
        UNHIDDEN,
        /** One it called was killed; only for a mob one of whose traits counts them. */
        CALLED_FELL,
        /** Never stamped on a mob that came from a wave. */
        ABILITY_SPAWN,
        /** It came back from where it was away. */
        CAME_BACK,
        /** It came half way along a piece of its course, or back on the board further along one than that. */
        HALF_WAY,
        /** It came to the end of a piece of its course and steps off the board, standing where the next begins. */
        CROSSED,
        /** It caught the shadow it chases. */
        SHADOW_CAUGHT,
        /** The shadow it chases came to the lap's end. */
        SHADOW_LOST,
        /** An ally's gust carried it along its path; stamped on the caster's tick. */
        SHOVED,
        /** Time was turned back for it: it went back to where it stood; stamped on the caster's tick. */
        TURNED_BACK,
        /** It stands again for one that fell, as time was turned back. */
        ROSE,
        /** The last of its kin it had seen alive fell; stamped by the rule that calls that kin back. */
        KIN_FELL,
        /** It came out of what it lay sealed in. */
        HATCHED,
        /** Its lane turned over and it turned about where it stood; the one that turned it, as it did. */
        TURNED_ABOUT,
        /** It came to the place a rule of its fight had it walk on to, and stands there. */
        STOOD
    }
}
