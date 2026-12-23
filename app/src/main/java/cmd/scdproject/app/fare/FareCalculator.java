
package cmd.scdproject.app.fare;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import cmd.scdproject.app.models.FareRule;
import cmd.scdproject.app.routing.RouteOption;

/**
 * Single entry point for bus fare estimates.
 *
 * Fare values are default policy estimates in PKR.
 * Some values are provisional because a complete official fare table
 * is not publicly available.
 *
 * Connecting journeys are charged per boarded bus.
 * Each segment is calculated independently, and the total is the
 * sum of the individual fares.
 */
public final class FareCalculator {

    // Green Line BRT:
    // Reported maximum fare is Rs. 55.
    // Exact station-to-station fare slabs are not verified.
    // This is a provisional estimate, not an exact distance-based calculation.
    private static final FareStrategy GREEN_LINE_FARE_STRATEGY =
            new FixedFareStrategy(
                    55,
                    "maximum reported fare (provisional estimate)"
            );

    // Orange Line BRT:
    // Reported flat fare of Rs. 20.
    private static final FareStrategy ORANGE_LINE_FARE_STRATEGY =
            new FixedFareStrategy(
                    20,
                    "reported flat fare"
            );

    // People's Bus Service:
    // Reported Rs. 80 up to 15 km and Rs. 120 above 15 km.
    private static final FareStrategy PEOPLES_BUS_FARE_STRATEGY =
            new DistanceFareStrategy(
                    "reported distance slabs",
                    Arrays.asList(
                            new FareRule(15.0, 80),
                            new FareRule(Double.POSITIVE_INFINITY, 120)
                    )
            );

    // White EV Bus:
    // Uses the reported People's Bus fare structure.
    private static final FareStrategy EV_BUS_FARE_STRATEGY =
            new DistanceFareStrategy(
                    "reported distance slabs",
                    Arrays.asList(
                            new FareRule(15.0, 80),
                            new FareRule(Double.POSITIVE_INFINITY, 120)
                    )
            );

    // Double Decker Bus:
    // Uses the reported Rs. 80 / Rs. 120 fare structure.
    private static final FareStrategy DOUBLE_DECKER_FARE_STRATEGY =
            new DistanceFareStrategy(
                    "reported distance slabs",
                    Arrays.asList(
                            new FareRule(15.0, 80),
                            new FareRule(Double.POSITIVE_INFINITY, 120)
                    )
            );

    // Pink Bus:
    // Reported flat fare of Rs. 50.
    private static final FareStrategy PINK_BUS_FARE_STRATEGY =
            new FixedFareStrategy(
                    50,
                    "reported flat fare"
            );

    // Local Bus Service:
    // Rs. 15 per started 3 km stage, Rs. 30 minimum, Rs. 120 cap.
    // These are provisional project policy values.
    private static final FareStrategy LOCAL_BUS_FARE_STRATEGY =
            new DistanceFareStrategy(
                    "local bus distance slabs",
                    Arrays.asList(
                            new FareRule(10.0, 50),
                            new FareRule(Double.POSITIVE_INFINITY, 70)
                    )
            );

    // Karachi Circular Railway:
    // No verified fare policy available for this implementation.
    private static final FareStrategy RAIL_FARE_STRATEGY =
            new FixedFareStrategy(
                    60,
                    "placeholder flat fare"
            );

    private FareCalculator() {
    }

    /**
     * Estimates the fare for a route option.
     *
     * For connected journeys, every segment is priced independently.
     * The total fare is the sum of all segment fares.
     */
    public static FareQuote estimate(RouteOption routeOption) {

        if (routeOption == null) {
            return estimate(null, null, 0);
        }

        if (routeOption.segments != null
                && !routeOption.segments.isEmpty()) {

            List<FareLeg> legs = new ArrayList<>();

            for (RouteOption.RouteSegment segment : routeOption.segments) {

                if (segment == null) {
                    continue;
                }

                legs.add(
                        calculateLeg(
                                segment.system,
                                segment.routeCode,
                                segment.busDistanceKm
                        )
                );
            }

            if (!legs.isEmpty()) {
                return new FareQuote(legs);
            }
        }

        // Fallback for routes without segment data.
        return estimate(
                routeOption.system,
                routeOption.routeCode,
                routeOption.busDistanceKm
        );
    }

    /**
     * Estimates the fare for a single-bus journey.
     */
    public static FareQuote estimate(
            String system,
            String routeCode,
            double busDistanceKm
    ) {
        return new FareQuote(
                Collections.singletonList(
                        calculateLeg(system, routeCode, busDistanceKm)
                )
        );
    }

    /**
     * Calculates the fare for one boarded bus.
     */
    public static FareLeg calculateLeg(
            String system,
            String routeCode,
            double busDistanceKm
    ) {

        ServiceCategory category = classify(system, routeCode);

        FareStrategy strategy = strategyFor(system, routeCode);

        int fareRupees = strategy.calculateFare(busDistanceKm);

        return new FareLeg(
                fareRupees,
                category,
                strategy.getDescription(),
                system,
                routeCode,
                busDistanceKm
        );
    }

    /**
     * Maps a route to its general service category.
     */
    public static ServiceCategory classify(
            String system,
            String routeCode
    ) {

        String normalizedSystem = normalize(system);
        String normalizedCode = normalize(routeCode);

        if (normalizedSystem.contains("circular railway")
                || normalizedSystem.contains("railway")
                || normalizedSystem.contains("kcr")) {

            return ServiceCategory.RAIL;
        }

        if (normalizedSystem.contains("local")
                || normalizedCode.startsWith("d-")
                || normalizedCode.startsWith("a-")
                || normalizedCode.startsWith("g-")) {

            return ServiceCategory.LOCAL_BUS;
        }

        if (normalizedSystem.contains("brt")
                || normalizedSystem.contains("breeze")
                || normalizedCode.equals("green")
                || normalizedCode.equals("orange")
                || normalizedCode.equals("red")) {

            return ServiceCategory.BRT;
        }

        return ServiceCategory.CITY_BUS;
    }

    /**
     * Selects the correct fare strategy using both system and route code.
     */
    private static FareStrategy strategyFor(
            String system,
            String routeCode
    ) {

        String normalizedSystem = normalize(system);
        String normalizedCode = normalize(routeCode);

        // Pink Bus
        if (normalizedSystem.contains("pink")
                || normalizedCode.contains("pink")) {

            return PINK_BUS_FARE_STRATEGY;
        }

        // Double Decker
        if (normalizedSystem.contains("double decker")
                || normalizedCode.contains("double decker")
                || normalizedCode.contains("double-decker")) {

            return DOUBLE_DECKER_FARE_STRATEGY;
        }

        // White EV Bus
        if (normalizedSystem.contains("ev")
                || normalizedCode.startsWith("ev")) {

            return EV_BUS_FARE_STRATEGY;
        }

        // Orange Line
        if (normalizedSystem.contains("orange")
                || normalizedCode.equals("orange")
                || normalizedCode.contains("orange line")) {

            return ORANGE_LINE_FARE_STRATEGY;
        }

        // Green Line
        if (normalizedSystem.contains("green")
                || normalizedCode.equals("green")
                || normalizedCode.contains("green line")) {

            return GREEN_LINE_FARE_STRATEGY;
        }

        // Karachi Circular Railway
        if (classify(system, routeCode) == ServiceCategory.RAIL) {
            return RAIL_FARE_STRATEGY;
        }

        // Local Bus Service
        if (classify(system, routeCode) == ServiceCategory.LOCAL_BUS) {
            return LOCAL_BUS_FARE_STRATEGY;
        }

        // People's Bus Service and other city buses
        return PEOPLES_BUS_FARE_STRATEGY;
    }

    private static String normalize(String value) {
        return value == null
                ? ""
                : value.trim().toLowerCase(Locale.ROOT);
    }
}
