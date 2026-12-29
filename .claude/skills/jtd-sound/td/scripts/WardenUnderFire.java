package td.scripts;

import td.PlayedBoss;
import td.enemy.BodyArchetype;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/**
 * The Warden's whole fight on her own level under fire, for hearing her music under it: each stretch of it lasts long enough for its loop to
 * come round once. Nothing here waits for a beat.
 */
public final class WardenUnderFire extends PlayedBoss {

    public WardenUnderFire() {
        super(TickSpeed.NORMAL, 146, level("The Amber Hive", "warden", "", "", ""));
        this.build(Type.BURST, 9, 2);
        this.build(Type.SNIPER, 8, 3);
        this.build(Type.MORTAR, 10, 3);
        this.build(Type.BURST, 8, 4);
        this.send(1);
        this.hurt(33.3, BodyArchetype.WARDEN, 0.49);
        this.fell(36.1, BodyArchetype.NURSE);
        this.wear(39, BodyArchetype.WARDEN, 0.07);
        this.hurt(70.6, BodyArchetype.WARDEN, 0.18);
        this.fell(135, BodyArchetype.WARDEN);
    }
}
