package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.tower.CastMark;
import td.tower.Departure;
import td.tower.TierRise;
import td.tower.Tower;
import td.tower.TowerRoster;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;

import java.util.Optional;

/** What every kind of tower lets be heard alike of what the player does with it: that it was built, bought for or sold, opened a tier, has its spell ready, or cast it. */
final class TowerActSoundings {

    private final TowerRoster towers;
    private final SpellCues spells;
    private final FallWait falls;
    private final SoundingList heard;

    TowerActSoundings(TowerRoster towers, SpellCues spells, FallWait falls, SoundingList heard) {
        this.towers = towers;
        this.spells = spells;
        this.falls = falls;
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
        double x = tower.getX();
        this.heard.addStanding(Cue.UI_BUILD, source, x);
        int owned = tower.upgrades().owned().size();
        if (owned > 0) {
            this.heard.addKept(Cue.UI_UPGRADE, source, owned, x);
        }
        TierRise rise = tower.tierRise();
        if (!rise.equals(TierRise.none())) {
            this.heard.addKept(Cue.UI_TIER, source, rise.atTick(), x);
        }
        Optional<SpellCaster> caster = tower.spellCaster();
        if (caster.isPresent()) {
            this.listReady(caster.get().offer(), source, x);
        }
        Optional<CastMark> cast = tower.lastPlayerCast(this.heard.time());
        if (cast.isPresent()) {
            this.listCast(cast.get(), source);
        }
    }

    /**
     * Goes by the tick the cooldown was over and not by whether it can be cast now: so the entry stands through a freeze, and
     * its end is no news. A spell on no cooldown has no tick. One that filled as a boss fell waits for that to be heard out.
     */
    private void listReady(SpellOffer offer, SoundSource source, double x) {
        if (offer.readySince() <= 0 || this.falls.holds(offer.readySince())) {
            return;
        }
        Optional<SpellCues.Row> row = this.spells.of(offer.spell());
        if (row.isPresent()) {
            this.heard.addKept(row.get().ready(), source, offer.readySince(), x);
        }
    }

    private void listCast(CastMark cast, SoundSource source) {
        Optional<SpellCues.Row> row = this.spells.of(cast.spell());
        if (row.isPresent() && row.get().cast().isPresent()) {
            this.heard.addKept(row.get().cast().get(), source, cast.tick(), cast.at().x());
        }
    }

    /** One sold since the pulse began has no moment yet, and is listed by the next. */
    private void listSold(Departure departure) {
        if (departure.atSeconds().isPresent()) {
            long atMillis = Math.round(departure.atSeconds().getAsDouble() * 1000);
            this.heard.addKept(Cue.UI_SELL, this.heard.towerAt(departure.tower()), atMillis, departure.tower().getX());
        }
    }
}
