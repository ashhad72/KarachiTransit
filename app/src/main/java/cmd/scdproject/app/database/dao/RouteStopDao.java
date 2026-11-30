
package cmd.scdproject.app.database.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import cmd.scdproject.app.database.entities.RouteStopEntity;
import java.util.List;

@Dao
public interface RouteStopDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insert(RouteStopEntity routeStop);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAll(List<RouteStopEntity> routeStops);

    @Delete
    void delete(RouteStopEntity routeStop);

    @Query("SELECT * FROM route_stops WHERE routeId = :routeId ORDER BY sequence ASC")
    List<RouteStopEntity> getStopsForRoute(String routeId);

    @Query("SELECT * FROM route_stops WHERE stopId = :stopId")
    List<RouteStopEntity> getRoutesForStop(int stopId);

    @Query("SELECT COUNT(*) FROM route_stops")
    int getRouteStopCount();

    @Query("DELETE FROM route_stops")
    void deleteAll();
}
