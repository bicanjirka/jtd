package td.sound.listen;

import td.sound.scene.Ending;

import java.util.OptionalInt;

/**
 * What only the engine knows of the rounds.
 *
 * @param decidedAt   the tick that decided the level; empty while it goes on
 * @param bonusesPaid how many rounds have paid their clear bonus
 */
public record RoundSight(Ending ending, OptionalInt decidedAt, int bonusesPaid) {
}
