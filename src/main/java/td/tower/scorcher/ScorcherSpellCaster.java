package td.tower.scorcher;

import td.enemy.EnemyMob;
import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.TowerTerm;
import td.tower.ability.AbilityCharge;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Unchained as the player casts it: the captive the tank holds breaks loose where it is cast, the Daemon's head on one
 * enemy, the Dragon through the tower toward the cursor, the Yeti's storm in a circle. While a captive is loose no
 * other charge is ready.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class ScorcherSpellCaster implements SpellCaster {

    private final OwnedMechanics<ScorcherMechanic> mechanics;
    private final Supplier<ScorcherSpec> spec;
    private final TowerStatPublisher published;
    private final TowerSite site;
    private final LooseCaptives captives;

    ScorcherSpellCaster(OwnedMechanics<ScorcherMechanic> mechanics, Supplier<ScorcherSpec> spec,
                        TowerStatPublisher published, TowerSite site, LooseCaptives captives) {
        this.mechanics = mechanics;
        this.spec = spec;
        this.published = published;
        this.site = site;
        this.captives = captives;
    }

    /** Whether it owns Unchained with a captive in the tank now. */
    boolean owned() {
        return this.charge().isPresent() && this.spec.get().fuel().breakout().isPresent();
    }

    @Override
    public SpellOffer offer() {
        AbilityCharge charge = this.charge().orElseThrow();
        return new SpellOffer(TowerTerm.UNCHAINED, shape(this.breakout()), this.ready(charge), charge.readySince());
    }

    /** How the player aims the captive {@code breakout} sets loose. */
    static AimShape shape(Breakout breakout) {
        return switch (breakout) {
            case HEAD -> AimShape.ENEMY;
            case DRAGON -> AimShape.LINE_FROM_CASTER;
            case YETI -> AimShape.CIRCLE;
        };
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        boolean ready = this.charge().filter(this::ready).isPresent();
        return switch (this.breakout()) {
            case HEAD -> AimPreview.of(ready && aim.enemy().filter(EnemyMob::canBeTargeted).isPresent(),
                    aim.enemy().<AimMark>map(AimMark.Unit::new).stream().toList());
            case DRAGON -> AimPreview.of(ready, List.of(DragonFlight.lane(this.site, this.captives.board(), aim.at())));
            case YETI -> AimPreview.of(ready, List.of(new AimMark.Ring(aim.at(),
                    Whiteout.LAST_REACH_CELLS * this.site.cellPixels(), AimMark.Role.REACH)));
        };
    }

    @Override
    public boolean cast(SpellAim aim) {
        Optional<AbilityCharge> charge = this.charge().filter(this::ready);
        boolean cast = charge.isPresent()
                && this.captives.breakLooseAt(this.spec.get(), this.published.stats(), aim.at(), aim.enemy());
        if (cast) {
            charge.get().spend();
        }
        return cast;
    }

    @Override
    public Optional<SpellAim> ownAim() {
        return this.charge().filter(this::ready).flatMap(_ -> this.captives.ownAim(this.breakout()));
    }

    private Breakout breakout() {
        return this.spec.get().fuel().breakout().orElseThrow();
    }

    private boolean ready(AbilityCharge charge) {
        return charge.isReady() && !this.captives.anyLoose();
    }

    /** Unchained's charge, for the captive the tank holds, if it owns Unchained and the tank holds one. */
    private Optional<AbilityCharge> charge() {
        for (ScorcherMechanic mechanic : this.mechanics.all()) {
            if (mechanic.breaksLoose()) {
                return mechanic.ability();
            }
        }
        return Optional.empty();
    }
}
