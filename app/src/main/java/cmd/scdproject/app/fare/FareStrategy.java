package cmd.scdproject.app.fare;

/** A pricing rule that converts a bus travel distance into a fare in PKR. */
public interface FareStrategy {

    int calculateFare(double distanceKm);

    /** Short, human-readable description of how the fare is worked out. */
    String getDescription();
}
