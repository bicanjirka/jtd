package td.tower;

import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.IceKind;
import td.enemy.EnemyMob;
import td.enemy.HeldEffects;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The freezes one tower landed that still hold, each watched for the tick it ends, so what rides that tower's ice acts
 * on its own ice alone, never on a freeze another tower made. A freeze is told from the next by its sink, so one that
 * ends as another source freezes the enemy again ends all the same. A tower holds one ledger of its own as fight state.
 *
 * @param <T> what the tower keeps of the hit that froze, for what the ice does as it ends
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class IceLedger<T> {

    private final List<Held<T>> held = new ArrayList<>();

    /** The ice {@code enemy} is frozen in, if it is frozen. */
    public static Optional<IceKind> iceOn(HeldEffects enemy) {
        return enemy.activeEffect(EffectKind.FREEZE).map(Effect::ice);
    }

    /**
     * A hit of the tower's that brings {@code ice}, kept as {@code made}, just landed on {@code target}, which was in
     * {@code iceBefore}: holds the freeze if the hit made one, and answers whether it is a new freeze. A stronger ice
     * of the tower's taking over a freeze held already is held as the tower's own from then on, and is no new freeze.
     */
    public boolean froze(EnemyMob target, IceKind ice, Optional<IceKind> iceBefore, T made) {
        Optional<Effect> after = target.activeEffect(EffectKind.FREEZE);
        if (iceBefore.isEmpty()) {
            after.ifPresent(freeze -> this.hold(new Freeze<>(target, freeze.ice(), made), freeze.sink()));
            return after.isPresent();
        }
        iceBefore.filter(before -> before != ice).flatMap(_ -> after).filter(freeze -> freeze.ice() == ice)
                .ifPresent(freeze -> this.hold(new Freeze<>(target, ice, made), freeze.sink()));
        return false;
    }

    private void hold(Freeze<T> freeze, DamageSink sink) {
        this.held.removeIf(other -> other.freeze().enemy() == freeze.enemy());
        this.held.add(new Held<>(freeze, sink));
    }

    /** The enemies whose freeze the tower landed still holds them, alive. */
    public List<EnemyMob> holding() {
        return this.held.stream().map(held -> held.freeze().enemy()).filter(enemy -> !enemy.isDead()).toList();
    }

    /** The freezes that ended since the last call, by a thaw or by death, in the order the tower landed them. */
    public List<Freeze<T>> settle() {
        List<Freeze<T>> ended = new ArrayList<>();
        this.held.removeIf(held -> {
            if (held.isOver()) {
                ended.add(held.freeze());
                return true;
            }
            return false;
        });
        return ended;
    }

    /**
     * A freeze the tower landed.
     *
     * @param enemy whom it holds
     * @param ice   the ice it is made of
     * @param made  what the tower kept of the hit that froze
     */
    public record Freeze<T>(EnemyMob enemy, IceKind ice, T made) {
    }

    /** A freeze the tower landed, and the sink of the freeze on the enemy that is its own. */
    private record Held<T>(Freeze<T> freeze, DamageSink sink) {

        /** Whether its enemy is dead or no longer held by this very freeze, whatever other ice holds it now. */
        boolean isOver() {
            EnemyMob enemy = this.freeze.enemy();
            return enemy.isDead()
                    || enemy.activeEffect(EffectKind.FREEZE).filter(on -> on.sink() == this.sink).isEmpty();
        }
    }
}
