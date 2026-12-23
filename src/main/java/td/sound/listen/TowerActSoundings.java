package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.tower.Departure;
import td.tower.TierRise;
import td.tower.Tower;
import td.tower.TowerRoster;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.wave.WaveClock;

import java.util.Optional;

/** What every kind of tower lets be heard alike: that it was built, bought for or sold, opened a tier, has its spell ready, or is stopped. */
final class TowerActSoundings {

    private final TowerRoster towers;
    private final WaveClock waves;
    private final SpellCues spells;
    private final SoundingList heard;

    TowerActSoundings(TowerRoster towers, WaveClock waves, SpellCues spells, SoundingList heard) {
        this.towers = towers;
        this.waves = waves;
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
        if (this.isStopped(tower)) {
            this.heard.addStanding(Cue.TW_STOPPED, source, x);
        }
        Optional<SpellCaster> caster = tower.spellCaster();
        if (caster.isPresent()) {
            this.listReady(caster.get().offer(), source, x);
        }
    }

    /** A field that fades out after a wave's end hinders a tower once more, which is no news. */
    private boolean isStopped(Tower tower) {
        return tower.isFrozen() || this.waves.out() && (tower.isJammed() || tower.isBlinded());
    }

    /**
     * Goes by the tick the charge filled and not by whether it can be cast now: so the entry stands through a freeze, and
     * its end is no news. A charge that was there from the start has no tick.
     */
    private void listReady(SpellOffer offer, SoundSource source, double x) {
        Optional<Cue> cue = this.spells.readyOf(offer.spell());
        if (cue.isPresent() && offer.readySince() > 0) {
            this.heard.addKept(cue.get(), source, offer.readySince(), x);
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
