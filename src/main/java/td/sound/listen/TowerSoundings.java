package td.sound.listen;

import td.tower.Tower;
import td.tower.TowerVisitor;
import td.tower.aerie.AerieTower;
import td.tower.beacon.BeaconTower;
import td.tower.burst.BurstTower;
import td.tower.mortar.MortarTower;
import td.tower.obelisk.ObeliskTower;
import td.tower.scorcher.ScorcherTower;
import td.tower.sniper.SniperTower;
import td.wave.WaveClock;

import java.util.List;

/** What the towers' fight lets be heard: it only hands each tower to the reader of its kind. */
final class TowerSoundings implements TowerVisitor<Void> {

    private final SniperSoundings sniper;
    private final BurstSoundings burst;
    private final MortarSoundings mortar;
    private final ScorcherSoundings scorcher;
    private final AerieSoundings aerie;
    private final ObeliskSoundings obelisk;
    private final BeaconSoundings beacon;

    TowerSoundings(WaveClock waves, SoundingList heard) {
        ShatterSoundings shatters = new ShatterSoundings(heard);
        this.sniper = new SniperSoundings(heard);
        this.burst = new BurstSoundings(heard);
        this.mortar = new MortarSoundings(heard);
        this.scorcher = new ScorcherSoundings(shatters, heard);
        this.aerie = new AerieSoundings(shatters, heard);
        this.obelisk = new ObeliskSoundings(waves, heard);
        this.beacon = new BeaconSoundings(heard);
    }

    void list(List<Tower> towers) {
        for (Tower tower : towers) {
            tower.accept(this);
        }
    }

    @Override
    public Void visitSniperTower(Tower tower, SniperTower sniper) {
        this.sniper.list(tower, sniper);
        return null;
    }

    @Override
    public Void visitBurstTower(Tower tower, BurstTower burst) {
        this.burst.list(tower, burst);
        return null;
    }

    @Override
    public Void visitObeliskTower(Tower tower, ObeliskTower obelisk) {
        this.obelisk.list(tower, obelisk);
        return null;
    }

    @Override
    public Void visitBeaconTower(Tower tower, BeaconTower beacon) {
        this.beacon.list(tower, beacon);
        return null;
    }

    @Override
    public Void visitMortarTower(Tower tower, MortarTower mortar) {
        this.mortar.list(tower, mortar);
        return null;
    }

    @Override
    public Void visitAerieTower(Tower tower, AerieTower aerie) {
        this.aerie.list(tower, aerie);
        return null;
    }

    @Override
    public Void visitScorcherTower(Tower tower, ScorcherTower scorcher) {
        this.scorcher.list(tower, scorcher);
        return null;
    }
}
