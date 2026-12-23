package cmd.scdproject.app.fare;

/** Flat fare that does not depend on the distance travelled. */
public class FixedFareStrategy implements FareStrategy {

    private final int fareRupees;
    private final String description;

    public FixedFareStrategy(int fareRupees, String description) {
        if (fareRupees < 0) {
            throw new IllegalArgumentException("fareRupees cannot be negative");
        }

        this.fareRupees = fareRupees;
        this.description = description == null ? "" : description;
    }

    @Override
    public int calculateFare(double distanceKm) {
        return fareRupees;
    }

    @Override
    public String getDescription() {
        return description;
    }
}
