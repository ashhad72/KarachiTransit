
package cmd.scdproject.app.repository;

import cmd.scdproject.app.database.TransitDatabase;
import cmd.scdproject.app.database.entities.BusRouteEntity;
import cmd.scdproject.app.database.entities.BusStopEntity;
import cmd.scdproject.app.database.entities.RouteStopEntity;
import cmd.scdproject.app.location.NearestStopFinder;

import java.util.ArrayList;
import java.util.List;

public class NearbyStopRepository {

    private final TransitDatabase database;

    public NearbyStopRepository(TransitDatabase database) {
        this.database = database;
    }

    public List<NearestStopFinder.NearbyStop> getNearbyStops(
            double latitude,
            double longitude,
            int limit) {

        List<BusStopEntity> allStops = database.busStopDao().getAllStops();

        List<NearestStopFinder.NearbyStop> nearbyStops =
                NearestStopFinder.findNearestStops(
                        allStops,
                        latitude,
                        longitude,
                        limit
                );

        for (NearestStopFinder.NearbyStop nearbyStop : nearbyStops) {

            List<RouteStopEntity> routeConnections =
                    database.routeStopDao().getRoutesForStop(
                            nearbyStop.stop.stopId
                    );

            for (RouteStopEntity connection : routeConnections) {

                BusRouteEntity route =
                        database.busRouteDao().getRouteById(connection.routeId);

                if (route != null) {
                    nearbyStop.routes.add(route);
                }
            }
        }

        return nearbyStops;
    }
}
