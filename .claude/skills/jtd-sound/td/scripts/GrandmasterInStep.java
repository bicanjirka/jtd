package td.scripts;

import td.PlayedBoss;
import td.enemy.BodyArchetype;
import td.level.LevelDefinition;
import td.util.TickSpeed;
import td.wave.RoundDefinition;

import java.util.ArrayList;
import java.util.List;

/**
 * The Grandmaster's whole fight on his own level, each of its moments on a bar line of the sketches of his music, for hearing them under it:
 * docs/features/sound/recipes/M9/grandmaster_sketches.py holds the bars. Nobody else walks, and no tower stands there.
 */
public final class GrandmasterInStep extends PlayedBoss {

    /** When he is on the board, and how long a bar lasts, in seconds. */
    private static final double COMES = 1.05;
    private static final double BAR = 2.4;
    /** So long after his shield broke that he leaves on a bar line, three bars on. */
    private static final double BEFORE_THE_BARE = 0.75;
    private static final double A_TICK = 0.05;

    public GrandmasterInStep() {
        super(TickSpeed.NORMAL, 104.5, siege());
        this.send(1);
        this.fellOne(bar(13), BodyArchetype.SQUARE);
        this.fellOne(bar(14), BodyArchetype.SQUARE);
        this.fellOne(bar(15), BodyArchetype.SQUARE);
        this.fell(bar(17) - BEFORE_THE_BARE, BodyArchetype.SQUARE);
        this.fellOne(bar(22), BodyArchetype.SQUARE);
        this.fellOne(bar(23), BodyArchetype.SQUARE);
        this.fell(bar(24) - A_TICK, BodyArchetype.SQUARE);
        this.hurt(bar(27) - A_TICK, BodyArchetype.GRANDMASTER, 0.49);
        this.fellOne(bar(33), BodyArchetype.SQUARE);
        this.fellOne(bar(34), BodyArchetype.SQUARE);
        this.fellOne(bar(34.5), BodyArchetype.SQUARE);
        this.fellOne(bar(35), BodyArchetype.SQUARE);
        this.fell(bar(36) - A_TICK, BodyArchetype.SQUARE);
        this.fell(bar(39), BodyArchetype.GRANDMASTER);
    }

    private static double bar(double number) {
        return COMES + (number - 1) * BAR;
    }

    private static LevelDefinition siege() {
        LevelDefinition from = hive().fromRound(10);
        List<RoundDefinition> rounds = new ArrayList<>(from.rounds());
        rounds.set(0, RoundDefinition.of("boss knight", "", ""));
        return from.withRounds(rounds);
    }
}
