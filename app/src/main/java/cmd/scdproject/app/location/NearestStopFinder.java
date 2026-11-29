
package cmd.scdproject.app.location;

import cmd.scdproject.app.database.entities.BusStopEntity;
import cmd.scdproject.app.utils.DistanceUtils;
import cmd.scdproject.app.database.entities.BusRouteEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class NearestStopFinder {


    public static class NearbyStop {

        public BusStopEntity stop;
        public double distanceKm;
        public List<BusRouteEntity> routes;

        public NearbyStop(BusStopEntity stop, double distanceKm) {
            this.stop = stop;
            this.distanceKm = distanceKm;
            this.routes = new ArrayList<>();
        }
    }


    public static List<NearbyStop> findNearestStops(
            List<BusStopEntity> stops,
            double userLatitude,
            double userLongitude,
            int limit) {

        List<NearbyStop> nearbyStops = new ArrayList<>();

        for (BusStopEntity stop : stops) {

            double distance = DistanceUtils.calculateDistance(
                    userLatitude,
                    userLongitude,
                    stop.latitude,
                    stop.longitude
            );

            nearbyStops.add(new NearbyStop(stop, distance));
        }

        nearbyStops.sort(Comparator.comparingDouble(stop -> stop.distanceKm));

        int resultSize = Math.min(limit, nearbyStops.size());

        return new ArrayList<>(nearbyStops.subList(0, resultSize));
    }
}
