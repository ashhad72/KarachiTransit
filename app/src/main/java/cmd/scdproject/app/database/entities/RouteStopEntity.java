
package cmd.scdproject.app.database.entities;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(
        tableName = "route_stops",
        primaryKeys = {"routeId", "sequence"},
        foreignKeys = {
                @ForeignKey(
                        entity = BusRouteEntity.class,
                        parentColumns = "routeId",
                        childColumns = "routeId",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = BusStopEntity.class,
                        parentColumns = "stopId",
                        childColumns = "stopId",
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {
                @Index("stopId")
        }
)
public class RouteStopEntity {
    @NonNull
    public String routeId;

    public int stopId;
    public int sequence;

    public RouteStopEntity(@NonNull String routeId, int stopId, int sequence) {
        this.routeId = routeId;
        this.stopId = stopId;
        this.sequence = sequence;
    }
}
