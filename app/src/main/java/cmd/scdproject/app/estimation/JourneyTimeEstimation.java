package cmd.scdproject.app.estimation;

import cmd.scdproject.app.routing.RouteOption;

import java.util.ArrayList;

/**
 * Provides an approximate end-to-end journey time using the distance and stop
 * information already calculated by RouteSearchRepository.
 *
 * This class does not change route selection, distance calculations or fares.
 */
public class JourneyTimeEstimation {

    private static final double WALKING_SPEED_KMH = 4.5;
    private static final double ESTIMATED_ROAD_DISTANCE_FACTOR = 1.25;
    private static final double MINUTES_PER_HOUR = 60.0;
    private static final double INTERMEDIATE_STOP_DWELL_MINUTES = 0.35;

    public static Estimate estimate(RouteOption route) {

        if (route == null) {
            return new Estimate(0, 0, 0, 0, 0, 0);
        }

        int walkingToMinutes = toMinutes(
                estimateWalkingMinutes(route.walkingToBusKm)
        );

        int walkingFromMinutes = toMinutes(
                estimateWalkingMinutes(route.walkingFromBusKm)
        );

        double busMinutes = 0;
        double waitingMinutes = 0;
        int busCount = 0;

        if (route.segments != null && !route.segments.isEmpty()) {

            busCount = route.segments.size();

            for (RouteOption.RouteSegment segment : route.segments) {

                busMinutes += estimateBusSegmentMinutes(segment);
                waitingMinutes += WaitingTimeEstimation
                        .estimateAverageWaitMinutes(
                                segment.system,
                                segment.routeCode
                        );
            }

        } else {

            busCount = 1;

            busMinutes = estimateBusTravelMinutes(
                    route.busDistanceKm,
                    route.busStops,
                    route.system,
                    route.routeCode
            );

            waitingMinutes = WaitingTimeEstimation
                    .estimateAverageWaitMinutes(
                            route.system,
                            route.routeCode
                    );
        }

        int busTravelMinutes = toMinutes(busMinutes);
        int averageWaitingMinutes = toMinutes(waitingMinutes);
        int transferMinutes = TransferTimeCalculator
                .estimateTransferMinutes(Math.max(0, busCount - 1));

        int totalMinutes = walkingToMinutes
                + busTravelMinutes
                + walkingFromMinutes
                + averageWaitingMinutes
                + transferMinutes;

        return new Estimate(
                walkingToMinutes,
                busTravelMinutes,
                walkingFromMinutes,
                averageWaitingMinutes,
                transferMinutes,
                totalMinutes
        );
    }

    public static int estimateBusSegmentMinutes(
            RouteOption.RouteSegment segment) {

        if (segment == null) {
            return 0;
        }

        return toMinutes(
                estimateBusTravelMinutes(
                        segment.busDistanceKm,
                        segment.busStops,
                        segment.system,
                        segment.routeCode
                )
        );
    }

    private static double estimateWalkingMinutes(double distanceKm) {

        if (distanceKm <= 0) {
            return 0;
        }

        return (distanceKm / WALKING_SPEED_KMH) * MINUTES_PER_HOUR;
    }

    private static double estimateBusTravelMinutes(
            double straightLineDistanceKm,
            ArrayList<RouteOption.CoordinatePoint> stops,
            String system,
            String routeCode) {

        if (straightLineDistanceKm <= 0) {
            return 0;
        }

        double roadDistanceKm =
                straightLineDistanceKm * ESTIMATED_ROAD_DISTANCE_FACTOR;

        double averageSpeedKmh = getAverageBusSpeedKmh(system, routeCode);

        double travelMinutes =
                (roadDistanceKm / averageSpeedKmh) * MINUTES_PER_HOUR;

        int intermediateStops = 0;

        if (stops != null && stops.size() > 2) {
            intermediateStops = stops.size() - 2;
        }

        double stopDwellMinutes =
                intermediateStops * INTERMEDIATE_STOP_DWELL_MINUTES;

        return travelMinutes + stopDwellMinutes;
    }

    private static double getAverageBusSpeedKmh(
            String system,
            String routeCode) {

        String value = ((system == null ? "" : system) + " "
                + (routeCode == null ? "" : routeCode))
                .toLowerCase()
                .replace('-', ' ');

        if (value.contains("railway") || value.contains("kcr")) {
            return 28.0;
        }

        if (value.contains("brt")
                || value.contains("breeze")
                || value.contains("green")
                || value.contains("orange")) {
            return 22.0;
        }

        if (value.contains("pink")) {
            return 17.0;
        }

        if (value.contains("local")) {
            return 16.0;
        }

        if (value.contains("people")) {
            return 18.0;
        }

        return 17.0;
    }

    private static int toMinutes(double minutes) {
        if (minutes <= 0) {
            return 0;
        }
        return (int) Math.round(minutes);
    }

    public static class Estimate {

        public final int walkingToMinutes;
        public final int busTravelMinutes;
        public final int walkingFromMinutes;
        public final int waitingMinutes;
        public final int transferMinutes;
        public final int totalMinutes;

        public Estimate(
                int walkingToMinutes,
                int busTravelMinutes,
                int walkingFromMinutes,
                int waitingMinutes,
                int transferMinutes,
                int totalMinutes) {

            this.walkingToMinutes = walkingToMinutes;
            this.busTravelMinutes = busTravelMinutes;
            this.walkingFromMinutes = walkingFromMinutes;
            this.waitingMinutes = waitingMinutes;
            this.transferMinutes = transferMinutes;
            this.totalMinutes = totalMinutes;
        }
    }
}
