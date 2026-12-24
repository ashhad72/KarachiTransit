package cmd.scdproject.app.models;

import java.io.Serializable;

/** The requested point stays independent of the stop chosen for each bus. */
public final class Place implements Serializable {
    private static final long serialVersionUID = 1L;
    public final String name, source, status;
    public final double lat, lon, offsetKm;

    public Place(TransitNetwork.Stop stop) {
        this(stop, "", stop.lat, stop.lon, 0);
    }

    /** A fixed offline place or an unnamed coordinate from the Room search API. */
    public Place(String name, double lat, double lon) {
        this(name, "", "", lat, lon, Double.NaN);
    }

    public Place(TransitNetwork.Stop stop, String source, double lat, double lon, double km) {
        this(stop.name, stop.status, source, lat, lon, km);
    }

    private Place(String name, String status, String source, double lat, double lon, double km) {
        this.name = name;
        this.status = status;
        this.source = source;
        this.lat = lat;
        this.lon = lon;
        this.offsetKm = km;
    }

    public boolean hasPoint() { return TransitNetwork.valid(lat, lon); }
    public boolean anchored() { return !source.isEmpty(); }

    public boolean samePoint(Place other) {
        if (hasPoint() && other.hasPoint()) return lat == other.lat && lon == other.lon;
        return TransitNetwork.key(name).equals(TransitNetwork.key(other.name));
    }

    public String label() {
        if ("GPS".equals(source)) return "Your location";
        return anchored() ? source : name;
    }
}
