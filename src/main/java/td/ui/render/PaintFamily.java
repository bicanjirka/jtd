package td.ui.render;

/**
 * Which share of the paint a board visual is charged to: the performance harness times the paint by family and holds
 * each to a share of the budget, so one family cannot eat another's room. What the frame paints ahead of its scene (the
 * ground, the path marks, the cell highlight, the zone patches) and the board's flash are charged by the painter.
 */
public enum PaintFamily {
    /** The ground and what lies flat on it: zone patches, shadows, outlines, wakes, lit ground. */
    GROUND_AND_FIELDS,
    /** What stands on a zone. */
    ON_ZONES,
    /** Towers and their life: grounds, kept pictures, moments, the nest and its birds. */
    TOWERS,
    /** Enemies and what is on them: bodies, corpses, statuses, casts, hexes. */
    ENEMIES,
    /** Shots in flight, what they do where they land, fire, and the board's flash. */
    SHOTS_IMPACTS_FIRE,
    /**
     * What the player reads: bars, badges, pips, marks, damage numbers, the selection, path marks and the cell
     * highlight.
     */
    SIGNALS;

    public static PaintFamily of(BoardDraw draw) {
        return switch (draw) {
            // The kinds every frame holds most of come first: the switch tries its cases in turn.
            case TowerGroundDraw _, TowerSpriteDraw _ -> TOWERS;
            case EnemyDraw _ -> ENEMIES;
            case EnemyOverlayDraw overlay -> OverlayFamilies.of(overlay);
            case TowerEffectDraw effect -> TowerEffectFamilies.of(effect);
            case UpgradeArrowDraw _, DamageNumberDraw _ -> SIGNALS;
            case ZoneStandingDraw _ -> ON_ZONES;
            case ProjectileDraw _, CritSparkDraw _, BlastGroundDraw _ -> SHOTS_IMPACTS_FIRE;
        };
    }

    /** The families of what is drawn round an enemy. */
    private static final class OverlayFamilies {

        private OverlayFamilies() {
        }

        static PaintFamily of(EnemyOverlayDraw overlay) {
            return switch (overlay) {
                case EnemyBarsDraw _, RankBadgeDraw _, AffixPipsDraw _, SilenceMarkDraw _ -> SIGNALS;
                case EnemyRingDraw ring -> ring.look() == MarkerLook.SELECTION ? SIGNALS : ENEMIES;
                case EnemyEmissionDraw _, EnemyTintDraw _, EnemyIceDraw _, EnemyEggDraw _, EnemyBurstDraw _,
                     EffectPulseDraw _, CastReleaseDraw _, EnemyBeltDraw _,
                     EnemyRimDraw _, EnemyHoldDraw _, EnemyHeatDraw _, CastGatherDraw _,
                     ShovedDraw _, BossDraw _ -> ENEMIES;
                case AuraBreathDraw _ -> GROUND_AND_FIELDS;
                case MissMarkDraw _ -> SHOTS_IMPACTS_FIRE;
            };
        }
    }

    /** The families of what a tower sends or does, and what moves round it. */
    private static final class TowerEffectFamilies {

        private TowerEffectFamilies() {
        }

        static PaintFamily of(TowerEffectDraw effect) {
            return switch (effect) {
                case TowerMomentDraw _, NestDraw _, FlockDraw _, TowerDepartDraw _,
                     TowerGlowDraw _, TowerCutDraw _, TowerSeamDraw _ -> TOWERS;
                case ShadowDraw _, WardOutlineDraw _, IceWakeDraw _, LightEdgeDraw _, LitEnemyDraw _ ->
                        GROUND_AND_FIELDS;
                case HexAuraDraw _, DoomHeadDraw _ -> ENEMIES;
                case FrostDraw _ -> SHOTS_IMPACTS_FIRE;
                case RefundMarkDraw _, TowerGaugeDraw _ -> SIGNALS;
                case BulletDraw _, TracerDraw _, LaserDraw _, BeamDraw _, CannonballDraw _, SpellDraw _, BlastDraw _,
                     RingDraw _, ExecutionDraw _, FlameDraw _ -> SHOTS_IMPACTS_FIRE;
            };
        }
    }
}
