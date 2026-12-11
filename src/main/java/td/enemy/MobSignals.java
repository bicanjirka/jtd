package td.enemy;

import td.path.Vec2;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The signals of one mob whose ability sends {@link SignalAction} ones: whose turn it is, the last one sent, and where
 * each arm it lost fell. A turn is taken as the cast is called for, so a signal whose cast is broken does not come later.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobSignals {

    private final Optional<SignalAction> rule;
    private final List<LostArm> lost = new ArrayList<>();

    private int turn = -1;
    private Optional<Sent> last = Optional.empty();

    private MobSignals(Optional<SignalAction> rule) {
        this.rule = rule;
    }

    /** A signal its arm {@code arm} sent out of {@code from} on {@code tick}, {@code abroad} if not to its mob alone. */
    public record Sent(int arm, Vec2 from, int tick, boolean abroad) {
    }

    /** An arm its mob lost at ({@code x}, {@code y}) on {@code tick}. */
    public record LostArm(double x, double y, int tick) {
    }

    /** The signals a mob of {@code abilities} sends: those one of them does, if any. */
    static MobSignals of(List<Ability> abilities) {
        return new MobSignals(abilities.stream().map(Ability::action).filter(SignalAction.class::isInstance)
                .map(SignalAction.class::cast).findFirst());
    }

    /** Once per tick of {@code mob}, before its abilities. */
    void follow(DefinedEnemyMob mob, int gameTime) {
        if (this.rule.isEmpty()) {
            return;
        }
        int gone = this.rule.get().firstLeft(mob.appearance().phase().reached());
        while (this.lost.size() < gone) {
            this.lost.add(new LostArm(mob.getX(), mob.getY(), gameTime));
        }
    }

    /** A cast of {@code action} is called for: where it signals, the next arm takes its turn. */
    void calledFor(AbilityAction action) {
        if (action.signals()) {
            this.turn = this.next();
        }
    }

    /** {@code caster} sends {@code signal} through {@code actions}, with the arm whose turn it is unless it lost that. */
    void send(SignalAction signal, AbilityActions actions, DefinedEnemyMob caster, int gameTime) {
        if (this.turn < this.lost.size()) {
            return;
        }
        AbilityExecutor.execute(signal.arms().get(this.turn), actions);
        this.last = Optional.of(new Sent(this.turn, new Vec2(caster.getX(), caster.getY()), gameTime, !caster.inDaylight()));
    }

    /** The arm whose turn it is, its cast running or its signal sent last; -1 before the first. */
    public int turn() {
        return this.turn;
    }

    /** The arm that signals next once {@link #turn} has, 0 for one that signals not at all. */
    public int next() {
        return this.rule.map(signal -> signal.after(this.turn, this.lost.size())).orElse(0);
    }

    /** The last signal it sent. */
    public Optional<Sent> last() {
        return this.last;
    }

    /** The arms it lost, its first first. */
    public List<LostArm> lost() {
        return List.copyOf(this.lost);
    }
}
