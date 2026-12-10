package td.enemy;

import td.damage.AttackOrigin;
import td.damage.Damage;
import td.damage.DamageMix;
import td.damage.DamageUnits;
import td.effect.ShieldTemplate;
import td.enemy.MobMoments.Moment;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.ThreadConfined;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * The others one mob sends in its place ({@link SendInPlaceAction}), and whether it is away on account of them: alive
 * and counted by its round, but nowhere on the board, with nothing on it running, until the last of them has ended.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobErrand {

    private final boolean sender;
    /** One for all its returns, so a new shield takes the place of what is left of the last. */
    private final AttackOrigin guard = AttackOrigin.fresh();

    private List<DefinedEnemyMob> sent = List.of();
    private float shieldShare;
    private boolean away;

    private MobErrand(boolean sender) {
        this.sender = sender;
    }

    /** The errand of a mob of {@code abilities}, which only some of them may ever begin. */
    static MobErrand of(List<Ability> abilities) {
        return new MobErrand(abilities.stream().anyMatch(ability -> ability.action().sendsInPlace()));
    }

    /** Whether its mob is off the board until those it sent have ended. */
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

    /** {@code others} were sent in its mob's place, which comes back behind at most {@code share} of its health as a shield. */
    void begin(List<DefinedEnemyMob> others, float share) {
        this.sent = List.copyOf(others);
        this.shieldShare = share;
        this.away = true;
    }

    /**
     * Once per live tick of {@code mob}, before anything else of it: whether it is still away. With the last of those it
     * sent ended, none of them among {@code listed} alive, it comes back first.
     */
    boolean keepsAway(DefinedEnemyMob mob, EnemyRegistry listed, int gameTime) {
        if (this.away) {
            List<EnemyMob> all = List.of(listed.getEnemies());
            this.away = this.sent.stream().anyMatch(other -> !other.isDead() && all.contains(other));
            if (!this.away) {
                this.comeBack(mob, gameTime);
            }
        }
        return this.away;
    }

    private void comeBack(DefinedEnemyMob mob, int gameTime) {
        this.lastToEnd(gameTime).ifPresent(last ->
                mob.shoveAlong(Math.max(0, mob.distanceToExit() - last.distanceToExit())));
        mob.moments().record(Moment.CAME_BACK, gameTime);
        DamageMix taken = this.taken();
        float share = this.shieldShare * taken.lean(taken.dominant());
        if (share > 0f) {
            mob.applyEffect(ShieldTemplate.ofHealthUntilBroken(share, taken.dominant())
                    .sizedFor(mob.getMaxHealthPoints(), 0f).toEffect(MobErrand::creditNoOne).from(this.guard));
        }
    }

    /** Of two that ended on one tick, the one further along. */
    private Optional<DefinedEnemyMob> lastToEnd(int gameTime) {
        return this.sent.stream().filter(DefinedEnemyMob::isDead).min(Comparator
                .comparingInt((DefinedEnemyMob other) -> other.moments().ticksSince(Moment.DEATH, gameTime).orElse(0))
                .thenComparingDouble(DefinedEnemyMob::distanceToExit));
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

    /** A shield deals no damage, so this sink is never invoked. */
    private static void creditNoOne(Damage damage) {
    }
}
