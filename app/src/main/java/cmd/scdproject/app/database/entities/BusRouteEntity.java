
package cmd.scdproject.app.database.entities;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "bus_routes")
public class BusRouteEntity {
    @PrimaryKey
    @NonNull
    public String routeId;

    public String system;
    public String routeCode;
    public String routeName;
    public String mode;
    public boolean womenOnly;
    public String repositoryStatus;
    public String stopConfidence;
    public int listedStopCount;

    public BusRouteEntity(String routeId, String system, String routeCode, String routeName, String mode, boolean womenOnly, String repositoryStatus, String stopConfidence, int listedStopCount) {
        this.routeId = routeId;
        this.system = system;
        this.routeCode = routeCode;
        this.routeName = routeName;
        this.mode = mode;
        this.womenOnly = womenOnly;
        this.repositoryStatus = repositoryStatus;
        this.stopConfidence = stopConfidence;
        this.listedStopCount = listedStopCount;
    }
}
