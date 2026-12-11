package td.enemy;

import td.path.Vec2;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The signals of one mob: whose turn it is, the last one sent, and where
 * each arm it lost fell. A turn is taken as the cast is called for, so a signal whose cast is broken does not come later.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobSignals implements MobMechanic {

    private final SignalRule rule;
    /** Replaced whole as it loses an arm, so the frame build reads it as it is without a copy. */
    private List<LostArm> lost = List.of();

    private OptionalInt turn = OptionalInt.empty();
    private Optional<Sent> last = Optional.empty();

    MobSignals(SignalRule rule) {
        this.rule = rule;
    }

    /** A signal its arm {@code arm} sent out of {@code from} on {@code tick}, {@code abroad} if not to its mob alone. */
    public record Sent(int arm, Vec2 from, int tick, boolean abroad) {
    }

    /** An arm its mob lost at ({@code x}, {@code y}) on {@code tick}. */
    public record LostArm(double x, double y, int tick) {
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        int gone = this.rule.firstLeft(mob.stats().phase());
        if (this.lost.size() < gone) {
            List<LostArm> more = new ArrayList<>(this.lost);
            while (more.size() < gone) {
                more.add(new LostArm(mob.getX(), mob.getY(), gameTime));
            }
            this.lost = List.copyOf(more);
        }
    }

    /** A cast of a signal is called for: the next arm takes its turn. */
    void takeTurn() {
        this.turn = OptionalInt.of(this.next());
    }

    /** A signal is sent by {@code cast}, with the arm whose turn it is unless its mob lost that. */
    void send(MobAbilityContext cast) {
        this.turn.stream().filter(arm -> arm >= this.lost.size()).forEach(arm -> {
            DefinedEnemyMob caster = cast.caster();
            AbilityExecutor.execute(this.rule.arms().get(arm), cast);
            this.last = Optional.of(new Sent(arm, new Vec2(caster.getX(), caster.getY()), cast.gameTime(), !caster.inDaylight()));
        });
    }

    /** The arm whose turn it is, its cast running or its signal sent last; empty before the first. */
    public OptionalInt turn() {
        return this.turn;
    }

    /** The arm that signals next once {@link #turn} has. */
    public int next() {
        return this.rule.after(this.turn, this.lost.size());
    }

    /** The last signal it sent. */
    public Optional<Sent> last() {
        return this.last;
    }

    /** How many of its arms it has still. */
    public int left() {
        return this.rule.arms().size() - this.lost.size();
    }

    /** The arms it lost, its first first. */
    public List<LostArm> lost() {
        return this.lost;
    }
}
