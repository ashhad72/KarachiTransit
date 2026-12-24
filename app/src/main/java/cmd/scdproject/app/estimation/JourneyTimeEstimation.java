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

    // Calibrated against typical Karachi urban journey times. The previous
    // conservative constants (4.5 km/h walk, 1.25 road factor, 16-22 km/h bus
    // speeds, 0.35 min dwell) overestimated most journeys by ~15-20 minutes.
    private static final double WALKING_SPEED_KMH = 5.0;
    private static final double ESTIMATED_ROAD_DISTANCE_FACTOR = 1.18;
    private static final double MINUTES_PER_HOUR = 60.0;
    private static final double INTERMEDIATE_STOP_DWELL_MINUTES = 0.25;

    // Fixed reduction applied once per journey to the bus travelling time,
    // spread evenly across segments so per-bus and total times stay consistent.
    private static final double BUS_TRAVEL_REDUCTION_MINUTES = 5.0;
    private static final int MIN_BUS_TRAVEL_MINUTES = 1;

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

                busMinutes += estimateBusSegmentMinutes(
                        segment,
                        route.segments.size()
                );
                waitingMinutes += WaitingTimeEstimation
                        .estimateAverageWaitMinutes(
                                segment.system,
                                segment.routeCode
                        );
            }

        } else {

            busCount = 1;

            busMinutes = applyBusTravelReduction(
                    estimateBusTravelMinutes(
                            route.busDistanceKm,
                            route.busStops,
                            route.system,
                            route.routeCode
                    ),
                    1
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

        return estimateBusSegmentMinutes(segment, 1);
    }

    public static int estimateBusSegmentMinutes(
            RouteOption.RouteSegment segment,
            int segmentCount) {

        if (segment == null) {
            return 0;
        }

        double rawMinutes = estimateBusTravelMinutes(
                segment.busDistanceKm,
                segment.busStops,
                segment.system,
                segment.routeCode
        );

        return toMinutes(applyBusTravelReduction(rawMinutes, segmentCount));
    }

    private static double applyBusTravelReduction(
            double rawMinutes,
            int segmentCount) {

        if (rawMinutes <= 0) {
            return 0;
        }

        double reduction = segmentCount > 0
                ? BUS_TRAVEL_REDUCTION_MINUTES / segmentCount
                : BUS_TRAVEL_REDUCTION_MINUTES;

        return Math.max(MIN_BUS_TRAVEL_MINUTES, rawMinutes - reduction);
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
                .toLowerCase(java.util.Locale.ROOT)
                .replace('-', ' ');

        if (value.contains("railway") || value.contains("kcr")) {
            return 32.0;
        }

        if (value.contains("brt")
                || value.contains("breeze")
                || value.contains("green")
                || value.contains("orange")) {
            return 27.0;
        }

        if (value.contains("pink")) {
            return 22.0;
        }

        if (value.contains("local")) {
            return 22.0;
        }

        if (value.contains("people")) {
            return 23.0;
        }

        return 23.0;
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
