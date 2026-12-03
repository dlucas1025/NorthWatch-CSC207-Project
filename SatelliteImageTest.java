package entity;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import entity.risk.LandClassifier;

/**
 * Tests for the affected and unusable shares of a picture. Owner: Youssef.
 */
class SatelliteImageTest {

    private static final int AFFECTED = 1;
    private static final int CLEAR = 2;
    private static final int CLOUD = 3;
    private static final BoundingBox AREA = new BoundingBox(51, -98, 52, -97);
    private static final LocalDate DATE = LocalDate.of(2022, 5, 2);
    private static final double DELTA = 1e-9;

    /** A classifier that reads the pixel value as a label. */
    private static final LandClassifier LABELS = new LandClassifier() {
        @Override
        public ImageType imageType() {
            return ImageType.FALSE_COLOUR;
        }

        @Override
        public boolean isAffected(int argb) {
            return argb == AFFECTED;
        }

        @Override
        public boolean isUnusable(int argb) {
            return argb == CLOUD;
        }
    };

    private static SatelliteImage image(int width, int height, int... pixels) {
        return new SatelliteImage(ImageType.FALSE_COLOUR, DATE, AREA, width, height, pixels);
    }

    @Test
    void affectedShareIgnoresUnusablePixels() {
        final SatelliteImage picture = image(2, 2, AFFECTED, CLEAR, CLEAR, CLOUD);
        assertEquals(1.0 / 3, picture.affectedFraction(LABELS), DELTA);
        assertEquals(0.25, picture.unusableFraction(LABELS), DELTA);
    }

    @Test
    void allCloudGivesZeroAffectedAndFullyUnusable() {
        final SatelliteImage picture = image(2, 1, CLOUD, CLOUD);
        assertEquals(0.0, picture.affectedFraction(LABELS), DELTA);
        assertEquals(1.0, picture.unusableFraction(LABELS), DELTA);
    }

    @Test
    void emptyPictureGivesZeros() {
        final SatelliteImage picture = image(0, 0);
        assertEquals(0.0, picture.affectedFraction(LABELS), DELTA);
        assertEquals(0.0, picture.unusableFraction(LABELS), DELTA);
    }

    @Test
    void pixelsAreCopiedInAndOut() {
        final int[] pixels = {AFFECTED, CLEAR};
        final SatelliteImage picture = image(2, 1, pixels);
        pixels[0] = CLOUD;
        final int[] out = picture.getPixels();
        out[1] = CLOUD;
        assertArrayEquals(new int[] {AFFECTED, CLEAR}, picture.getPixels());
    }

    @Test
    void wrongPixelCountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> image(2, 2, CLEAR));
    }
}
