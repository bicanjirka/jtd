package td.tower.sniper;

import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.SpellCooldowns;
import td.tower.TowerSite;
import td.tower.TowerTerm;
import td.tower.ability.SpellCooldown;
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
 * the rifle silent, and while it does the spell is not ready.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SniperSpellCaster implements SpellCaster {

    private final OwnedMechanics<SniperMechanic> mechanics;
    private final SpellCooldowns cooldowns;
    private final SniperSpells spells;
    private final SniperSights sights;
    private final TowerSite site;

    SniperSpellCaster(OwnedMechanics<SniperMechanic> mechanics, SpellCooldowns cooldowns, SniperSpells spells,
                      SniperSights sights, TowerSite site) {
        this.mechanics = mechanics;
        this.cooldowns = cooldowns;
        this.spells = spells;
        this.sights = sights;
        this.site = site;
    }

    /** Whether it owns a Long Shot now. */
    boolean owned() {
        return this.cooldowns.first().isPresent();
    }

    /** How near its line the Long Shot it owns strikes, in cells; 0 while it owns none. */
    float reachCells() {
        return this.longShot().map(owned -> owned.shot().widthCells()).orElse(0f);
    }

    @Override
    public boolean ready() {
        return this.cooldowns.first().filter(SpellCooldown::isReady).isPresent() && !this.spells.aiming();
    }

    @Override
    public SpellOffer offer() {
        return SpellCooldowns.offer(TowerTerm.LONG_SHOT, AimShape.ENEMY, this.ready(), this.cooldowns.first());
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        Vec2 from = new Vec2(this.site.centerX(), this.site.centerY());
        List<AimMark> marks = aim.enemy().map(enemy -> List.<AimMark>of(new AimMark.Unit(enemy),
                new AimMark.Shot(from, enemy, this.reachCells() * this.site.cellPixels()))).orElse(List.of());
        return AimPreview.atUnit(aim.enemy().isPresent() && this.ready(),
                aim.enemy().filter(enemy -> !this.sights.sees(enemy)).map(_ -> AimRefusal.UNSEEN), marks);
    }

    @Override
    public boolean cast(SpellAim aim) {
        Optional<Owned> owned = this.longShot().filter(_ -> this.ready());
        Optional<EnemyMob> target = aim.enemy().filter(this.sights::sees);
        owned.ifPresent(held -> target.ifPresent(enemy -> this.spells.aimLongShot(enemy, held.shot(), held.cooldown())));
        return owned.isPresent() && target.isPresent();
    }

    @Override
    public Optional<SpellAim> ownAim() {
        return this.sights.healthiestInSight().map(SpellAim::on);
    }

    /** The Long Shot it owns and its cooldown, if it owns one. */
    private Optional<Owned> longShot() {
        return this.mechanics.all().stream().flatMap(mechanic -> mechanic.longShot().stream()).findFirst()
                .flatMap(shot -> this.cooldowns.first().map(cooldown -> new Owned(shot, cooldown)));
    }

    private record Owned(LongShot shot, SpellCooldown cooldown) {
    }
}
