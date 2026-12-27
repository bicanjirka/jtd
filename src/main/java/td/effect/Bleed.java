package td.effect;

import td.damage.Damage;

/**
 * One Bleed of those an enemy carries: what a cell walked costs under it, on a clock and through a sink of its own, so
 * each application counts whole and credits who put it on.
 *
 * @param perCell        the damage a cell walked costs
 * @param owed           the part of a damage unit it could not deal yet
 * @param remainingTicks the ticks it has left
 */
public record Bleed(DamageSink sink, Damage perCell, float owed, int remainingTicks) implements TimedShare<Bleed> {

    static Bleed of(DamageSink sink, Damage perCell, int durationTicks) {
        return new Bleed(sink, perCell, 0f, durationTicks);
    }

    /** Deals what {@code cells} walked cost, in whole units; this Bleed a tick later, owing the rest. */
    Bleed ticked(float cells) {
        float due = this.owed + this.perCell.amount() * cells;
        int whole = (int) due;
        if (whole > 0) {
            this.sink.apply(new Damage(whole, this.perCell.type()));
        }
        return new Bleed(this.sink, this.perCell, due - whole, this.remainingTicks - 1);
    }

    @Override
    public Bleed withRemainingTicks(int ticks) {
        return new Bleed(this.sink, this.perCell, this.owed, ticks);
    }

    @Override
    public boolean isGone() {
        return this.remainingTicks <= 0;
    }
}
