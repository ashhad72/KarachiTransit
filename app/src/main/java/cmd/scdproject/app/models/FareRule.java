package cmd.scdproject.app.models;

/**
 * One distance slab used by the distance-based fare strategy:
 * journeys up to {@link #maxDistanceKm} cost {@link #fareRupees}.
 *
 * <p>{@link Double#POSITIVE_INFINITY} is allowed for the final, open-ended
 * slab.</p>
 */
public class FareRule {

    public final double maxDistanceKm;
    public final int fareRupees;

    public FareRule(double maxDistanceKm, int fareRupees) {
        if (Double.isNaN(maxDistanceKm) || maxDistanceKm <= 0) {
            throw new IllegalArgumentException("maxDistanceKm must be a positive number");
        }
        if (fareRupees < 0) {
            throw new IllegalArgumentException("fareRupees cannot be negative");
        }

        this.maxDistanceKm = maxDistanceKm;
        this.fareRupees = fareRupees;
    }
}
