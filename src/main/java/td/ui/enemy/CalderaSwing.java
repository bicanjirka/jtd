package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobAppearance;
import td.enemy.MobMoments;
import td.ui.enemy.CalderaPoses.Crust;
import td.util.ThreadConfined;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.Optional;

/**
 * How the Caldera's plates of crust swing: what opens them flings them wide and lets them fall shut under their own
 * weight, and what keeps coming back holds them about half open. Worked out anew each frame from the cold of the last
 * ticks, so it swings on from wherever it is.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class CalderaSwing {

    private static final float CHILLED_OPEN = 0.46f;
    /** How hard they are pulled open for each bit short of it, by cold that comes anew and by cold that keeps coming back. */
    private static final float FLUNG = 0.12f;
    private static final float EASED = 0.04f;
    /** How much of its speed a swing loses each tick: as they open, as they are let go while opening, and as they fall. */
    private static final float OPENING_DRAG = 0.4f;
    private static final float LET_GO_DRAG = 0.6f;
    private static final float FALLING_DRAG = 0.15f;
    private static final float WEIGHT = 0.009f;
    private static final float FROSTS = 0.2f;
    /** Let go from wider than this, they slam. */
    private static final float SLAMS_FROM = 0.9f;

    /**
     * The swing last worked out, which the frame build reads again for the rest of its tick: the cold it replays only
     * changes as a tick runs.
     */
    private static volatile Optional<Kept> kept = Optional.empty();

    /** By state of the crust, the ticks since it was last that cold or colder. */
    private final int[] since = new int[Crust.values().length];

    private Crust was = Crust.WARM;
    private float open;
    private float openBefore;
    private float speed;
    private float widest;
    private float pull = EASED;
    private float cold;
    private float coldBefore;
    private boolean shut;
    private int sinceFlash = MobMoments.TICKS_REMEMBERED;

    private CalderaSwing() {
        Arrays.fill(this.since, CalderaPoses.CALM_TICKS);
    }

    /** The swing of {@code mob} after tick {@code gameTime}. */
    static CalderaSwing of(DefinedEnemyMob mob, int gameTime) {
        Optional<Kept> last = kept;
        if (last.isPresent() && last.get().tick() == gameTime && last.get().mob().get() == mob) {
            return last.get().swing();
        }
        CalderaSwing swing = of(mob.appearance());
        kept = Optional.of(new Kept(new WeakReference<>(mob), gameTime, swing));
        return swing;
    }

    private static CalderaSwing of(MobAppearance seen) {
        CalderaSwing swing = new CalderaSwing();
        int oldest = MobMoments.TICKS_REMEMBERED - 1;
        // Where they stood before what is remembered is not known: the mean of its first ticks comes near it.
        float sum = 0f;
        for (int back = oldest; back > oldest - CalderaPoses.CALM_TICKS; back--) {
            Crust now = CalderaPoses.crustBefore(seen, back);
            sum += openIn(now);
            swing.count(now);
        }
        swing.open = sum / CalderaPoses.CALM_TICKS;
        swing.widest = swing.open;
        swing.cold = coldIn(swing.worn());
        for (int back = oldest - CalderaPoses.CALM_TICKS; back >= 0; back--) {
            swing.tick(CalderaPoses.crustBefore(seen, back));
        }
        return swing;
    }

    /** How far open they stand, {@code into} of the way into the last tick. */
    float open(float into) {
        return this.openBefore + (this.open - this.openBefore) * into;
    }

    /** How frosted they are, {@code into} of the way into the last tick. */
    float cold(float into) {
        return this.coldBefore + (this.cold - this.coldBefore) * into;
    }

    /** Whether they last slammed shut, rather than burst open. */
    boolean shut() {
        return this.shut;
    }

    /** The ticks since they last burst open or slammed shut; many if that is long ago. */
    int sinceFlash() {
        return this.sinceFlash;
    }

    private void tick(Crust now) {
        this.openBefore = this.open;
        this.coldBefore = this.cold;
        this.sinceFlash++;
        if (now.compareTo(this.was) > 0) {
            boolean isNew = this.since[now.ordinal()] >= CalderaPoses.CALM_TICKS;
            this.pull = isNew ? FLUNG : EASED;
            if (isNew) {
                this.flash(false);
            }
        }
        this.count(now);
        float goal = openIn(now);
        if (this.open < goal) {
            this.speed += this.pull * (goal - this.open) - OPENING_DRAG * this.speed;
            this.open += this.speed;
            this.widest = Math.max(this.widest, this.open);
        } else if (this.open > goal) {
            this.fall(goal);
        }
        this.cold += (coldIn(this.worn()) - this.cold) * FROSTS;
    }

    private void fall(float goal) {
        this.speed = this.speed * (1f - (this.speed > 0f ? LET_GO_DRAG : FALLING_DRAG)) - WEIGHT;
        this.open += this.speed;
        this.widest = Math.max(this.widest, this.open);
        if (this.open <= goal) {
            if (this.widest > SLAMS_FROM && goal < SLAMS_FROM) {
                this.flash(true);
            }
            this.open = goal;
            this.speed = 0f;
            this.widest = goal;
        }
    }

    private void count(Crust now) {
        for (Crust crust : Crust.values()) {
            this.since[crust.ordinal()] = now.compareTo(crust) >= 0 ? 0 : this.since[crust.ordinal()] + 1;
        }
        this.was = now;
    }

    private void flash(boolean shut) {
        this.shut = shut;
        this.sinceFlash = 0;
    }

    /** The coldest its crust has been of late, as {@link CalderaPoses} has the body. */
    Crust worn() {
        return this.since[Crust.FROZEN.ordinal()] < CalderaPoses.CALM_TICKS ? Crust.FROZEN
                : this.since[Crust.CHILLED.ordinal()] < CalderaPoses.CALM_TICKS ? Crust.CHILLED : Crust.WARM;
    }

    private static float openIn(Crust state) {
        return switch (state) {
            case WARM -> 0f;
            case CHILLED -> CHILLED_OPEN;
            case FROZEN -> 1f;
        };
    }

    private static float coldIn(Crust state) {
        return state == Crust.WARM ? 0f : 1f;
    }

    private record Kept(WeakReference<DefinedEnemyMob> mob, int tick, CalderaSwing swing) {
    }
}
