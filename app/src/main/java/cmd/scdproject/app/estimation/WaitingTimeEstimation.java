package cmd.scdproject.app.estimation;

/**
 * Estimates the average time spent waiting for a bus.
 * These are provisional averages because live bus timetables are not yet
 * available in the application.
 */
public class WaitingTimeEstimation {

    // Typical Karachi bus headways are ~10-15 minutes on major corridors,
    // giving an average wait of about 6 minutes per boarding.
    private static final double DEFAULT_AVERAGE_WAIT_MINUTES = 6.0;

    private WaitingTimeEstimation() {
    }

    public static double estimateAverageWaitMinutes(
            String system,
            String routeCode) {

        // Until route-specific headway data is available, use one consistent
        // average wait for each bus boarding rather than inventing schedules.
        return DEFAULT_AVERAGE_WAIT_MINUTES;
    }
}