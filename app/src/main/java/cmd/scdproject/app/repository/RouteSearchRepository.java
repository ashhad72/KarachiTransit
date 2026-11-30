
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

    public RouteSearchRepository(TransitDatabase database) {
        this.database = database;
    }

    public List<RouteOption> findDirectRoutes(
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

            double startDistance = DistanceUtils.calculateDistance(
                    startLatitude,
                    startLongitude,
                    stop.latitude,
                    stop.longitude
            );

            double destinationDistance = DistanceUtils.calculateDistance(
                    destinationLatitude,
                    destinationLongitude,
                    stop.latitude,
                    stop.longitude
            );

            startDistances.put(stop.stopId, startDistance);
            destinationDistances.put(stop.stopId, destinationDistance);
        }

        List<RouteOption> results = new ArrayList<>();

        for (BusRouteEntity route : allRoutes) {

            List<RouteStopEntity> routeStops =
                    database.routeStopDao().getStopsForRoute(route.routeId);

            if (routeStops.size() < 2) {
                continue;
            }

            RouteOption bestOption = null;

            // Check original route direction
            RouteOption forwardOption = findBestOptionForDirection(
                    route,
                    routeStops,
                    stopMap,
                    startDistances,
                    destinationDistances,
                    startLatitude,
                    startLongitude,
                    destinationLatitude,
                    destinationLongitude
            );

            if (forwardOption != null) {
                bestOption = forwardOption;
            }

            // Check reverse route direction
            List<RouteStopEntity> reversedRouteStops =
                    new ArrayList<>(routeStops);

            Collections.reverse(reversedRouteStops);

            RouteOption reverseOption = findBestOptionForDirection(
                    route,
                    reversedRouteStops,
                    stopMap,
                    startDistances,
                    destinationDistances,
                    startLatitude,
                    startLongitude,
                    destinationLatitude,
                    destinationLongitude
            );

            if (reverseOption != null &&
                    (bestOption == null ||
                            isBetterOption(reverseOption, bestOption))) {

                bestOption = reverseOption;
            }

            if (bestOption != null) {
                results.add(bestOption);
            }
        }

        results.sort((first, second) -> {

            int comparison = Double.compare(
                    first.walkingToBusKm,
                    second.walkingToBusKm
            );

            if (comparison != 0) {
                return comparison;
            }

            return Double.compare(
                    first.totalDistanceKm,
                    second.totalDistanceKm
            );
        });

        if (results.size() > limit) {
            return new ArrayList<>(results.subList(0, limit));
        }

        return results;
    }

    private RouteOption findBestOptionForDirection(
            BusRouteEntity route,
            List<RouteStopEntity> routeStops,
            Map<Integer, BusStopEntity> stopMap,
            Map<Integer, Double> startDistances,
            Map<Integer, Double> destinationDistances,
            double startLatitude,
            double startLongitude,
            double destinationLatitude,
            double destinationLongitude) {

        RouteOption bestOption = null;

        for (int i = 0; i < routeStops.size(); i++) {

            RouteStopEntity boardingConnection = routeStops.get(i);

            BusStopEntity boardingStop =
                    stopMap.get(boardingConnection.stopId);

            if (boardingStop == null) {
                continue;
            }

            double walkingToBus =
                    startDistances.get(boardingStop.stopId);

            if (walkingToBus > MAX_WALKING_DISTANCE_KM) {
                continue;
            }

            double busDistance = 0;

            for (int j = i + 1; j < routeStops.size(); j++) {

                BusStopEntity previousStop =
                        stopMap.get(routeStops.get(j - 1).stopId);

                BusStopEntity currentStop =
                        stopMap.get(routeStops.get(j).stopId);

                if (previousStop == null || currentStop == null) {
                    continue;
                }

                busDistance += DistanceUtils.calculateDistance(
                        previousStop.latitude,
                        previousStop.longitude,
                        currentStop.latitude,
                        currentStop.longitude
                );

                double walkingFromBus =
                        destinationDistances.get(currentStop.stopId);

                if (walkingFromBus > MAX_WALKING_DISTANCE_KM) {
                    continue;
                }

                ArrayList<RouteOption.CoordinatePoint> busStops =
                        new ArrayList<>();

                for (int k = i; k <= j; k++) {

                    BusStopEntity routeStop =
                            stopMap.get(routeStops.get(k).stopId);

                    if (routeStop != null) {

                        busStops.add(
                                new RouteOption.CoordinatePoint(
                                        routeStop.stopName,
                                        routeStop.latitude,
                                        routeStop.longitude
                                )
                        );
                    }
                }

                RouteOption option = new RouteOption(
                        route.routeId,
                        route.system,
                        route.routeCode,
                        route.routeName,
                        boardingStop.stopName,
                        currentStop.stopName,
                        walkingToBus,
                        walkingFromBus,
                        busDistance,
                        startLatitude,
                        startLongitude,
                        destinationLatitude,
                        destinationLongitude,
                        boardingStop.latitude,
                        boardingStop.longitude,
                        currentStop.latitude,
                        currentStop.longitude,
                        busStops
                );

                if (bestOption == null ||
                        isBetterOption(option, bestOption)) {

                    bestOption = option;
                }
            }
        }

        return bestOption;
    }

    private boolean isBetterOption(
            RouteOption candidate,
            RouteOption existing) {

        int comparison = Double.compare(
                candidate.walkingToBusKm,
                existing.walkingToBusKm
        );

        if (comparison != 0) {
            return comparison < 0;
        }

        comparison = Double.compare(
                candidate.walkingFromBusKm,
                existing.walkingFromBusKm
        );

        if (comparison != 0) {
            return comparison < 0;
        }

        return candidate.totalDistanceKm <
                existing.totalDistanceKm;
    }
}
