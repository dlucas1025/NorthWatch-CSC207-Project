package entity;

import java.time.LocalDate;

import entity.risk.LandClassifier;

/**
 * A satellite picture of an area on a date. Owner: Youssef.
 *
 * <p>Holds raw ARGB pixel values rather than a java.awt BufferedImage so the entity
 * layer has no GUI imports; the view converts the pixels for display.</p>
 */
public final class SatelliteImage {

    private final ImageType type;
    private final LocalDate date;
    private final BoundingBox area;
    private final int width;
    private final int height;
    private final int[] pixels;

    /**
     * Creates the image.
     *
     * @param type   picture type
     * @param date   the date it shows
     * @param area   the area it covers
     * @param width  pixels across
     * @param height pixels down
     * @param pixels ARGB values, row by row from the top-left; length width * height
     */
    public SatelliteImage(ImageType type, LocalDate date, BoundingBox area, int width, int height, int[] pixels) {
        if (pixels.length != width * height) {
            throw new IllegalArgumentException("pixels must have width * height values");
        }
        this.type = type;
        this.date = date;
        this.area = area;
        this.width = width;
        this.height = height;
        this.pixels = pixels.clone();
    }

    public ImageType getType() {
        return type;
    }

    public LocalDate getDate() {
        return date;
    }

    public BoundingBox getArea() {
        return area;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    /**
     * A copy of the pixel values.
     *
     * @return ARGB values, row by row
     */
    public int[] getPixels() {
        return pixels.clone();
    }

    /**
     * Share of usable pixels that the classifier marks as affected (flooded or burned).
     *
     * <p>Pixels the classifier cannot judge (cloud, no data) are left out, so a half-cloudy
     * picture still gives a fair share of the land that can be seen.</p>
     *
     * @param classifier the rule for one hazard
     * @return a fraction from 0 to 1; 0 if no pixel is usable
     */
    public double affectedFraction(LandClassifier classifier) {
        int usable = 0;
        int affected = 0;
        for (final int argb : pixels) {
            if (!classifier.isUnusable(argb)) {
                usable++;
                if (classifier.isAffected(argb)) {
                    affected++;
                }
            }
        }
        if (usable == 0) {
            return 0;
        }
        return (double) affected / usable;
    }

    /**
     * Share of pixels hidden by cloud or missing data.
     *
     * @param classifier the rule for one hazard
     * @return a fraction from 0 to 1; 0 for an empty picture
     */
    public double unusableFraction(LandClassifier classifier) {
        if (pixels.length == 0) {
            return 0;
        }
        int unusable = 0;
        for (final int argb : pixels) {
            if (classifier.isUnusable(argb)) {
                unusable++;
            }
        }
        return (double) unusable / pixels.length;
    }
}
