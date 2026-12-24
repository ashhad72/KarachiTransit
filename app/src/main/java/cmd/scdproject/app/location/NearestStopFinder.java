
package cmd.scdproject.app.location;

import cmd.scdproject.app.database.entities.BusStopEntity;
import cmd.scdproject.app.utils.DistanceUtils;
import cmd.scdproject.app.database.entities.BusRouteEntity;

import cmd.scdproject.app.models.Place;
import cmd.scdproject.app.models.TransitNetwork;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class NearestStopFinder {


    /** Inspect every occurrence because the same name may have several platforms. */
    public static Place nearest(TransitNetwork data, double lat, double lon, String source) {
        if (!TransitNetwork.valid(lat, lon)) return null;
        TransitNetwork.Stop best = null;
        double min = Double.POSITIVE_INFINITY;
        for (TransitNetwork.Route route : data.routes) {
            for (TransitNetwork.Stop stop : route.stops) {
                if (!stop.mapped) continue;
                double km = DistanceUtils.calculateDistance(lat, lon, stop.lat, stop.lon);
                if (km < min) {
                    best = stop;
                    min = km;
                }
            }
        }
        return best == null ? null : new Place(best, source, lat, lon, min);
    }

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

        if (limit < 1 || !TransitNetwork.valid(userLatitude, userLongitude)) return nearbyStops;
        for (BusStopEntity stop : stops) {
            if (!TransitNetwork.valid(stop.latitude, stop.longitude)) continue;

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
