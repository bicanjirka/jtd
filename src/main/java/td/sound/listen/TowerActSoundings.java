package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.tower.Departure;
import td.tower.TierRise;
import td.tower.Tower;
import td.tower.TowerRoster;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;

import java.util.Optional;

/** What every kind of tower lets be heard alike: that it was built, bought for or sold, opened a tier, or has its spell ready. */
final class TowerActSoundings {

    private final TowerRoster towers;
    private final SpellCues spells;
    private final SoundingList heard;

    TowerActSoundings(TowerRoster towers, SpellCues spells, SoundingList heard) {
        this.towers = towers;
        this.spells = spells;
        this.heard = heard;
    }

    void list() {
        for (Tower tower : this.towers.all()) {
            this.listStanding(tower);
        }
        for (Departure departure : this.towers.departed()) {
            this.listSold(departure);
        }
    }

    private void listStanding(Tower tower) {
        SoundSource source = this.heard.towerAt(tower);
        double across = this.heard.across(tower.getX());
        this.heard.add(Sounding.stands(Cue.UI_BUILD, source).at(across));
        int owned = tower.upgrades().owned().size();
        if (owned > 0) {
            this.heard.add(Sounding.happened(Cue.UI_UPGRADE, source, owned).at(across));
        }
        TierRise rise = tower.tierRise();
        if (!rise.equals(TierRise.none())) {
            this.heard.add(Sounding.happened(Cue.UI_TIER, source, rise.atTick()).at(across));
        }
        Optional<SpellCaster> caster = tower.spellCaster();
        if (caster.isPresent()) {
            this.listReady(caster.get().offer(), source, across);
        }
    }

    /**
     * Goes by the tick the charge filled and not by whether it can be cast now: so the entry stands through a freeze, and
     * its end is no news. A charge that was there from the start has no tick.
     */
    private void listReady(SpellOffer offer, SoundSource source, double across) {
        Optional<Cue> cue = this.spells.readyOf(offer.spell());
        if (cue.isPresent() && offer.readySince() > 0) {
            this.heard.add(Sounding.happened(cue.get(), source, offer.readySince()).at(across));
        }
    }

    /** One sold since the pulse began has no moment yet, and is listed by the next. */
    private void listSold(Departure departure) {
        if (departure.atSeconds().isPresent()) {
            long atMillis = Math.round(departure.atSeconds().getAsDouble() * 1000);
            this.heard.add(Sounding.happened(Cue.UI_SELL, this.heard.towerAt(departure.tower()), atMillis)
                    .at(this.heard.across(departure.tower().getX())));
        }
    }
}
