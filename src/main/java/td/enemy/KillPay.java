package td.enemy;

import java.util.OptionalInt;

/**
 * What killing an enemy pays in credits, apart from what it is worth: its price, or a sum its round fixed for it. An
 * enemy with a fixed sum brings enemies that pay nothing, and what it turns into pays that sum in its place, so the
 * sums a round fixed are paid once each, whatever the fight brings.
 *
 * @param fixed the sum, whatever the price; empty for the price
 */
public record KillPay(OptionalInt fixed) {

    private static final KillPay PRICE = new KillPay(OptionalInt.empty());
    private static final KillPay NOTHING = new KillPay(OptionalInt.of(0));

    public KillPay {
        if (fixed.orElse(0) < 0) {
            throw new IllegalArgumentException("A kill must not pay less than nothing, was " + fixed.getAsInt());
        }
    }

    /** Its price, and so does whatever it brings. */
    public static KillPay price() {
        return PRICE;
    }

    /** {@code credits}, whatever its price. */
    public static KillPay of(int credits) {
        return credits == 0 ? NOTHING : new KillPay(OptionalInt.of(credits));
    }

    /** What killing an enemy priced {@code price} pays. */
    int credits(int price) {
        return this.fixed.orElse(price);
    }

    /** What killing an enemy it brings pays. */
    KillPay ofBrought() {
        return this.fixed.isPresent() ? NOTHING : this;
    }
}
