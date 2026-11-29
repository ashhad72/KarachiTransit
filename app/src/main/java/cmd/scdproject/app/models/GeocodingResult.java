
package cmd.scdproject.app.models;

public class GeocodingResult {

    public String displayName;
    public double latitude;
    public double longitude;

    public GeocodingResult(String displayName, double latitude, double longitude) {
        this.displayName = displayName;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
