package td.enemy;

import td.damage.AttackOrigin;
import td.damage.DamageMix;
import td.damage.DamageUnits;
import td.enemy.MobMoments.Moment;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;

/**
 * The others one mob sends in its place ({@link SendInPlaceAction}), and whether it is away: alive and counted by its
 * round, but nowhere on the board, with nothing on it running, until the last of them has ended or it has crossed from
 * one piece of its course to the next.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobErrand {

    private final boolean sender;
    private final AttackOrigin guard = AttackOrigin.fresh();

    private List<DefinedEnemyMob> sent = List.of();
    /** What is to come of it as it is back, while those it sent fight. */
    private Optional<Homecoming> homecoming = Optional.empty();
    private int ticksLeft;
    private boolean away;

    private MobErrand(boolean sender) {
        this.sender = sender;
    }

    /** The errand of a mob of {@code abilities}, which only some of them may ever begin. */
    static MobErrand of(List<Ability> abilities) {
        return new MobErrand(abilities.stream().anyMatch(ability -> ability.action().sendsInPlace()));
    }

    /** Whether its mob is off the board. */
    public boolean isAway() {
        return this.away;
    }

    /** Those it sent last, in the order they stood, the last to enter the lane first; none before it ever sent any. */
    public List<DefinedEnemyMob> sent() {
        return this.sent;
    }

    /** The damage that reached the health of those it sent last. */
    public DamageMix taken() {
        return this.sent.stream().map(other -> other.appearance().taken()).reduce(DamageMix.none(), DamageMix::plus);
    }

    /** Who each shield it comes back behind is from: one for all, so a new one takes the place of what is left of the last. */
    AttackOrigin guard() {
        return this.guard;
    }

    /** {@code others} were sent in its mob's place, which is away until they have ended and then has {@code back} come of it. */
    void begin(List<DefinedEnemyMob> others, Homecoming back) {
        this.sent = List.copyOf(others);
        this.homecoming = Optional.of(back);
        this.away = true;
    }

    /** It steps off the board for {@code ticks}, and for as long as any it sent still fights. */
    void stepOff(int ticks) {
        this.ticksLeft = ticks;
        this.away = true;
    }

    /**
     * Once per live tick of {@code mob}, before anything else of it: whether it is still away. With its ticks run out and
     * the last of those it sent ended, none of them among {@code listed} alive, it comes back first.
     */
    boolean keepsAway(DefinedEnemyMob mob, EnemyRegistry listed, int gameTime) {
        if (this.away) {
            this.ticksLeft = Math.max(0, this.ticksLeft - 1);
            this.away = this.ticksLeft > 0 || this.homecoming.isPresent() && this.anyStillFights(listed);
            if (!this.away) {
                this.comeBack(mob, gameTime);
            }
        }
        return this.away;
    }

    private boolean anyStillFights(EnemyRegistry listed) {
        List<EnemyMob> all = List.of(listed.getEnemies());
        return this.sent.stream().anyMatch(other -> !other.isDead() && all.contains(other));
    }

    private void comeBack(DefinedEnemyMob mob, int gameTime) {
        Optional<Homecoming> due = this.homecoming;
        this.homecoming = Optional.empty();
        mob.moments().record(Moment.CAME_BACK, gameTime);
        due.ifPresent(back -> back.welcome(mob, this, gameTime));
    }

    /** What its mob's sheet says of it, if it is one that sends others. */
    Optional<TraitEntry> entry() {
        if (!this.sender) {
            return Optional.empty();
        }
        TermText rule = TermText.of("while those it sent in its place fight, nothing reaches it and nothing on it runs");
        if (!this.away) {
            return Optional.of(TraitEntry.of(TraitTerm.STEPPED_BACK, rule).asDormant());
        }
        DamageMix taken = this.taken();
        return Optional.of(TraitEntry.of(TraitTerm.STEPPED_BACK, rule.plus("; they have taken " + points(taken.physical())
                + " physical and " + points(taken.magic()) + " magic damage")));
    }

    private static String points(long units) {
        return TermNumbers.number((float) (units / DamageUnits.PER_POINT));
    }
}
