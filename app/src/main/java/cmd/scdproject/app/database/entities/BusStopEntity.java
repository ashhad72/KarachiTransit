
package cmd.scdproject.app.database.entities;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "bus_stops",
        indices = {@Index(value = {"stopKey"}, unique = true)}
)
public class BusStopEntity {
    @PrimaryKey(autoGenerate = true)
    public int stopId;

    public String stopKey;
    public String stopName;
    public String area;
    public double latitude;
    public double longitude;

    public BusStopEntity(String stopKey, String stopName, String area, double latitude, double longitude) {
        this.stopKey = stopKey;
        this.stopName = stopName;
        this.area = area;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
