package td.tower.beacon;

import td.path.Vec2;
import td.tower.Tower;
import td.tower.TowerRoster;
import td.tower.TowerStatPublisher;
import td.tower.TowerTerm;
import td.tower.TowerVisitor;
import td.tower.ability.AbilityCharge;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * The Beacon's Lightfall as the player casts it: its light, thrown on a circle anywhere. While the light it threw
 * stands, no other charge is ready.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BeaconSpellCaster implements SpellCaster {

    private final BeaconLightfall lightfall;
    private final TowerStatPublisher published;
    private final TowerRoster towers;

    /** The caster of {@code lightfall}, of a Beacon whose stats are {@code published}, among {@code towers}. */
    BeaconSpellCaster(BeaconLightfall lightfall, TowerStatPublisher published, TowerRoster towers) {
        this.lightfall = lightfall;
        this.published = published;
        this.towers = towers;
    }

    @Override
    public boolean ready() {
        return this.lightfall.ready();
    }

    @Override
    public SpellOffer offer() {
        int since = this.lightfall.charge().map(AbilityCharge::readySince).orElse(0);
        return new SpellOffer(TowerTerm.LIGHTFALL, AimShape.CIRCLE, this.lightfall.ready(), since);
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        List<AimMark> marks = new ArrayList<>();
        marks.add(new AimMark.Ring(aim.at(), this.published.stats().rangeReal(), AimMark.Role.REACH));
        this.lightfall.wouldLight(aim.at()).forEach(at -> marks.add(new AimMark.Lit(at)));
        return AimPreview.of(this.lightfall.ready(), marks);
    }

    @Override
    public boolean cast(SpellAim aim) {
        return this.lightfall.throwAt(aim.at());
    }

    /** On the tower that attacks, stands in no Beacon's light and has dealt the most, the first built on a tie. */
    @Override
    public Optional<SpellAim> ownAim() {
        List<Tower> all = this.towers.all();
        List<BeaconTower> beacons = all.stream().flatMap(tower -> TowerVisitor.beaconOf(tower).stream()).toList();
        return all.stream().filter(Tower::attacks)
                .filter(tower -> beacons.stream().noneMatch(beacon -> beacon.shinesOn(tower)))
                .max(Comparator.comparingLong(Tower::getDamageDealt))
                .map(tower -> SpellAim.at(new Vec2(tower.getX(), tower.getY())));
    }
}
