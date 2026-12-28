package td;

import td.effect.Effect;
import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobPhase;
import td.level.LevelDefinition;
import td.util.TickRate;
import td.util.TickSpeed;
import td.wave.RoundDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * A real play of a boss whose moments are brought about by hand: it is worn down, laid under effects and felled at set
 * times. It prints how each body of a boss's fight stands whenever that changes: its phase, what it winds up, its end and
 * the standstill, to be read beside the list of what was heard.
 */
public abstract class PlayedBoss extends PlayedTowers {

    /** What was last printed of each body, by its id. */
    private final Map<Long, String> told = new TreeMap<>();
    private boolean still;

    /**
     * @param overAt when it ends, in seconds
     * @param lanes  what comes on the usual level, a wave script a lane
     */
    protected PlayedBoss(TickSpeed speed, double overAt, String... lanes) {
        super(speed, overAt, lanes);
    }

    /** @param overAt when it ends, in seconds */
    protected PlayedBoss(TickSpeed speed, double overAt, LevelDefinition level) {
        super(speed, overAt, level);
    }

    /**
     * The level called {@code name}, which alone knows its own boss, with one round on the lanes of its last: {@code lanes},
     * a wave script for each lane open then.
     */
    protected static LevelDefinition level(String name, String... lanes) {
        LevelDefinition whole = PlayScripts.level(name);
        return whole.fromRound(whole.rounds().size()).withRounds(List.of(RoundDefinition.of(lanes)));
    }

    protected static int ticks(double seconds) {
        return (int) Math.round(seconds * TickRate.TICKS_PER_SECOND);
    }

    /** Lays {@code effect} on every living enemy of the kind {@code body}, which may be immune to it. */
    protected final void afflict(double at, BodyArchetype body, Effect effect) {
        this.plan(at, "every " + body + " is given " + effect.kind(), () -> this.living(body).forEach(mob -> mob.applyEffect(effect)));
    }

    /** Brings down the living enemy of the kind {@code body} that came first. */
    protected final void fellOne(double at, BodyArchetype body) {
        this.plan(at, "one " + body + " falls", () -> this.living(body).findFirst().ifPresent(PlayedTowers::bringDown));
    }

    /**
     * Hurts every living enemy of the kind {@code body} until it has {@code share} of its full health less than it has as
     * this begins, through whatever shields it: for a blow that must land though nobody knows what the enemy has healed.
     */
    protected final void wear(double at, BodyArchetype body, double share) {
        this.plan(at, "every " + body + " loses " + share + " of its health", () -> this.living(body)
                .forEach(mob -> this.hurtBelow(mob, mob.getHealthFraction() - share)));
    }

    @Override
    protected final void tellMore() {
        List<DefinedEnemyMob> bodies = new ArrayList<>();
        this.listed().filter(mob -> mob.hasEntered() && mob.appearance().fight().isABoss()).forEach(bodies::add);
        bodies.forEach(this::tellBody);
        boolean now = this.standsStill();
        if (now != this.still) {
            this.still = now;
            this.tell("  the game " + (now ? "stands still" : "goes on"));
        }
    }

    private void tellBody(DefinedEnemyMob mob) {
        MobPhase phase = mob.appearance().phase();
        String now = mob.isDead() ? "is " + mob.fate()
                : "in phase " + phase.shown() + Optional.of(mob.moments().casting()).flatMap(casting -> casting.windUp())
                .map(cast -> ", winds up " + cast.family()).orElse("");
        if (!now.equals(this.told.put(mob.id(), now))) {
            this.tell("  " + mob.definition().archetype() + " " + mob.id() + " " + now);
        }
    }
}
