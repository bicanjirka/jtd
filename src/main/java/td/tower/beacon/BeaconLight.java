package td.tower.beacon;

import td.stat.StatModifiers;
import td.tower.KeptAnswer;
import td.tower.TowerModifiers;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeState;

import java.util.List;
import java.util.Optional;

/**
 * What a Beacon's light is: what its owned mechanics make it do, and what a Lit tower takes from it. Both threads ask,
 * so each answer is kept for what it was worked out from and worked out again only when that is replaced.
 */
final class BeaconLight {

    private final OwnedMechanics<BeaconMechanic> mechanics;
    private final TowerStatPublisher published;
    // The fold is kept per mechanic list, which a purchase replaces whole.
    private final KeptAnswer<List<BeaconMechanic>, LightSpec> folded = KeptAnswer.byIdentity();
    /** What the light gives, with the spec and upgrades it was made from: every tower asks for it when stats republish. */
    private volatile Optional<GivenLight> given = Optional.empty();

    BeaconLight(OwnedMechanics<BeaconMechanic> mechanics, TowerStatPublisher published) {
        this.mechanics = mechanics;
        this.published = published;
    }

    /** What the owned mechanics make the light do, folded once per set of mechanics. */
    LightSpec spec() {
        return this.folded.get(this.mechanics.all(), BeaconLight::fold);
    }

    private static LightSpec fold(List<BeaconMechanic> owned) {
        LightSpec spec = LightSpec.bare();
        for (BeaconMechanic mechanic : owned) {
            spec = mechanic.refineSpec(spec);
        }
        return spec;
    }

    /** What a Lit tower takes from this light: the share of the jam and the blinding it lets through. */
    StatModifiers<TowerStat> given() {
        LightSpec spec = this.spec();
        UpgradeState upgrades = this.published.upgrades();
        return this.given.filter(last -> last.spec() == spec && last.upgrades() == upgrades).map(GivenLight::light)
                .orElseGet(() -> {
                    StatModifiers<TowerStat> light = TowerModifiers.disruptionTaken(spec.jamTaken())
                            .plus(upgrades.totalEmission());
                    this.given = Optional.of(new GivenLight(spec, upgrades, light));
                    return light;
                });
    }

    private record GivenLight(LightSpec spec, UpgradeState upgrades, StatModifiers<TowerStat> light) {
    }
}
