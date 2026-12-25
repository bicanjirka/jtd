package td.tower.ability;

import td.util.ThreadConfined;

/**
 * One cooldown running. It lives with the mechanic that brought the spell, so a mechanic renewed for a new wave starts it
 * over: no cooldown outlives a wave, so a round never opens with a spell another round earned, and a save holds none.
 * It stands until it is run for the first time: part way down for a round that opens, so a short round sees its spell too,
 * and else at its whole length, as after a cast, so buying its node again in a round brings no cast sooner.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class SpellCooldown {

    /** The share of its length left as a round opens. */
    private static final float LEFT_AS_A_ROUND_OPENS = 0.5f;

    private final Cooldown cooldown;
    private AbilityState.Cooling state;
    private boolean started;
    private boolean opensRound;
    private boolean castBefore;

    public SpellCooldown(Cooldown cooldown) {
        this.cooldown = cooldown;
        this.state = new AbilityState.Cooling(cooldown, cooldown.ticks(), cooldown.ticks(), 0);
    }

    /** How it stands. */
    public AbilityState.Cooling state() {
        return this.state;
    }

    /** Whether it is over. */
    public boolean isReady() {
        return this.state.isReady();
    }

    /** The tick it ended on; 0 while it runs or stands. */
    public int readySince() {
        return this.state.readySince();
    }

    /** It is held as a round opens: not started and never cast yet, it starts part way down. */
    public void openRound() {
        this.opensRound = !this.castBefore;
    }

    /** A tick on which nothing runs: one not started stands where it would start, its length {@code cutTicks} less. */
    public void stand(int cutTicks) {
        if (this.started) {
            return;
        }
        int total = Math.max(1, this.cooldown.ticks() - cutTicks);
        int left = this.opensRound ? Math.max(1, Math.round(total * LEFT_AS_A_ROUND_OPENS)) : total;
        if (this.state.totalTicks() != total || this.state.remainingTicks() != left) {
            this.state = new AbilityState.Cooling(this.cooldown, total, left, 0);
        }
    }

    /**
     * A tick on which it runs, at {@code gameTime}: one not started starts, {@code cutTicks} shorter, and counts from the
     * next tick; the cut is taken only here, so it is taken once.
     */
    public void run(int cutTicks, int gameTime) {
        if (this.started) {
            this.takeOff(1, gameTime);
        } else {
            this.stand(cutTicks);
            this.started = true;
        }
    }

    /** The tower's work takes {@code ticks} off, at {@code gameTime}; nothing while it stands or once it is over. */
    public void shorten(int ticks, int gameTime) {
        if (this.started) {
            this.takeOff(ticks, gameTime);
        }
    }

    private void takeOff(int ticks, int gameTime) {
        AbilityState.Cooling now = this.state;
        if (now.isReady()) {
            return;
        }
        int left = Math.max(0, now.remainingTicks() - ticks);
        this.state = new AbilityState.Cooling(this.cooldown, now.totalTicks(), left, left == 0 ? gameTime : 0);
    }

    /**
     * The player's cast took: it stands at its whole length and starts with the next run. Only the tower's cooldowns
     * call it, which remember what the player casts: Checkstyle rejects a call from anywhere else.
     */
    public void castTook() {
        this.started = false;
        this.opensRound = false;
        this.castBefore = true;
        this.state = new AbilityState.Cooling(this.cooldown, this.cooldown.ticks(), this.cooldown.ticks(), 0);
    }

    /** Ends it at {@code gameTime}, as if the time had passed. */
    public void end(int gameTime) {
        this.started = true;
        this.takeOff(this.state.remainingTicks(), gameTime);
    }
}
