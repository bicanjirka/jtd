package td.scripts;

import td.PlayedBoss;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.BodyArchetype;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/**
 * The Caldera's whole fight on her own level under fire, for hearing the sketches of her music under it: docs/features/sound/recipes/M11/caldera_techno.py
 * holds the bars. Her eruption and her fall come on a bar line; the cold that opens her comes when it comes, as in play.
 */
public class CalderaInStep extends PlayedBoss {

    /** When she is on the board, how long a bar lasts, and by how much the eruption comes before its bar line, in seconds. */
    private static final double COMES = 1.05;
    private static final double BAR = 240.0 / 135;
    private static final double WAITS = 0.2;

    public CalderaInStep() {
        this(new double[][] {{12.4, 1.2}, {20.3, 1.8}, {28.7, 1.4}, {35.2, 1.6}, {51.6, 1.6}, {58.9, 2}, {66.3, 1.4}, {72.5, 2}});
    }

    /** The same fight with other freezes, each given as when it comes and how long it is cast to last, in seconds. */
    protected CalderaInStep(double[][] freezes) {
        super(TickSpeed.NORMAL, 86, level("Iron Crossing", "boss magma", ""));
        this.build(Type.BURST, 2, 2);
        this.build(Type.SNIPER, 4, 2);
        this.build(Type.MORTAR, 6, 3);
        this.build(Type.BURST, 6, 2);
        this.send(1);
        // A script is played in the order in which it is written, so the eruption stands between the freezes.
        double erupts = bar(21) - WAITS;
        this.freeze(freezes, 0, erupts);
        this.hurt(erupts, BodyArchetype.CALDERA, 0.49);
        this.freeze(freezes, erupts, bar(43));
        this.fell(bar(43), BodyArchetype.CALDERA);
    }

    private void freeze(double[][] freezes, double from, double to) {
        for (double[] freeze : freezes) {
            if (freeze[0] >= from && freeze[0] < to) {
                this.afflict(freeze[0], BodyArchetype.CALDERA, Effect.freeze(ticks(freeze[1]), DamageSink.none()));
            }
        }
    }

    private static double bar(int number) {
        return COMES + (number - 1) * BAR;
    }
}
