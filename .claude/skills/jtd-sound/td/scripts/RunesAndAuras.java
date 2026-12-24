package td.scripts;

import td.PlayedTowers;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/**
 * What towers and enemies do to one another without a shot: runes that go off, tar on the road, shields that break and
 * the auras of a healer, a warder and a jammer.
 */
public final class RunesAndAuras extends PlayedTowers {

    private static final double OVER_AT = 80;

    public RunesAndAuras() {
        super(TickSpeed.NORMAL, OVER_AT,
                "soldier (healing raincloud 4 walker e warding golem 6 knight) e veteran (jamming raincloud 6 walker e warding golem 6 walker e 6 knight)", "");
        for (int x = 6; x <= 8; x++) {
            this.build(Type.OBELISK, x, 3, "obelisk.rune_of_stillness", "obelisk.quick_toll", "obelisk.moon_shadow");
            this.build(Type.SNIPER, x, 6);
        }
        this.build(Type.OBELISK, 9, 6, "obelisk.rune_of_stillness", "obelisk.quick_toll", "obelisk.moon_shadow");
        this.build(Type.MORTAR, 9, 3, "mortar.tar_shell", "mortar.rich_mix");
        this.build(Type.MORTAR, 10, 4, "mortar.tar_shell", "mortar.rich_mix");
        this.send(1);
    }
}
