
package cmd.scdproject.app.routing;

import java.io.Serializable;
import java.util.ArrayList;

public class RouteOption implements Serializable {

    public String routeId;
    public String system;
    public String routeCode;
    public String routeName;

    public String boardingStop;
    public String destinationStop;

    public double walkingToBusKm;
    public double walkingFromBusKm;
    public double busDistanceKm;
    public double totalDistanceKm;

    public double startLatitude;
    public double startLongitude;

    public double destinationLatitude;
    public double destinationLongitude;

    public double boardingLatitude;
    public double boardingLongitude;

    public double dropoffLatitude;
    public double dropoffLongitude;

    public ArrayList<CoordinatePoint> busStops;

    public boolean isConnected = false;

    public String transferStop;
    public double transferLatitude;
    public double transferLongitude;

    public ArrayList<RouteSegment> segments = new ArrayList<>();

    public RouteOption(
            String routeId,
            String system,
            String routeCode,
            String routeName,
            String boardingStop,
            String destinationStop,
            double walkingToBusKm,
            double walkingFromBusKm,
            double busDistanceKm,
            double startLatitude,
            double startLongitude,
            double destinationLatitude,
            double destinationLongitude,
            double boardingLatitude,
            double boardingLongitude,
            double dropoffLatitude,
            double dropoffLongitude,
            ArrayList<CoordinatePoint> busStops) {

        this.routeId = routeId;
        this.system = system;
        this.routeCode = routeCode;
        this.routeName = routeName;

        this.boardingStop = boardingStop;
        this.destinationStop = destinationStop;

        this.walkingToBusKm = walkingToBusKm;
        this.walkingFromBusKm = walkingFromBusKm;
        this.busDistanceKm = busDistanceKm;

        this.startLatitude = startLatitude;
        this.startLongitude = startLongitude;

        this.destinationLatitude = destinationLatitude;
        this.destinationLongitude = destinationLongitude;

        this.boardingLatitude = boardingLatitude;
        this.boardingLongitude = boardingLongitude;

        this.dropoffLatitude = dropoffLatitude;
        this.dropoffLongitude = dropoffLongitude;

        this.busStops = busStops;

        this.totalDistanceKm =
                walkingToBusKm + walkingFromBusKm + busDistanceKm;
    }

    public static class RouteSegment implements Serializable {

        public String routeId;
        public String system;
        public String routeCode;
        public String routeName;

        public String boardingStop;
        public String destinationStop;

        public double busDistanceKm;

        public double boardingLatitude;
        public double boardingLongitude;

        public double dropoffLatitude;
        public double dropoffLongitude;

        public ArrayList<CoordinatePoint> busStops;

        public RouteSegment(
                String routeId,
                String system,
                String routeCode,
                String routeName,
                String boardingStop,
                String destinationStop,
                double busDistanceKm,
                double boardingLatitude,
                double boardingLongitude,
                double dropoffLatitude,
                double dropoffLongitude,
                ArrayList<CoordinatePoint> busStops) {

            this.routeId = routeId;
            this.system = system;
            this.routeCode = routeCode;
            this.routeName = routeName;

            this.boardingStop = boardingStop;
            this.destinationStop = destinationStop;

            this.busDistanceKm = busDistanceKm;

            this.boardingLatitude = boardingLatitude;
            this.boardingLongitude = boardingLongitude;

            this.dropoffLatitude = dropoffLatitude;
            this.dropoffLongitude = dropoffLongitude;

            this.busStops = busStops;
        }
    }

    public static class CoordinatePoint implements Serializable {

        public String stopName;
        public double latitude;
        public double longitude;

        public CoordinatePoint(
                String stopName,
                double latitude,
                double longitude) {

            this.stopName = stopName;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }
}
