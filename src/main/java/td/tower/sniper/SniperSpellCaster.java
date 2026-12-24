package td.tower.sniper;

import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.TowerSite;
import td.tower.TowerTerm;
import td.tower.ability.AbilityCharge;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.AimRefusal;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;

/**
 * The Sniper's Long Shot as the player casts it: on one enemy in sight anywhere, which starts the aim; the aim holds
 * the rifle silent, and while it does no other charge is ready.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SniperSpellCaster implements SpellCaster {

    private final OwnedMechanics<SniperMechanic> mechanics;
    private final SniperSpells spells;
    private final SniperSights sights;
    private final TowerSite site;

    SniperSpellCaster(OwnedMechanics<SniperMechanic> mechanics, SniperSpells spells, SniperSights sights,
                      TowerSite site) {
        this.mechanics = mechanics;
        this.spells = spells;
        this.sights = sights;
        this.site = site;
    }

    /** Whether it owns a Long Shot now. */
    boolean owned() {
        return this.charge().isPresent();
    }

    /** How near its line the Long Shot it owns strikes, in cells; 0 while it owns none. */
    float reachCells() {
        return this.longShot().map(owned -> owned.shot().widthCells()).orElse(0f);
    }

    @Override
    public boolean ready() {
        return this.charge().filter(AbilityCharge::isReady).isPresent() && !this.spells.aiming();
    }

    @Override
    public SpellOffer offer() {
        Optional<Owned> owned = this.longShot();
        int since = owned.map(held -> held.charge().readySince()).orElse(0);
        return new SpellOffer(TowerTerm.LONG_SHOT, AimShape.ENEMY, owned.filter(this::ready).isPresent(), since);
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        Vec2 from = new Vec2(this.site.centerX(), this.site.centerY());
        List<AimMark> marks = aim.enemy().map(enemy -> List.<AimMark>of(new AimMark.Unit(enemy),
                new AimMark.Shot(from, enemy, this.reachCells() * this.site.cellPixels()))).orElse(List.of());
        return AimPreview.atUnit(aim.enemy().isPresent() && this.longShot().filter(this::ready).isPresent(),
                aim.enemy().filter(enemy -> !this.sights.sees(enemy)).map(_ -> AimRefusal.UNSEEN), marks);
    }

    @Override
    public boolean cast(SpellAim aim) {
        Optional<Owned> owned = this.longShot().filter(this::ready);
        Optional<EnemyMob> target = aim.enemy().filter(this.sights::sees);
        owned.ifPresent(held -> target.ifPresent(enemy -> this.spells.aimLongShot(enemy, held.shot(), held.charge())));
        return owned.isPresent() && target.isPresent();
    }

    @Override
    public Optional<SpellAim> ownAim() {
        return this.sights.healthiestInSight().map(SpellAim::on);
    }

    private boolean ready(Owned owned) {
        return owned.charge().isReady() && !this.spells.aiming();
    }

    /** The charge of the Long Shot it owns, if it owns one: read without building anything, as it is asked every tick. */
    private Optional<AbilityCharge> charge() {
        List<SniperMechanic> all = this.mechanics.all();
        for (int i = 0; i < all.size(); i++) {
            SniperMechanic mechanic = all.get(i);
            if (mechanic.longShot().isPresent() && mechanic.ability().isPresent()) {
                return mechanic.ability();
            }
        }
        return Optional.empty();
    }

    /** The Long Shot it owns and the charge that pays for it, if it owns one. */
    private Optional<Owned> longShot() {
        for (SniperMechanic mechanic : this.mechanics.all()) {
            Optional<LongShot> shot = mechanic.longShot();
            Optional<AbilityCharge> charge = mechanic.ability();
            if (shot.isPresent() && charge.isPresent()) {
                return Optional.of(new Owned(shot.get(), charge.get()));
            }
        }
        return Optional.empty();
    }

    private record Owned(LongShot shot, AbilityCharge charge) {
    }
}
