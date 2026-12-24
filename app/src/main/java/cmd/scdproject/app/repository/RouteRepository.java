package cmd.scdproject.app.repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import cmd.scdproject.app.models.Place;
import cmd.scdproject.app.models.TransitNetwork;
import cmd.scdproject.app.models.TransitNetwork.Route;
import cmd.scdproject.app.models.TransitNetwork.Stop;
import cmd.scdproject.app.routing.RouteOption;
import cmd.scdproject.app.utils.DistanceUtils;

/** Ordered direct journeys, available as soon as the local catalog is loaded. */
public final class RouteRepository {
    public final TransitNetwork data;
    public final OfflineLocationRepository locations;

    public RouteRepository(TransitNetwork data) {
        this.data = data;
        locations = new OfflineLocationRepository(data);
    }

    public List<Route> filter(String query, String service) {
        String term = TransitNetwork.searchKey(query);
        List<Route> result = new ArrayList<>();
        for (Route line : data.routes) {
            if ((service.isEmpty() || service.equals(line.service)) && line.contains(term)) result.add(line);
        }
        return result;
    }

    public List<Trip> direct(Place from, Place to) {
        List<Trip> trips = new ArrayList<>();
        if (from.samePoint(to)) return trips;
        for (Route line : data.routes) {
            DirectMatcher matcher = new DirectMatcher(from, to);
            for (Stop stop : line.stops) matcher.add(stop.key, stop.lat, stop.lon);
            DirectMatcher.Match best = matcher.best();
            if (best != null) trips.add(new Trip(line, best, from, to));
        }
        trips.sort((a, b) -> a.match.compareTo(b.match));
        return trips;
    }

    public static final class Trip {
        public final Route route;
        public final List<Stop> stops;
        public final boolean reverse;
        public final double straightKm, walkingToBusKm, walkingFromBusKm;
        public final Place from, to;
        private final DirectMatcher.Match match;

        private Trip(Route line, DirectMatcher.Match match, Place from, Place to) {
            route = line;
            this.match = match;
            this.from = from;
            this.to = to;
            walkingToBusKm = match.in;
            walkingFromBusKm = match.out;
            reverse = match.exit < match.board;
            int low = Math.min(match.board, match.exit), high = Math.max(match.board, match.exit);
            List<Stop> section = new ArrayList<>(line.stops.subList(low, high + 1));
            if (reverse) Collections.reverse(section);
            stops = Collections.unmodifiableList(section);
            straightKm = distance(first(), last());
        }

        public Stop first() { return stops.get(0); }
        public Stop last() { return stops.get(stops.size() - 1); }

        private double distance(Stop a, Stop b) {
            return a.mapped && b.mapped ?
                    DistanceUtils.calculateDistance(a.lat, a.lon, b.lat, b.lon) : Double.NaN;
        }

        /** Adapter for the existing fare, time and map components. Never bridge missing coordinates. */
        public RouteOption option() {
            ArrayList<RouteOption.CoordinatePoint> points = new ArrayList<>();
            double km = match.ride;
            if (!Double.isFinite(km) || !from.hasPoint() || !to.hasPoint()) return null;
            for (Stop stop : stops) {
                points.add(new RouteOption.CoordinatePoint(stop.name, stop.lat, stop.lon));
            }
            Stop a = first(), b = last();
            RouteOption journey = new RouteOption(route.id, route.service, route.code, route.name,
                    a.name, b.name, walkingToBusKm, walkingFromBusKm, km,
                    from.lat, from.lon, to.lat, to.lon, a.lat, a.lon, b.lat, b.lon, points);
            journey.segments.add(new RouteOption.RouteSegment(route.id, route.service, route.code,
                    route.name, a.name, b.name, km, a.lat, a.lon, b.lat, b.lon, points));
            return journey;
        }
    }
}
