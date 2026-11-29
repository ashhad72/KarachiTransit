
package cmd.scdproject.app.database;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import cmd.scdproject.app.database.dao.BusStopDao;
import cmd.scdproject.app.database.dao.BusRouteDao;
import cmd.scdproject.app.database.dao.RouteStopDao;
import cmd.scdproject.app.database.entities.BusStopEntity;
import cmd.scdproject.app.database.entities.BusRouteEntity;
import cmd.scdproject.app.database.entities.RouteStopEntity;

@Database(
        entities = {
                BusStopEntity.class,
                BusRouteEntity.class,
                RouteStopEntity.class
        },
        version = 2,
        exportSchema = false
)
public abstract class TransitDatabase extends RoomDatabase {
    public abstract BusStopDao busStopDao();
    public abstract BusRouteDao busRouteDao();
    public abstract RouteStopDao routeStopDao();
}
