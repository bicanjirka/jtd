package td.enemy;

import td.effect.Effect;

/** An enemy as the board itself holds it, past what it would shrug off. */
public interface ImposedEffectTaker {

    /**
     * Puts {@code effect} on at its full length, whatever its tenacity or what its traits keep out: a hold the board
     * itself lays. Nothing while it is away.
     */
    void impose(Effect effect);
}
