package entity.risk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import entity.ImageType;

/**
 * Known false-colour pixels for the burn scar classifier. Owner: Youssef.
 */
class BurnScarClassifierTest {

    private final BurnScarClassifier classifier = new BurnScarClassifier();

    @Test
    void usesFalseColourPictures() {
        assertEquals(ImageType.FALSE_COLOUR, classifier.imageType());
    }

    @Test
    void redBrownIsBurned() {
        assertTrue(classifier.isAffected(0xFFA04020));
        assertTrue(classifier.isAffected(0xFF783C28));
    }

    @Test
    void greenVegetationAndWaterAreNotBurned() {
        assertFalse(classifier.isAffected(0xFF40A040));
        assertFalse(classifier.isAffected(0xFF102040));
    }

    @Test
    void veryDarkRedIsTooDarkToCount() {
        assertFalse(classifier.isAffected(0xFF401008));
    }

    @Test
    void pinkishSoilWithStrongGreenIsNotBurned() {
        assertFalse(classifier.isAffected(0xFFC0A090));
    }

    @Test
    void cloudIsUnusableAndNotBurned() {
        assertTrue(classifier.isUnusable(0xFFE0F0F0));
        assertFalse(classifier.isAffected(0xFFE0F0F0));
    }

    @Test
    void missingDataIsUnusable() {
        assertTrue(classifier.isUnusable(0x00000000));
        assertTrue(classifier.isUnusable(0x40A04020));
    }
}
