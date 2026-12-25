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
import td.util.TickRate;
import td.wave.WaveClock;

import java.util.Optional;
import java.util.OptionalInt;

/** What every kind of tower lets be heard alike: that it was built, bought for or sold, opened a tier, has its spell ready, cast it, is stopped, or works again. */
final class TowerActSoundings {

    /** How long a tower must have been free before that is told. */
    private static final int FREE_TICKS = Math.round(TickRate.TICKS_PER_SECOND * 0.2f);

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
        this.listResumed(tower, source, x);
        Optional<SpellCaster> caster = tower.spellCaster();
        if (caster.isPresent()) {
            this.listReady(caster.get().offer(), source, x);
        }
        Optional<CastMark> cast = tower.lastPlayerCast(this.heard.time());
        if (cast.isPresent()) {
            this.listCast(cast.get(), source);
        }
    }

    /** A field that fades out after a wave's end hinders a tower once more, which is no news. */
    private boolean isStopped(Tower tower) {
        return tower.isFrozen() || this.waves.out() && (tower.isJammed() || tower.isBlinded());
    }

    /** Told once it has been free a moment: at the edge of an aura a tower is held and let go again and again. */
    private void listResumed(Tower tower, SoundSource source, double x) {
        OptionalInt since = tower.ticksSinceHeld(this.heard.time(), SoundingList.CROWD_TICKS);
        if (since.isPresent() && since.getAsInt() >= FREE_TICKS && this.wasInAWave(this.heard.tickOf(since.getAsInt()))) {
            this.heard.addRecent(Cue.TW_RESUMED, source, this.heard.tickOf(since.getAsInt()), x);
        }
    }

    /** What held a tower between two waves was no news, so its end is none. */
    private boolean wasInAWave(long tick) {
        return tick <= this.waves.endTick() || this.waves.out() && tick >= this.waves.startTick();
    }

    /**
     * Goes by the tick the cooldown was over and not by whether it can be cast now: so the entry stands through a freeze, and
     * its end is no news. A spell on no cooldown has no tick.
     */
    private void listReady(SpellOffer offer, SoundSource source, double x) {
        if (offer.readySince() <= 0) {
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
