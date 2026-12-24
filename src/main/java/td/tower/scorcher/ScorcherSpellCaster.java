package td.tower.scorcher;

import td.path.Vec2;
import td.tower.AbilityBars;
import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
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
import java.util.function.Supplier;

/**
 * Unchained as the player casts it: the captive the tank holds breaks loose where it is cast, the Daemon on one
 * enemy, the Dragon through the tower toward the cursor, the Yeti's storm in a circle. While a captive is loose no
 * other charge is ready.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class ScorcherSpellCaster {

    private final OwnedMechanics<ScorcherMechanic> mechanics;
    private final Supplier<ScorcherSpec> spec;
    private final TowerStatPublisher published;
    private final AbilityBars bars;
    private final TowerSite site;
    private final LooseCaptives captives;
    // The caster made last and the captive and charge it was made of: asked for every tick, it is made again only for
    // others.
    private Optional<Breakout> madeFor = Optional.empty();
    private Optional<AbilityCharge> madeWith = Optional.empty();
    private Optional<SpellCaster> made = Optional.empty();

    ScorcherSpellCaster(OwnedMechanics<ScorcherMechanic> mechanics, Supplier<ScorcherSpec> spec,
                        TowerStatPublisher published, AbilityBars bars, TowerSite site,
                        LooseCaptives captives) {
        this.mechanics = mechanics;
        this.spec = spec;
        this.published = published;
        this.bars = bars;
        this.site = site;
        this.captives = captives;
    }

    /**
     * The caster of Unchained for the captive the tank holds, if it owns Unchained and the tank holds one: bound to that
     * captive and the charge as read now, so a change of its mechanics between two questions never makes them disagree.
     */
    Optional<SpellCaster> now() {
        List<ScorcherMechanic> all = this.mechanics.all();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).breaksLoose()) {
                return this.madeOf(this.spec.get().fuel().breakout(), all.get(i));
            }
        }
        return Optional.empty();
    }

    /** The caster of {@code breakout} paid by {@code unchained}'s charge: the one made last, while it is of the same two. */
    private Optional<SpellCaster> madeOf(Optional<Breakout> breakout, ScorcherMechanic unchained) {
        Optional<AbilityCharge> charge = unchained.ability();
        if (!breakout.equals(this.madeFor) || !charge.equals(this.madeWith)) {
            this.madeFor = breakout;
            this.madeWith = charge;
            this.made = charge.flatMap(held -> breakout.map(captive -> new Held(captive, held, unchained)));
        }
        return this.made;
    }

    /** How the player aims the captive {@code breakout} sets loose. */
    static AimShape shape(Breakout breakout) {
        return switch (breakout) {
            case DAEMON -> AimShape.ENEMY;
            case DRAGON -> AimShape.LINE_FROM_CASTER;
            case YETI -> AimShape.CIRCLE;
        };
    }

    /** The spell Unchained is with the captive {@code breakout}. */
    static TowerTerm spell(Breakout breakout) {
        return switch (breakout) {
            case DAEMON -> TowerTerm.SOUL_HUNT;
            case DRAGON -> TowerTerm.DRAGON_FLIGHT;
            case YETI -> TowerTerm.WHITEOUT;
        };
    }

    /** One captive and the charge that sets it loose. */
    private final class Held implements SpellCaster {

        private final Breakout breakout;
        private final AbilityCharge charge;
        private final ScorcherMechanic unchained;

        private Held(Breakout breakout, AbilityCharge charge, ScorcherMechanic unchained) {
            this.breakout = breakout;
            this.charge = charge;
            this.unchained = unchained;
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
                case DAEMON -> AimPreview.atUnit(ready && aim.enemy().isPresent(),
                        aim.enemy().filter(enemy -> !enemy.canBeTargeted()).map(_ -> AimRefusal.UNSEEN),
                        aim.enemy().<AimMark>map(AimMark.Unit::new).stream().toList());
                case DRAGON -> AimPreview.of(ready,
                        List.of(DragonFlight.lane(site, ScorcherSpellCaster.this.captives.board(), aim.at())));
                case YETI -> AimPreview.of(ready, List.of(new AimMark.Ring(aim.at(),
                        Whiteout.LAST_REACH_CELLS * site.cellPixels(), AimMark.Role.REACH)));
            };
        }

        @Override
        public boolean cast(SpellAim aim) {
            ScorcherSpec now = ScorcherSpellCaster.this.spec.get();
            // The shop may have chained another captive since this caster was made.
            if (now.fuel().breakout().filter(this.breakout::equals).isEmpty() || !this.preview(aim).valid()) {
                return false;
            }
            boolean cast = ScorcherSpellCaster.this.captives.breakLooseAt(now,
                    ScorcherSpellCaster.this.published.stats(), aim.at(), aim.enemy());
            if (cast) {
                // Every captive is first shown as it goes from its chains.
                TowerSite site = ScorcherSpellCaster.this.site;
                ScorcherSpellCaster.this.bars.payForPlayerCast(this.charge, spell(this.breakout),
                        new Vec2(site.centerX(), site.centerY()));
            }
            return cast;
        }

        @Override
        public Optional<SpellAim> ownAim() {
            return this.ready() ? ScorcherSpellCaster.this.captives.ownAim(this.breakout) : Optional.empty();
        }

        /** Whether this captive's charge is ready and no captive is loose: one breaks loose at a time. */
        @Override
        public boolean ready() {
            return this.unchained.chargesFor(this.breakout) && this.charge.isReady() && !ScorcherSpellCaster.this.captives.anyLoose();
        }
    }
}
