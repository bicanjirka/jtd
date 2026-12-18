package td.ui.tower;

import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.TowerVisitor;
import td.tower.aerie.AerieTower;
import td.tower.beacon.BeaconTower;
import td.tower.burst.BurstTower;
import td.tower.mortar.MortarTower;
import td.tower.obelisk.ObeliskTower;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.StreamLook;
import td.tower.sniper.SniperTower;
import td.ui.render.Palette;
import td.ui.render.TowerLook;

/**
 * The look a tower wears: its type's, or what a fork or a pick made it; and the tones a type and an upgrade tier take in
 * text and icons. A kind's own look is {@code kindLookOf}, named apart from {@link #bodyLookOf}, since the visitor that
 * calls it would call itself through an overload.
 */
public final class TowerBodyLooks {

    private static final TowerVisitor<TowerLook> BODY_LOOK = new TowerVisitor<>() {
        public TowerLook visitSniperTower(Tower tower, SniperTower sniper) {
            return TowerLook.SNIPER;
        }

        public TowerLook visitBurstTower(Tower tower, BurstTower burst) {
            return kindLookOf(burst);
        }

        public TowerLook visitObeliskTower(Tower tower, ObeliskTower obelisk) {
            return kindLookOf(obelisk);
        }

        public TowerLook visitBeaconTower(Tower tower, BeaconTower beacon) {
            return TowerLook.BEACON;
        }

        public TowerLook visitMortarTower(Tower tower, MortarTower mortar) {
            return TowerLook.MORTAR;
        }

        public TowerLook visitAerieTower(Tower tower, AerieTower aerie) {
            return kindLookOf(aerie);
        }

        public TowerLook visitScorcherTower(Tower tower, ScorcherTower scorcher) {
            return kindLookOf(scorcher.streamLook());
        }
    };
    private static final Palette[] TIER_PALETTES = {Palette.TOWER_UPGRADE_TIER_0, Palette.TOWER_UPGRADE_TIER_1,
        Palette.TOWER_UPGRADE_TIER_2, Palette.TOWER_UPGRADE_TIER_3};

    private TowerBodyLooks() {
    }

    /** A tower type's look. No {@code default}, so a new type fails to compile here. */
    public static TowerLook lookFor(TowerFactory.Type type) {
        return switch (type) {
            case SNIPER -> TowerLook.SNIPER;
            case BURST -> TowerLook.BURST;
            case OBELISK -> TowerLook.OBELISK;
            case BEACON -> TowerLook.BEACON;
            case MORTAR -> TowerLook.MORTAR;
            case AERIE -> TowerLook.AERIE;
            case SCORCHER -> TowerLook.SCORCHER;
        };
    }

    /** The look {@code tower}'s body wears now: its type's, or what its fork made it. */
    public static TowerLook bodyLookOf(Tower tower) {
        return tower.accept(BODY_LOOK);
    }

    /** The last stone it took: the crystal of its second missile, then the stone of Tier IV. */
    static TowerLook kindLookOf(AerieTower tower) {
        return switch (tower.look()) {
            case PLAIN -> TowerLook.AERIE;
            case RUBY -> TowerLook.RUBY;
            case SHADE -> TowerLook.SHADE;
            case MOONSTONE -> TowerLook.MOONSTONE;
            case BLOODSTONE -> TowerLook.BLOODSTONE;
        };
    }

    /** The stone its rune made it. */
    static TowerLook kindLookOf(ObeliskTower tower) {
        return switch (tower.stoneLook()) {
            case PLAIN -> TowerLook.OBELISK;
            case STILLNESS -> TowerLook.RUNE_OF_STILLNESS;
            case AGES -> TowerLook.RUNE_OF_AGES;
            case SHADOW -> TowerLook.RUNE_OF_SHADOW;
        };
    }

    static TowerLook kindLookOf(BurstTower tower) {
        return switch (tower.fork()) {
            case NONE -> TowerLook.BURST;
            case STORMCALLER -> TowerLook.STORMCALLER;
            case HEXER -> TowerLook.HEXER;
        };
    }

    /** A Scorcher's look: the dark tank of the daemon's blood once it holds it. */
    static TowerLook kindLookOf(StreamLook look) {
        return switch (look.fuel()) {
            case DAEMONS_BLOOD -> TowerLook.SOULFIRE;
            case OIL, DRAGONS_BREATH, YETIS_BREATH -> TowerLook.SCORCHER;
        };
    }

    /** A tower type's tone in text and icons, the colour of its look. */
    public static Palette bodyPaletteFor(TowerFactory.Type type) {
        return switch (type) {
            case SNIPER -> Palette.TOWER_SNIPER_BODY;
            case BURST -> Palette.TOWER_BURST_BODY;
            case OBELISK -> Palette.TOWER_OBELISK_BODY;
            case BEACON -> Palette.TOWER_BEACON_BODY;
            case MORTAR -> Palette.TOWER_MORTAR_BODY;
            case AERIE -> Palette.TOWER_AERIE_BODY;
            case SCORCHER -> Palette.TOWER_SCORCHER_BODY;
        };
    }

    /** An upgrade tier's colour role, for its perk icons; a tier above the last takes the last's. */
    public static Palette tierPaletteFor(int tier) {
        return TIER_PALETTES[Math.min(tier, TIER_PALETTES.length - 1)];
    }
}
