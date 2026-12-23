
package cmd.scdproject.app.repository;

import cmd.scdproject.app.database.TransitDatabase;
import cmd.scdproject.app.database.entities.BusRouteEntity;
import cmd.scdproject.app.database.entities.BusStopEntity;
import cmd.scdproject.app.database.entities.RouteStopEntity;
import cmd.scdproject.app.routing.RouteOption;
import cmd.scdproject.app.utils.DistanceUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RouteSearchRepository {

    private final TransitDatabase database;

    private static final double MAX_WALKING_DISTANCE_KM = 2.0;
    private static final double CONNECTION_PRIORITY_THRESHOLD = 0.80;
    private static final int MAX_CONNECTED_RESULTS = 2;

    public RouteSearchRepository(TransitDatabase database) {
        this.database = database;
    }

    public List<RouteOption> findDirectRoutes(
            double startLatitude,
            double startLongitude,
            double destinationLatitude,
            double destinationLongitude,
            int limit) {

        return findRoutes(
                startLatitude,
                startLongitude,
                destinationLatitude,
                destinationLongitude,
                limit
        );
    }

    public List<RouteOption> findRoutes(
            double startLatitude,
            double startLongitude,
            double destinationLatitude,
            double destinationLongitude,
            int limit) {

        List<BusStopEntity> allStops =
                database.busStopDao().getAllStops();

        List<BusRouteEntity> allRoutes =
                database.busRouteDao().getAllRoutes();

        Map<Integer, BusStopEntity> stopMap = new HashMap<>();
        Map<Integer, Double> startDistances = new HashMap<>();
        Map<Integer, Double> destinationDistances = new HashMap<>();

        for (BusStopEntity stop : allStops) {

            stopMap.put(stop.stopId, stop);

            startDistances.put(
                    stop.stopId,
                    DistanceUtils.calculateDistance(
                            startLatitude,
                            startLongitude,
                            stop.latitude,
                            stop.longitude
                    )
            );

            destinationDistances.put(
                    stop.stopId,
                    DistanceUtils.calculateDistance(
                            destinationLatitude,
                            destinationLongitude,
                            stop.latitude,
                            stop.longitude
                    )
            );
        }

        List<RouteDirection> directions =
                buildRouteDirections(allRoutes, stopMap);

        List<RouteOption> directResults = findDirectJourneys(
                directions,
                startDistances,
                destinationDistances,
                startLatitude,
                startLongitude,
                destinationLatitude,
                destinationLongitude
        );

        List<RouteOption> connectedResults = findConnectedJourneys(
                directions,
                startDistances,
                destinationDistances,
                startLatitude,
                startLongitude,
                destinationLatitude,
                destinationLongitude
        );

        // Use the same priorities when ranking individual candidates and
        // when ordering the final list of journey options.
        Comparator<RouteOption> journeyComparator = this::compareRouteOptions;

        directResults.sort(journeyComparator);
        connectedResults.sort(journeyComparator);

        List<RouteOption> results = new ArrayList<>();

        if (directResults.isEmpty()) {

            results.addAll(connectedResults);

        } else if (!connectedResults.isEmpty()
                && connectedResults.get(0).totalDistanceKm
                <= directResults.get(0).totalDistanceKm
                * CONNECTION_PRIORITY_THRESHOLD) {

            results.addAll(connectedResults);
            results.addAll(directResults);
            results.sort(journeyComparator);

        } else {

            if (limit <= 0) {

                results.addAll(directResults);
                results.addAll(connectedResults);

            } else {

                int connectedCount = Math.min(
                        MAX_CONNECTED_RESULTS,
                        connectedResults.size()
                );

                int directCount = Math.min(
                        Math.max(0, limit - connectedCount),
                        directResults.size()
                );

                results.addAll(directResults.subList(0, directCount));
                results.addAll(connectedResults.subList(0, connectedCount));

                if (results.size() < limit) {

                    results.addAll(
                            directResults.subList(
                                    directCount,
                                    directResults.size()
                            )
                    );
                }

                if (results.size() < limit) {

                    results.addAll(
                            connectedResults.subList(
                                    connectedCount,
                                    connectedResults.size()
                            )
                    );
                }
            }
        }

        if (limit > 0 && results.size() > limit) {
            return new ArrayList<>(results.subList(0, limit));
        }

        return results;
    }

    private List<RouteDirection> buildRouteDirections(
            List<BusRouteEntity> allRoutes,
            Map<Integer, BusStopEntity> stopMap) {

        List<RouteDirection> directions = new ArrayList<>();

        for (BusRouteEntity route : allRoutes) {

            List<RouteStopEntity> routeStops =
                    new ArrayList<>(
                            database.routeStopDao().getStopsForRoute(route.routeId)
                    );

            routeStops.sort(
                    Comparator.comparingInt(stop -> stop.sequence)
            );

            if (routeStops.size() < 2) {
                continue;
            }

            List<BusStopEntity> forwardStops = new ArrayList<>();

            for (RouteStopEntity routeStop : routeStops) {

                BusStopEntity stop = stopMap.get(routeStop.stopId);

                if (stop != null) {
                    forwardStops.add(stop);
                }
            }

            if (forwardStops.size() < 2) {
                continue;
            }

            directions.add(new RouteDirection(route, forwardStops));

            List<BusStopEntity> reverseStops =
                    new ArrayList<>(forwardStops);

            Collections.reverse(reverseStops);

            directions.add(new RouteDirection(route, reverseStops));
        }

        return directions;
    }

    private List<RouteOption> findDirectJourneys(
            List<RouteDirection> directions,
            Map<Integer, Double> startDistances,
            Map<Integer, Double> destinationDistances,
            double startLatitude,
            double startLongitude,
            double destinationLatitude,
            double destinationLongitude) {

        List<RouteOption> results = new ArrayList<>();

        for (RouteDirection direction : directions) {

            RouteOption bestOption = null;
            List<BusStopEntity> stops = direction.stops;

            for (int i = 0; i < stops.size() - 1; i++) {

                BusStopEntity boardingStop = stops.get(i);

                double walkingToBus =
                        startDistances.get(boardingStop.stopId);

                if (walkingToBus > MAX_WALKING_DISTANCE_KM) {
                    continue;
                }

                double busDistance = 0;

                for (int j = i + 1; j < stops.size(); j++) {

                    BusStopEntity previousStop = stops.get(j - 1);
                    BusStopEntity currentStop = stops.get(j);

                    busDistance += calculateStopDistance(
                            previousStop,
                            currentStop
                    );

                    double walkingFromBus =
                            destinationDistances.get(currentStop.stopId);

                    if (walkingFromBus > MAX_WALKING_DISTANCE_KM) {
                        continue;
                    }

                    RouteOption option = createRouteOption(
                            direction.route,
                            boardingStop,
                            currentStop,
                            walkingToBus,
                            walkingFromBus,
                            busDistance,
                            startLatitude,
                            startLongitude,
                            destinationLatitude,
                            destinationLongitude,
                            stops,
                            i,
                            j
                    );

                    option.segments.add(createSegment(
                            direction.route,
                            boardingStop,
                            currentStop,
                            busDistance,
                            stops,
                            i,
                            j
                    ));

                    if (bestOption == null
                            || isBetterOption(option, bestOption)) {

                        bestOption = option;
                    }
                }
            }

            if (bestOption != null) {
                results.add(bestOption);
            }
        }

        return results;
    }

    private List<RouteOption> findConnectedJourneys(
            List<RouteDirection> directions,
            Map<Integer, Double> startDistances,
            Map<Integer, Double> destinationDistances,
            double startLatitude,
            double startLongitude,
            double destinationLatitude,
            double destinationLongitude) {

        List<RouteOption> results = new ArrayList<>();

        for (RouteDirection firstDirection : directions) {

            for (RouteDirection secondDirection : directions) {

                if (firstDirection.route.routeId.equals(
                        secondDirection.route.routeId)) {
                    continue;
                }

                RouteOption bestOption = null;

                List<BusStopEntity> firstStops = firstDirection.stops;
                List<BusStopEntity> secondStops = secondDirection.stops;

                Map<Integer, List<Integer>> secondStopIndexes =
                        new HashMap<>();

                for (int k = 0; k < secondStops.size(); k++) {

                    int stopId = secondStops.get(k).stopId;

                    secondStopIndexes
                            .computeIfAbsent(stopId, key -> new ArrayList<>())
                            .add(k);
                }

                for (int i = 0; i < firstStops.size() - 1; i++) {

                    BusStopEntity firstBoardingStop = firstStops.get(i);

                    double walkingToBus =
                            startDistances.get(firstBoardingStop.stopId);

                    if (walkingToBus > MAX_WALKING_DISTANCE_KM) {
                        continue;
                    }

                    double firstBusDistance = 0;

                    for (int j = i + 1; j < firstStops.size(); j++) {

                        BusStopEntity previousFirstStop = firstStops.get(j - 1);
                        BusStopEntity transferStop = firstStops.get(j);

                        firstBusDistance += calculateStopDistance(
                                previousFirstStop,
                                transferStop
                        );

                        List<Integer> matchingIndexes =
                                secondStopIndexes.get(transferStop.stopId);

                        if (matchingIndexes == null) {
                            continue;
                        }

                        for (int k : matchingIndexes) {

                            if (k >= secondStops.size() - 1) {
                                continue;
                            }

                            BusStopEntity secondBoardingStop =
                                    secondStops.get(k);

                            double secondBusDistance = 0;

                            for (int l = k + 1;
                                 l < secondStops.size();
                                 l++) {

                                BusStopEntity previousSecondStop =
                                        secondStops.get(l - 1);

                                BusStopEntity finalStop =
                                        secondStops.get(l);

                                secondBusDistance += calculateStopDistance(
                                        previousSecondStop,
                                        finalStop
                                );

                                double walkingFromBus =
                                        destinationDistances.get(finalStop.stopId);

                                if (walkingFromBus > MAX_WALKING_DISTANCE_KM) {
                                    continue;
                                }

                                RouteOption option = createRouteOption(
                                        firstDirection.route,
                                        firstBoardingStop,
                                        transferStop,
                                        walkingToBus,
                                        walkingFromBus,
                                        firstBusDistance,
                                        startLatitude,
                                        startLongitude,
                                        destinationLatitude,
                                        destinationLongitude,
                                        firstStops,
                                        i,
                                        j
                                );

                                option.isConnected = true;

                                option.transferStop = transferStop.stopName;
                                option.transferLatitude = transferStop.latitude;
                                option.transferLongitude = transferStop.longitude;

                                RouteOption.RouteSegment firstSegment =
                                        createSegment(
                                                firstDirection.route,
                                                firstBoardingStop,
                                                transferStop,
                                                firstBusDistance,
                                                firstStops,
                                                i,
                                                j
                                        );

                                RouteOption.RouteSegment secondSegment =
                                        createSegment(
                                                secondDirection.route,
                                                secondBoardingStop,
                                                finalStop,
                                                secondBusDistance,
                                                secondStops,
                                                k,
                                                l
                                        );

                                option.segments.clear();
                                option.segments.add(firstSegment);
                                option.segments.add(secondSegment);

                                option.destinationStop = finalStop.stopName;

                                option.dropoffLatitude = finalStop.latitude;
                                option.dropoffLongitude = finalStop.longitude;

                                option.busDistanceKm =
                                        firstBusDistance + secondBusDistance;

                                option.totalDistanceKm =
                                        walkingToBus
                                                + firstBusDistance
                                                + secondBusDistance
                                                + walkingFromBus;

                                if (bestOption == null
                                        || isBetterOption(option, bestOption)) {

                                    bestOption = option;
                                }
                            }
                        }
                    }
                }

                if (bestOption != null) {
                    results.add(bestOption);
                }
            }
        }

        return results;
    }

    private RouteOption createRouteOption(
            BusRouteEntity route,
            BusStopEntity boardingStop,
            BusStopEntity dropoffStop,
            double walkingToBus,
            double walkingFromBus,
            double busDistance,
            double startLatitude,
            double startLongitude,
            double destinationLatitude,
            double destinationLongitude,
            List<BusStopEntity> stops,
            int startIndex,
            int endIndex) {

        ArrayList<RouteOption.CoordinatePoint> busStops =
                createCoordinatePoints(stops, startIndex, endIndex);

        return new RouteOption(
                route.routeId,
                route.system,
                route.routeCode,
                route.routeName,
                boardingStop.stopName,
                dropoffStop.stopName,
                walkingToBus,
                walkingFromBus,
                busDistance,
                startLatitude,
                startLongitude,
                destinationLatitude,
                destinationLongitude,
                boardingStop.latitude,
                boardingStop.longitude,
                dropoffStop.latitude,
                dropoffStop.longitude,
                busStops
        );
    }

    private RouteOption.RouteSegment createSegment(
            BusRouteEntity route,
            BusStopEntity boardingStop,
            BusStopEntity dropoffStop,
            double busDistance,
            List<BusStopEntity> stops,
            int startIndex,
            int endIndex) {

        return new RouteOption.RouteSegment(
                route.routeId,
                route.system,
                route.routeCode,
                route.routeName,
                boardingStop.stopName,
                dropoffStop.stopName,
                busDistance,
                boardingStop.latitude,
                boardingStop.longitude,
                dropoffStop.latitude,
                dropoffStop.longitude,
                createCoordinatePoints(stops, startIndex, endIndex)
        );
    }

    private ArrayList<RouteOption.CoordinatePoint> createCoordinatePoints(
            List<BusStopEntity> stops,
            int startIndex,
            int endIndex) {

        ArrayList<RouteOption.CoordinatePoint> points = new ArrayList<>();

        for (int i = startIndex; i <= endIndex; i++) {

            BusStopEntity stop = stops.get(i);

            points.add(
                    new RouteOption.CoordinatePoint(
                            stop.stopName,
                            stop.latitude,
                            stop.longitude
                    )
            );
        }

        return points;
    }

    private double calculateStopDistance(
            BusStopEntity first,
            BusStopEntity second) {

        return DistanceUtils.calculateDistance(
                first.latitude,
                first.longitude,
                second.latitude,
                second.longitude
        );
    }

    private boolean isBetterOption(
            RouteOption candidate,
            RouteOption existing) {

        return compareRouteOptions(candidate, existing) < 0;
    }

    private int compareRouteOptions(
            RouteOption first,
            RouteOption second) {

        // First priority: shortest walk from the starting location
        // to the boarding stop.
        int comparison = Double.compare(
                first.walkingToBusKm,
                second.walkingToBusKm
        );

        if (comparison != 0) {
            return comparison;
        }

        // Second priority: shortest walk from the final drop-off stop
        // to the destination.
        comparison = Double.compare(
                first.walkingFromBusKm,
                second.walkingFromBusKm
        );

        if (comparison != 0) {
            return comparison;
        }

        // Third priority: shortest total journey distance.
        return Double.compare(
                first.totalDistanceKm,
                second.totalDistanceKm
        );
    }

    private static class RouteDirection {

        BusRouteEntity route;
        List<BusStopEntity> stops;

        RouteDirection(
                BusRouteEntity route,
                List<BusStopEntity> stops) {

            this.route = route;
            this.stops = stops;
        }
    }
}
