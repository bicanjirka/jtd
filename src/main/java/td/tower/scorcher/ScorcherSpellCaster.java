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
final class ScorcherSpellCaster {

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

    /**
     * The caster of Unchained for the captive the tank holds, if it owns Unchained and the tank holds one: bound to that
     * captive and the charge as read now, so a change of its mechanics between two questions never makes them disagree.
     */
    Optional<SpellCaster> now() {
        Optional<Breakout> breakout = this.spec.get().fuel().breakout();
        for (ScorcherMechanic mechanic : this.mechanics.all()) {
            if (mechanic.breaksLoose()) {
                return mechanic.ability().flatMap(charge -> breakout.map(held -> new Held(held, charge)));
            }
        }
        return Optional.empty();
    }

    /** How the player aims the captive {@code breakout} sets loose. */
    static AimShape shape(Breakout breakout) {
        return switch (breakout) {
            case HEAD -> AimShape.ENEMY;
            case DRAGON -> AimShape.LINE_FROM_CASTER;
            case YETI -> AimShape.CIRCLE;
        };
    }

    /** The spell Unchained is with the captive {@code breakout}. */
    static TowerTerm spell(Breakout breakout) {
        return switch (breakout) {
            case HEAD -> TowerTerm.SOUL_HUNT;
            case DRAGON -> TowerTerm.DRAGON_FLIGHT;
            case YETI -> TowerTerm.WHITEOUT;
        };
    }

    /** One captive and the charge that sets it loose. */
    private final class Held implements SpellCaster {

        private final Breakout breakout;
        private final AbilityCharge charge;

        private Held(Breakout breakout, AbilityCharge charge) {
            this.breakout = breakout;
            this.charge = charge;
        }

        @Override
        public SpellOffer offer() {
            return new SpellOffer(spell(this.breakout), shape(this.breakout), this.ready(), this.charge.readySince());
        }

        @Override
        public AimPreview preview(SpellAim aim) {
            boolean ready = this.ready();
            TowerSite site = ScorcherSpellCaster.this.site;
            return switch (this.breakout) {
                case HEAD -> AimPreview.of(ready && aim.enemy().filter(EnemyMob::canBeTargeted).isPresent(),
                        aim.enemy().<AimMark>map(AimMark.Unit::new).stream().toList());
                case DRAGON -> AimPreview.of(ready,
                        List.of(DragonFlight.lane(site, ScorcherSpellCaster.this.captives.board(), aim.at())));
                case YETI -> AimPreview.of(ready, List.of(new AimMark.Ring(aim.at(),
                        Whiteout.LAST_REACH_CELLS * site.cellPixels(), AimMark.Role.REACH)));
            };
        }

        @Override
        public boolean cast(SpellAim aim) {
            if (!this.preview(aim).valid()) {
                return false;
            }
            boolean cast = ScorcherSpellCaster.this.captives.breakLooseAt(ScorcherSpellCaster.this.spec.get(),
                    ScorcherSpellCaster.this.published.stats(), aim.at(), aim.enemy());
            if (cast) {
                this.charge.spend();
            }
            return cast;
        }

        @Override
        public Optional<SpellAim> ownAim() {
            return this.ready() ? ScorcherSpellCaster.this.captives.ownAim(this.breakout) : Optional.empty();
        }

        /** Whether a charge is ready and no captive is loose: one breaks loose at a time. */
        private boolean ready() {
            return this.charge.isReady() && !ScorcherSpellCaster.this.captives.anyLoose();
        }
    }
}
