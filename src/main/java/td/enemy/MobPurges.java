package td.enemy;

import td.damage.AttackOrigin;
import td.effect.EffectKind;
import td.path.Vec2;
import td.util.ThreadConfined;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** What the {@link PurgeAction purges} of one mob have lifted off it. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobPurges {

    /** How many of the last ones are kept: more than a fight a defence can win is long enough for. */
    private static final int KEPT = 64;

    private final Deque<Purge> purges = new ArrayDeque<>();

    /**
     * One purge.
     *
     * @param at     where the mob stood
     * @param lifted what it lifted, in that order
     * @param missed how many more it would have
     */
    public record Purge(int tick, Vec2 at, List<EffectKind> lifted, int missed) {
    }

    /** {@code mob}, whose purges these are, purges itself as {@code purging} says; its heal comes from {@code source}. */
    void purge(DefinedEnemyMob mob, PurgeAction purging, AttackOrigin source, int gameTime) {
        int most = purging.liftsIn(mob.appearance().phase().reached());
        List<EffectKind> lifted = PurgeAction.LIFTS.findsIn(mob.activeEffectKinds()).stream().limit(most).toList();
        lifted.forEach(_ -> mob.lift(PurgeAction.LIFTS));
        int missed = most - lifted.size();
        if (missed > 0) {
            mob.applyEffect(purging.heal().part((float) missed / most).sizedFor(mob.getMaxHealthPoints(), 0f)
                    .toEffect(_ -> {
                    }).from(source));
        }
        if (this.purges.size() == KEPT) {
            this.purges.removeFirst();
        }
        this.purges.addLast(new Purge(gameTime, new Vec2(mob.getX(), mob.getY()), lifted, missed));
    }

    /** The last of them, the oldest first. */
    public List<Purge> all() {
        return List.copyOf(this.purges);
    }
}
