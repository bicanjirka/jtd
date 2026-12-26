package td.scripts;

import td.PlayedBoss;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/**
 * Talos from his steps behind the wall to his fall: his first shell breaks, the next is raised and broken, the one after is lost to a
 * silence as he raises it, and his last throw brings a wall down.
 */
public final class TalosThrowsItsShell extends PlayedBoss {

    public TalosThrowsItsShell() {
        super(TickSpeed.NORMAL, 58, level("The Labyrinth", "3 e talos"));
        this.send(1);
        this.hurt(12.4, BodyArchetype.TALOS, 0.8);
        this.hurt(23.4, BodyArchetype.TALOS, 0.6);
        this.afflict(31.4, BodyArchetype.TALOS, Effect.silenced(ticks(1), DamageSink.none()));
        this.fell(49.4, BodyArchetype.TALOS);
    }
}
