package td.tower.mortar;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;

import java.util.Optional;

/**
 * Air Strike: a plane flies the line the player draws and drops a fixed row of the Mortar's shells.
 */
public final class AirStrikeMechanic implements MortarMechanic {

    static final float COOLDOWN_SECONDS = 25f;
    /** What each Normal shell, a Flare too, takes off the cooldown as it lands, whoever sent it. */
    static final float NORMAL_SECONDS_OFF = 0.4f;
    /** How far the last shell lands from the first, however many fall between them. */
    static final float SPREAD_CELLS = 4f;

    private static final Cooldown COOLDOWN = Cooldown.of(TowerTerm.AIR_STRIKE, COOLDOWN_SECONDS,
            TermText.of("each Normal shell that lands, a ").plus(TowerTerm.FLARE).plus(" too, takes " + TermNumbers.seconds(NORMAL_SECONDS_OFF) + " off"));

    // Asked for every tick: one kept, so asking builds nothing.
    private final Optional<SpellCooldown> cooldown = Optional.of(new SpellCooldown(COOLDOWN));

    @Override
    public Optional<SpellCooldown> cooldown() {
        return this.cooldown;
    }

    @Override
    public TermText describe() {
        return TermText.of("a plane flies the line the player draws and drops a Normal, a ").plus(TowerTerm.HEAVY_SHELL)
                .plus(" and a Normal over " + TermNumbers.cells(SPREAD_CELLS) + " round where it is pressed; while its"
                        + " kinds never repeat, four shells with its ").plus(TowerTerm.FLARE)
                .plus(" and payload among them, and while its Heavies fuse, one ").plus(TowerTerm.NUKE_SHELL).plus("; ")
                .plus(COOLDOWN.words());
    }
}
