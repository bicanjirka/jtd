package td.tower.burst;

import td.path.Vec2;
import td.tower.ShotFlight;

/**
 * A soul or a spark flying home with the damage its passive dealt.
 *
 * @param passive Soulbrand for a soul, Static for a spark
 */
public record Wisp(Vec2 from, Passive passive, ShotFlight flight) {
}
