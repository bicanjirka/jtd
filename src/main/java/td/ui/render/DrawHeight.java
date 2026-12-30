package td.ui.render;

/**
 * How high a board visual stands, lowest first: the board paints height by height and, inside one, from the far edge
 * to the near one. What belongs to a tower or an enemy stands at its foot, so it is painted with it.
 */
enum DrawHeight {
    /** Flat on the ground, under everything that stands. */
    GROUND,
    /** Towers, enemies and what is on them or moves at them, and what stands on the level's place. */
    STANDING,
    /** What flies or rises a little: shots, beams, a shell's blast. */
    LOW_AIR,
    /** What the player reads off an enemy or a tower: bars, badges, marks. */
    SIGNAL,
    /** What towers over the board: an Aerie's birds, missiles, a bolt from the sky, a nuke's cloud. */
    HIGH_AIR,
    /** What the player reads above everything: the damage a hit dealt. */
    NUMBER;

    static DrawHeight of(BoardDraw draw) {
        return switch (draw) {
            // The kinds every frame holds most of come first: the switch tries its cases in turn.
            case TowerGroundDraw _ -> GROUND;
            case TowerSpriteDraw _, EnemyBodyDraw _ -> STANDING;
            case EnemyBarsDraw _, RankBadgeDraw _, AffixPipsDraw _, MissMarkDraw _,
                 SilenceMarkDraw _, RuneSignDraw _, RefundMarkDraw _, PointedOutDraw _, TowerGaugeDraw _, UpgradeArrowDraw _,
                 EnemyBeltDraw _ -> SIGNAL;
            case EnemyRingDraw ring -> ring.look() == MarkerLook.SELECTION ? SIGNAL : GROUND;
            case BlastGroundDraw _, ScorchDraw _, RingDraw _, ShadowDraw _, WardOutlineDraw _, IceWakeDraw _,
                 SpellBlastGroundDraw _, LightEdgeDraw _, AuraBreathDraw _ -> GROUND;
            // A daze's beads circle over the ice that may enclose the body, as the egg round both does.
            case EnemyEmissionDraw emission -> emission.look() == EnemyEmissionLook.DAZE ? LOW_AIR : STANDING;
            case EnemyFadeDraw _, EnemyTintDraw _,
                 EnemyBurstDraw _, ArrivalDraw _, CastReleaseDraw _, CritSparkDraw _,
                 LitEnemyDraw _, CasingDraw _, SteamDraw _, ShellCarryDraw _, MuzzleBlastDraw _, MuzzleFlameDraw _,
                 FootDustDraw _, PumpSteamDraw _, TowerDepartDraw _, TowerBandDraw _, TowerSnagDraw _,
                 EnemyHoldDraw _, EnemyShieldMouthDraw _, EnemyHeatDraw _, EnemyRimDraw _, CastGatherDraw _,
                 FlameDraw _, ShovedDraw _ -> STANDING;
            case BeamDraw _, CasterBoltDraw _, TracerDraw _, BulletDraw _, BulletHitDraw _, ShockWakeDraw _, ExecutionDraw _, LaserDraw _, StoneDraw _, ShellDraw _, ArrowDraw _,
                 SpellOrbDraw _, ArcJumpDraw _, SpellBlastDraw _, CurseDraw _, HexAuraDraw _, EnemyIceDraw _, EnemyEggDraw _, EnemyShieldBreakDraw _,
                 DoomHeadDraw _, EffigyDollDraw _, EnemyHiddenDraw _ -> LOW_AIR;
            case ZoneStandingDraw piece -> piece.lies() ? GROUND : STANDING;
            case ShockDraw shock -> shock.belowWhatStands() ? STANDING : LOW_AIR;
            case BlastDraw blast -> blast.look() == BlastLook.NUKE ? HIGH_AIR : LOW_AIR;
            // A Storm Cloud lasts over the crowd: what the player reads off enemies and towers stands over it.
            case StormCloudDraw _ -> LOW_AIR;
            case FlockDraw _, EagleFlightDraw _, MissileDraw _, ThunderboltDraw _, PlaneDraw _ -> HIGH_AIR;
            case CaptiveDraw captive -> captive.flies() ? HIGH_AIR : LOW_AIR;
            case CaptivePassDraw pass -> of(pass.captive());
            // It falls from the sky, over whatever stands; the bars of whom it burns stay in sight.
            case DragonFireDraw _ -> LOW_AIR;
            case ShatterDraw _ -> LOW_AIR;
            case TowerIceDraw _ -> LOW_AIR;
            case FrostTrailDraw _, LaneEndDraw _ -> GROUND;
            case IceFrontDraw front -> front.coversWhatStands() ? LOW_AIR : GROUND;
            case BlizzardDraw blizzard -> blizzard.layer() == BlizzardDraw.Layer.SNOW ? GROUND : HIGH_AIR;
            case BossDraw boss -> boss.drawHeight();
            case DamageNumberDraw _ -> NUMBER;
            case TowerSeamDraw _, TowerWakeDraw _ -> HIGH_AIR;
            case TowerDarkDraw _, TowerCutDraw _, MoraleDraw _ -> STANDING;
            case MenhirDraw stone -> stone.fall() < 1f ? HIGH_AIR : STANDING;
            case MenhirGroundDraw _ -> GROUND;
            case AimGroundDraw _ -> GROUND;
            case AimSignDraw _ -> SIGNAL;
            case BreachDraw _ -> GROUND;
            case AmberDraw amber -> amber.lies() ? GROUND : STANDING;
            case AmberTakeDraw _, HoneyCatchDraw _, LoftDraw _ -> STANDING;
            case HoneyDraw honey -> honey.lies() ? GROUND : STANDING;
            case SplashDraw splash -> splash.lies() ? GROUND : LOW_AIR;
            case ThrownLightDraw _ -> GROUND;
            case PlaneShadowDraw _ -> GROUND;
            case SceneryDraw _ -> STANDING;
            case EdgeDraw edge -> of(edge.draw());
        };
    }
}
