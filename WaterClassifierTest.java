package entity.risk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import entity.ImageType;

/**
 * Known false-colour pixels for the water classifier. Owner: Youssef.
 */
class WaterClassifierTest {

    private final WaterClassifier classifier = new WaterClassifier();

    @Test
    void usesFalseColourPictures() {
        assertEquals(ImageType.FALSE_COLOUR, classifier.imageType());
    }

    @Test
    void darkBlueIsWater() {
        assertTrue(classifier.isAffected(0xFF102040));
        assertTrue(classifier.isAffected(0xFF000000));
    }

    @Test
    void vegetationAndBurnScarsAreNotWater() {
        assertFalse(classifier.isAffected(0xFF40A040));
        assertFalse(classifier.isAffected(0xFFA04020));
    }

    @Test
    void darkRedIsNotWater() {
        assertFalse(classifier.isAffected(0xFF502010));
    }

    @Test
    void brightBlueIsNotWater() {
        assertFalse(classifier.isAffected(0xFF3060C0));
    }

    @Test
    void cloudAndTransparentPixelsAreUnusable() {
        assertTrue(classifier.isUnusable(0xFFE0F0F0));
        assertTrue(classifier.isUnusable(0xFFFFFFFF));
        assertTrue(classifier.isUnusable(0x00102040));
        assertFalse(classifier.isAffected(0x00102040));
    }

    @Test
    void landAndWaterAreUsable() {
        assertFalse(classifier.isUnusable(0xFF102040));
        assertFalse(classifier.isUnusable(0xFF40A040));
    }
}
