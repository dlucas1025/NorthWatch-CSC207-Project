package entity.risk;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import entity.Community;
import entity.FireDetection;
import entity.Hazard;
import entity.RiskAssessment;
import entity.RiskFactor;

/**
 * Wildfire rules (Strategy). Owner: Hamza.
 *
 * <p>Starting points, to tune and document in the README:</p>
 * <ul>
 *   <li>Distance to nearest fire: under 10 km +60, 10-25 km +40, 25-50 km +25, 50-100 km +10</li>
 *   <li>Wind blowing from the fire toward the community (within 45 degrees) +20</li>
 *   <li>10 or more detections in the radius +10</li>
 *   <li>Any detection of 100 MW or more +10</li>
 * </ul>
 */
public class WildfireRiskModel implements RiskModel<FireConditions> {

    private static final double NEAR_KM = 10;
    private static final double CLOSE_KM = 25;
    private static final double MEDIUM_KM = 50;
    private static final double FAR_KM = 100;

    private static final int NEAR_POINTS = 60;
    private static final int CLOSE_POINTS = 40;
    private static final int MEDIUM_POINTS = 25;
    private static final int FAR_POINTS = 10;

    private static final double WIND_TOLERANCE_DEG = 45;
    private static final int WIND_POINTS = 20;

    private static final int MANY_FIRES = 10;
    private static final int MANY_FIRES_POINTS = 10;

    private static final double INTENSE_MW = 100;
    private static final int INTENSE_POINTS = 10;

    private static final double HALF_TURN = 180;
    private static final double FULL_TURN = 360;

    @Override
    public RiskAssessment assess(Community community, FireConditions conditions, LocalDate day) {
        final List<RiskFactor> factors = new ArrayList<>();
        final List<FireDetection> fires = conditions.fires();

        if (fires == null || fires.isEmpty()) {
            factors.add(new RiskFactor("No fires detected in the search area", 0));
            return new RiskAssessment(community, Hazard.WILDFIRE, day, factors);
        }

        final FireDetection nearest = fires.stream()
                .min(Comparator.comparingDouble(fire -> fire.distanceKmTo(community)))
                .orElseThrow();

        factors.add(distanceFactor(nearest.distanceKmTo(community)));
        factors.add(windFactor(community, nearest, conditions.windFromDeg()));

        if (fires.size() >= MANY_FIRES) {
            factors.add(new RiskFactor(fires.size() + " fire detections in the search area",
                    MANY_FIRES_POINTS));
        }
        final double peakMw = fires.stream()
                .mapToDouble(FireDetection::radiativePowerMw)
                .max()
                .orElse(0);
        if (peakMw >= INTENSE_MW) {
            factors.add(new RiskFactor(
                    String.format("Intense fire detected (%.0f MW)", peakMw), INTENSE_POINTS));
        }
        return new RiskAssessment(community, Hazard.WILDFIRE, day, factors);
    }

    private static RiskFactor distanceFactor(double km) {
        final int points;
        if (km < NEAR_KM) {
            points = NEAR_POINTS;
        } else if (km < CLOSE_KM) {
            points = CLOSE_POINTS;
        } else if (km < MEDIUM_KM) {
            points = MEDIUM_POINTS;
        } else if (km < FAR_KM) {
            points = FAR_POINTS;
        } else {
            points = 0;
        }
        return new RiskFactor(String.format("Nearest fire is %.0f km away", km), points);
    }

    private static RiskFactor windFactor(Community community, FireDetection nearest, double windFromDeg) {
        // Wind coming FROM the fire's side of the community carries the fire toward the community.
        final double bearingToFire = community.bearingTo(nearest.latitude(), nearest.longitude());
        if (angleBetween(windFromDeg, bearingToFire) <= WIND_TOLERANCE_DEG) {
            return new RiskFactor("Wind is blowing from the nearest fire toward the community", WIND_POINTS);
        }
        return new RiskFactor("Wind is not blowing the nearest fire toward the community", 0);
    }

    /**
     * Smallest angle between two compass directions.
     *
     * @param a a direction in degrees
     * @param b another direction in degrees
     * @return 0 to 180 degrees
     */
    static double angleBetween(double a, double b) {
        final double diff = ((a - b) % FULL_TURN + FULL_TURN) % FULL_TURN;
        if (diff > HALF_TURN) {
            return FULL_TURN - diff;
        }
        return diff;
    }
}
