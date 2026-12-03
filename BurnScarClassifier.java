package entity.risk;

import entity.ImageType;

/**
 * Finds burned land in false-colour pictures (Strategy). Owner: Youssef.
 *
 * <p>Fresh burn scars reflect the shortwave-infrared band strongly and visible green weakly,
 * so they show as red-brown: red clearly stronger than both green and blue.</p>
 */
public class BurnScarClassifier implements LandClassifier {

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
        return red >= FalseColour.BURN_MIN_RED
                && red >= green * FalseColour.BURN_RED_RATIO
                && red >= blue * FalseColour.BURN_RED_RATIO;
    }

    @Override
    public boolean isUnusable(int argb) {
        return FalseColour.isCloudOrMissing(argb);
    }
}
