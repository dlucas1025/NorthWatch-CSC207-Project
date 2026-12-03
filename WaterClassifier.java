package entity.risk;

import entity.ImageType;

/**
 * Finds water in false-colour pictures (Strategy). Owner: Youssef.
 *
 * <p>Water absorbs the infrared bands, so it shows as dark blue or black: every channel is dark
 * and blue is at least as strong as red. Comparing a "before" picture with an "after" picture
 * shows how far water spread during a flood.</p>
 *
 * <p>False colour is used instead of the flood-map layer because its colours follow a published
 * band rule rather than a legend that GIBS may restyle, and because cloud is easy to spot.</p>
 */
public class WaterClassifier implements LandClassifier {

    @Override
    public ImageType imageType() {
        return ImageType.FALSE_COLOUR;
    }

    @Override
    public boolean isAffected(int argb) {
        if (isUnusable(argb)) {
            return false;
        }
        final int red = FalseColour.red(argb);
        final int green = FalseColour.green(argb);
        final int blue = FalseColour.blue(argb);
        final boolean dark = Math.max(red, Math.max(green, blue)) <= FalseColour.WATER_MAX_CHANNEL;
        return dark && blue >= red;
    }

    @Override
    public boolean isUnusable(int argb) {
        return FalseColour.isCloudOrMissing(argb);
    }
}
