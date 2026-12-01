package entity.risk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import entity.Community;
import entity.FireDetection;
import entity.RiskAssessment;
import entity.RiskLevel;

class WildfireRiskModelTest {

    private static final LocalDate DAY = LocalDate.of(2025, 7, 1);
    private static final Community TOWN = new Community("test-town", "Test Town", "MB", 50.0, -100.0);
    private static final double KM_PER_DEG_LAT = 111.19;

    private final WildfireRiskModel model = new WildfireRiskModel();

    /** A fire due north of the town, about the given distance away. */
    private static FireDetection fireNorth(double km, double mw) {
        return new FireDetection(50.0 + km / KM_PER_DEG_LAT, -100.0, LocalDateTime.of(2025, 7, 1, 12, 0),
                "high", mw);
    }

    private RiskAssessment assess(List<FireDetection> fires, double windFromDeg) {
        return model.assess(TOWN, new FireConditions(fires, windFromDeg, 100), DAY);
    }

    @Test
    void noFiresRatesLow() {
        final RiskAssessment result = assess(List.of(), 0);
        assertEquals(0, result.getScore());
        assertEquals(RiskLevel.LOW, result.getLevel());
    }

    @Test
    void distanceBandsScoreCorrectly() {
        // Wind from south (180) is away from a fire to the north, so only distance counts.
        assertEquals(60, assess(List.of(fireNorth(5, 10)), 180).getScore());
        assertEquals(40, assess(List.of(fireNorth(15, 10)), 180).getScore());
        assertEquals(25, assess(List.of(fireNorth(40, 10)), 180).getScore());
        assertEquals(10, assess(List.of(fireNorth(75, 10)), 180).getScore());
        assertEquals(0, assess(List.of(fireNorth(150, 10)), 180).getScore());
    }

    @Test
    void windTowardCommunityAddsPoints() {
        // Fire is due north (bearing 0), so wind FROM the north blows it toward town.
        assertEquals(80, assess(List.of(fireNorth(5, 10)), 0).getScore());
        assertEquals(80, assess(List.of(fireNorth(5, 10)), 45).getScore());
        assertEquals(60, assess(List.of(fireNorth(5, 10)), 46).getScore());
    }

    @Test
    void windComparisonWrapsAroundNorth() {
        assertEquals(80, assess(List.of(fireNorth(5, 10)), 350).getScore());
        assertEquals(60, assess(List.of(fireNorth(5, 10)), 314).getScore());
    }

    @Test
    void manyDetectionsAddPoints() {
        final List<FireDetection> fires = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            fires.add(fireNorth(75, 10));
        }
        assertEquals(20, assess(fires, 180).getScore());
        assertEquals(10, assess(fires.subList(0, 9), 180).getScore());
    }

    @Test
    void intenseFireAddsPoints() {
        assertEquals(20, assess(List.of(fireNorth(75, 100)), 180).getScore());
        assertEquals(10, assess(List.of(fireNorth(75, 99.9)), 180).getScore());
    }

    @Test
    void closeFireWithWindTowardTownIsSevereAndScoreIsCapped() {
        final List<FireDetection> fires = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            fires.add(fireNorth(5, 150));
        }
        final RiskAssessment result = assess(fires, 0);
        assertEquals(RiskAssessment.MAX_SCORE, result.getScore());
        assertEquals(RiskLevel.SEVERE, result.getLevel());
        assertTrue(result.getFactors().size() >= 4);
    }

    @Test
    void usesNearestFireNotFirstInList() {
        final RiskAssessment result = assess(List.of(fireNorth(75, 10), fireNorth(5, 10)), 180);
        assertEquals(60, result.getScore());
    }
}