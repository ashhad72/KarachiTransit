
package cmd.scdproject.app.database.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import cmd.scdproject.app.database.entities.BusRouteEntity;
import java.util.List;

@Dao
public interface BusRouteDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insert(BusRouteEntity route);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAll(List<BusRouteEntity> routes);

    @Update
    void update(BusRouteEntity route);

    @Delete
    void delete(BusRouteEntity route);

    @Query("SELECT * FROM bus_routes")
    List<BusRouteEntity> getAllRoutes();

    @Query("SELECT * FROM bus_routes WHERE routeId = :routeId")
    BusRouteEntity getRouteById(String routeId);

    @Query("SELECT * FROM bus_routes WHERE system = :system")
    List<BusRouteEntity> getRoutesBySystem(String system);

    @Query("SELECT COUNT(*) FROM bus_routes")
    int getRouteCount();

    @Query("DELETE FROM bus_routes")
    void deleteAll();
}
