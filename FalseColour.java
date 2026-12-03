package entity.risk;

/**
 * Colour rules for NASA's false-colour pictures (MODIS bands 7-2-1). Owner: Youssef.
 *
 * <p>In this band combination water is dark blue to black, healthy vegetation is bright green,
 * burned land is red-brown, and cloud, snow and ice are bright cyan-white. Both classifiers
 * share these rules, so they agree on which pixels are unusable. All thresholds are on the
 * 0-255 channel scale and live here so they can be tuned in one place.</p>
 */
final class FalseColour {

    /** Pixels less opaque than this are missing data (GIBS leaves gaps transparent). */
    static final int MIN_ALPHA = 128;
    /** Cloud: green and blue both at least this bright. */
    static final int CLOUD_MIN_GREEN_BLUE = 170;
    /** Water: no channel brighter than this. */
    static final int WATER_MAX_CHANNEL = 90;
    /** Burn scar: red at least this bright. */
    static final int BURN_MIN_RED = 70;
    /** Burn scar: red must beat green and blue by this factor. */
    static final double BURN_RED_RATIO = 1.3;

    private static final int BYTE = 0xFF;
    private static final int ALPHA_SHIFT = 24;
    private static final int RED_SHIFT = 16;
    private static final int GREEN_SHIFT = 8;

    private FalseColour() {
    }

    static int alpha(int argb) {
        return argb >>> ALPHA_SHIFT & BYTE;
    }

    static int red(int argb) {
        return argb >> RED_SHIFT & BYTE;
    }

    static int green(int argb) {
        return argb >> GREEN_SHIFT & BYTE;
    }

    static int blue(int argb) {
        return argb & BYTE;
    }

    /**
     * Whether a pixel is cloud, snow or missing data.
     *
     * @param argb the pixel colour
     * @return true if it cannot be judged
     */
    static boolean isCloudOrMissing(int argb) {
        if (alpha(argb) < MIN_ALPHA) {
            return true;
        }
        return green(argb) >= CLOUD_MIN_GREEN_BLUE && blue(argb) >= CLOUD_MIN_GREEN_BLUE;
    }
}
