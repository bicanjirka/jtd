package td.ui.render;


/**
 * How high a board visual stands, lowest first: the board paints height by height and, inside one, from the far edge
 * to the near one. What belongs to a tower or an enemy stands at its foot, so it is painted with it.
 */
enum DrawHeight {
    /** Flat on the ground, under everything that stands. */
    GROUND,
    /** Towers, enemies and what is on them or moves at them. */
    STANDING,
    /** What flies or rises a little: shots, beams, a shell's blast. */
    LOW_AIR,
    /** What the player reads off an enemy or a tower: bars, badges, marks. */
    SIGNAL,
    /** What towers over the board: the nest and its birds, missiles, a bolt from the sky, a nuke's cloud. */
    HIGH_AIR,
    /** What the player reads above everything: the damage a hit dealt. */
    NUMBER;

    static DrawHeight of(BoardDraw draw) {
        return switch (draw) {
            // The kinds every frame holds most of come first: the switch tries its cases in turn.
            case TowerGroundDraw _ -> GROUND;
            case TowerSpriteDraw _, EnemyBodyDraw _ -> STANDING;
            case EnemyBarsDraw _, RankBadgeDraw _, AffixPipsDraw _, MissMarkDraw _,
                 SilenceMarkDraw _, RefundMarkDraw _, TowerGaugeDraw _, UpgradeArrowDraw _,
                 EnemyBeltDraw _ -> SIGNAL;
            case EnemyRingDraw ring -> ring.look() == MarkerLook.SELECTION ? SIGNAL : GROUND;
            case BlastGroundDraw _, RingDraw _, ShadowDraw _, WardOutlineDraw _, IceWakeDraw _,
                 SpellBlastDraw _, LightEdgeDraw _, AuraBreathDraw _, BossLightDraw _, BossWaveDraw _,
                 CitadelPlanDraw _ -> GROUND;
            // A daze's beads circle over the ice that may enclose the body, as the egg round both does.
            case EnemyEmissionDraw emission -> emission.look() == EnemyEmissionLook.DAZE ? LOW_AIR : STANDING;
            case EnemyFadeDraw _, EnemyTintDraw _,
                 EnemyBurstDraw _, EffectPulseDraw _, CastReleaseDraw _, CritSparkDraw _,
                 ExecutionDraw _, LitEnemyDraw _, CasingDraw _, SteamDraw _, ShellCarryDraw _, MuzzleBlastDraw _,
                 FootDustDraw _, PumpSteamDraw _, EmbersDraw _, TowerDepartDraw _, TowerGlowDraw _, NestDraw _,
                 ZoneStandingDraw _, EnemyHoldDraw _, EnemyHeatDraw _, EnemyRimDraw _, CastGatherDraw _,
                 FlameDraw _, ShovedDraw _, CitadelWallDraw _, CitadelFallDraw _ -> STANDING;
            case BeamDraw _, TracerDraw _, BulletDraw _, LaserDraw _, CannonballDraw _,
                 SpellOrbDraw _, CurseDraw _, HexAuraDraw _, EnemyIceDraw _, EnemyEggDraw _,
                 DoomHeadDraw _ -> LOW_AIR;
            // The candles and the petals stand with their boss, and those before it go over its shock.
            case ShockDraw shock -> shock.body().look() == EnemyLook.VIGIL || shock.body().look() == EnemyLook.IMMACULATE
                    ? STANDING : LOW_AIR;
            case BlastDraw blast -> blast.look() == BlastLook.NUKE ? HIGH_AIR : LOW_AIR;
            case FlockDraw _, MissileDraw _, SmokeDraw _, ThunderboltDraw _ -> HIGH_AIR;
            case LastLapLineDraw _, LastLapTailDraw _ -> GROUND;
            case LastLapShadowDraw _ -> LOW_AIR;
            case LastLapBurstDraw _ -> HIGH_AIR;
            case LastLapFallDraw _ -> STANDING;
            case TowerIceDraw _ -> LOW_AIR;
            case FrostTrailDraw _ -> GROUND;
            case BlizzardDraw blizzard -> blizzard.layer() == BlizzardDraw.Layer.SNOW ? GROUND : HIGH_AIR;
            case HauntingSeamsDraw _, HauntingTrackDraw _ -> GROUND;
            case HauntingMistDraw mist -> mist.standing() ? HIGH_AIR : GROUND;
            case HauntingDraw haunting -> switch (haunting.piece()) {
                case NEXT, RETURNS, TRAIL, SHROUD -> GROUND;
                case HOOD -> STANDING;
                case WISP -> HIGH_AIR;
                case FLASH -> LOW_AIR;
            };
            case DamageNumberDraw _ -> NUMBER;
            // What stands tall behind its boss would hide the tower it stands before.
            case MonolithStonesDraw stones -> stones.half() == MonolithStonesDraw.Half.BEFORE ? STANDING : GROUND;
            case BossDebrisDraw debris -> debris.out() < 1f ? HIGH_AIR : GROUND;
            case MonolithDraw monolith -> monolith.piece() == MonolithDraw.Piece.TAKEN ? HIGH_AIR : GROUND;
            case PilgrimageTrainDraw _, PilgrimageTollDraw _, PilgrimageRoadDraw _ -> GROUND;
            case PilgrimageLanternsDraw _ -> HIGH_AIR;
            case PilgrimageLightsDraw lights -> lights.onGround() ? GROUND : LOW_AIR;
            case PilgrimageDraw pilgrimage -> switch (pilgrimage.piece()) {
                case GATE, BARE -> GROUND;
                case THREAD, EMPTIES -> HIGH_AIR;
            };
            case BlackoutArmDraw _ -> LOW_AIR;
            case BlackoutBeamDraw beam -> beam.overhead() ? LOW_AIR : GROUND;
            case BlackoutLostArmDraw arm -> arm.fall() < 1f ? HIGH_AIR : GROUND;
            case BlackoutTouchDraw _ -> HIGH_AIR;
            case BlackoutWreckDraw wreck -> wreck.fallen() < 1f ? LOW_AIR : GROUND;
            case BlackoutLightDraw _, BlackoutPulseDraw _, BlackoutShieldDraw _ -> GROUND;
            case VigilPanesDraw _ -> STANDING;
            case GrandmasterBoardDraw _, GrandmasterFieldDraw _ -> GROUND;
            case GrandmasterPlatesDraw _ -> STANDING;
            case GrandmasterPieceDraw _ -> LOW_AIR;
            case RegrowthTailsDraw _, RegrowthLaneDraw _, RegrowthCordDraw _ -> GROUND;
            case RegrowthDraw regrowth -> regrowth.piece() == RegrowthDraw.Piece.BUD ? GROUND : LOW_AIR;
            case VigilWindowDraw _, VigilNightDraw _ -> GROUND;
            case VigilCandlesDraw candles -> candles.behind() ? GROUND : STANDING;
            case VigilDraw vigil -> switch (vigil.piece()) {
                case ABSOLVED, CROSS, DAWN -> GROUND;
                case FLAME, SWORD -> STANDING;
                case PILLARS -> LOW_AIR;
            };
            case CalderaTrailDraw _, WinterSpikesDraw _, CitadelTracksDraw _, LandslideLandDraw _ -> GROUND;
            case LandslideRocksDraw rocks -> rocks.inAir() ? HIGH_AIR : GROUND;
            case LandslideLinkDraw _ -> LOW_AIR;
            case LandslideStarsDraw _ -> HIGH_AIR;
            case LandslideLampsDraw _, LandslideForestDraw _ -> GROUND;
            case LandslideMountainDraw _ -> LOW_AIR;
            case LandslideDraw slide -> switch (slide.piece()) {
                case DUST, RUBBLE, CHASM -> GROUND;
                case CRACKS, LIFTED, BURST, CAIRN -> STANDING;
            };
            case WinterBoardDraw winter -> winter.piece() == WinterBoardDraw.Piece.WIND ? HIGH_AIR : GROUND;
            case WinterDraw winter -> winter.piece() == WinterDraw.Piece.STATUE ? STANDING : GROUND;
            case UntouchableScoresDraw _, UntouchableSecondsDraw _ -> GROUND;
            case UntouchableFallDraw _, TowerCutDraw _ -> STANDING;
            case UntouchableDraw untouchable -> switch (untouchable.piece()) {
                case LINE -> GROUND;
                case STROKE, GUARD -> LOW_AIR;
                case GUARD_BROKEN, CLEAVE -> HIGH_AIR;
            };
            case ImmaculateLotusDraw lotus -> lotus.behind() ? GROUND : STANDING;
            case ImmaculatePetalsDraw petals -> petals.inAir() ? HIGH_AIR : GROUND;
            case ImmaculateDraw immaculate -> immaculate.piece() == ImmaculateDraw.Piece.CHIPS ? LOW_AIR : GROUND;
            case TowerSeamDraw _, TowerWakeDraw _ -> HIGH_AIR;
            case TowerDarkDraw _ -> STANDING;
            case CalderaCrustDraw crust -> crust.layer() == CalderaCrustDraw.Layer.BEFORE ? STANDING : GROUND;
            case CalderaDraw caldera -> switch (caldera.piece()) {
                case FISSURES, LAKE, WRECK, BURST, SLAM -> GROUND;
                case SMOKE, FIRE -> STANDING;
                case CORE -> LOW_AIR;
                case RAYS, ERUPTION -> HIGH_AIR;
            };
        };
    }
}
