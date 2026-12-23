package cmd.scdproject.app.fare;

/**
 * Stage-based distance fare, as used by local buses: the journey is split
 * into fixed-length stages and every started stage is charged.
 */
public class StageFareStrategy implements FareStrategy {

    private final double stageLengthKm;
    private final int farePerStageRupees;
    private final int minimumFareRupees;
    private final int maximumFareRupees;
    private final String description;

    public StageFareStrategy(
            double stageLengthKm,
            int farePerStageRupees,
            int minimumFareRupees,
            int maximumFareRupees,
            String description) {

        if (!Double.isFinite(stageLengthKm) || stageLengthKm <= 0) {
            throw new IllegalArgumentException("stageLengthKm must be a positive number");
        }
        if (farePerStageRupees < 0) {
            throw new IllegalArgumentException("farePerStageRupees cannot be negative");
        }
        if (minimumFareRupees < 0 || maximumFareRupees < minimumFareRupees) {
            throw new IllegalArgumentException("Invalid minimum/maximum fare range");
        }

        this.stageLengthKm = stageLengthKm;
        this.farePerStageRupees = farePerStageRupees;
        this.minimumFareRupees = minimumFareRupees;
        this.maximumFareRupees = maximumFareRupees;
        this.description = description == null ? "" : description;
    }

    @Override
    public int calculateFare(double distanceKm) {
        double safeDistance = DistanceFareStrategy.normalizeDistance(distanceKm);

        double rawFare;
        if (!Double.isFinite(safeDistance)) {
            rawFare = maximumFareRupees;
        } else {
            double stages = Math.max(1.0, Math.ceil(safeDistance / stageLengthKm));
            rawFare = stages * farePerStageRupees;
        }

        double clamped = Math.min(maximumFareRupees, Math.max(minimumFareRupees, rawFare));
        return (int) Math.round(clamped);
    }

    @Override
    public String getDescription() {
        return description;
    }
}
