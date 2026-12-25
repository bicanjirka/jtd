package td.tower.scorcher;

import td.path.Vec2;
import td.tower.SpellCooldowns;
import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.TowerTerm;
import td.tower.ability.SpellCooldown;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.AimRefusal;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Unchained as the player casts it: the captive the tank holds breaks loose where it is cast, the Daemon on one
 * enemy, the Dragon through the tower toward the cursor, the Yeti's storm in a circle. While a captive is loose
 * none other is ready.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class ScorcherSpellCaster {

    private final Supplier<ScorcherSpec> spec;
    private final TowerStatPublisher published;
    private final SpellCooldowns cooldowns;
    private final TowerSite site;
    private final LooseCaptives captives;
    // The caster made last and the captive and cooldown it was made of: asked for every tick, it is made again only for
    // others.
    private Optional<Breakout> madeFor = Optional.empty();
    private Optional<SpellCooldown> madeWith = Optional.empty();
    private Optional<SpellCaster> made = Optional.empty();

    ScorcherSpellCaster(Supplier<ScorcherSpec> spec, TowerStatPublisher published, SpellCooldowns cooldowns,
                        TowerSite site, LooseCaptives captives) {
        this.spec = spec;
        this.published = published;
        this.cooldowns = cooldowns;
        this.site = site;
        this.captives = captives;
    }

    /**
     * The caster of Unchained for the captive the tank holds, if it owns Unchained and the tank holds one: bound to that
     * captive and the cooldown as read now, so a change of its mechanics between two questions never makes them disagree.
     */
    Optional<SpellCaster> now() {
        return this.cooldowns.first().flatMap(this::madeWith);
    }

    /** The tower has poured one more second of flame: the captive's spell comes sooner. */
    void flamedForASecond() {
        this.cooldowns.shorten(UnchainedMechanic.FLAME_SECONDS_OFF);
    }

    /** How far the captive's cooldown is toward its end, 0 to 1; 0 with no captive or no Unchained. */
    float cooldownShare() {
        return this.cooldowns.first().map(cooldown -> cooldown.state().readyShare()).orElse(0f);
    }

    /** The caster on {@code cooldown} for the captive in the tank: the one made last, while it is of the same two. */
    private Optional<SpellCaster> madeWith(SpellCooldown cooldown) {
        Optional<Breakout> breakout = this.spec.get().fuel().breakout();
        if (!breakout.equals(this.madeFor) || this.madeWith.filter(cooldown::equals).isEmpty()) {
            this.madeFor = breakout;
            this.madeWith = Optional.of(cooldown);
            this.made = breakout.map(captive -> new Held(captive, cooldown));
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

    /** One captive and the cooldown of the spell that sets it loose. */
    private final class Held implements SpellCaster {

        private final Breakout breakout;
        private final SpellCooldown cooldown;

        private Held(Breakout breakout, SpellCooldown cooldown) {
            this.breakout = breakout;
            this.cooldown = cooldown;
        }

        @Override
        public SpellOffer offer() {
            return SpellCooldowns.offer(spell(this.breakout), shape(this.breakout), this.ready(), Optional.of(this.cooldown));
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
                ScorcherSpellCaster.this.cooldowns.startOver(this.cooldown, new Vec2(site.centerX(), site.centerY()));
            }
            return cast;
        }

        @Override
        public Optional<SpellAim> ownAim() {
            return this.ready() ? ScorcherSpellCaster.this.captives.ownAim(this.breakout) : Optional.empty();
        }

        /**
         * Whether this captive's cooldown is over and no captive is loose: one breaks loose at a time. Until the tower's
         * turn after another captive is chained, the cooldown is still the last one's.
         */
        @Override
        public boolean ready() {
            return this.cooldown.state().term() == spell(this.breakout) && this.cooldown.isReady()
                    && !ScorcherSpellCaster.this.captives.anyLoose();
        }
    }
}
