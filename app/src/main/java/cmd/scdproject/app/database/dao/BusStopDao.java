
package cmd.scdproject.app.database.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import cmd.scdproject.app.database.entities.BusStopEntity;
import java.util.List;

@Dao
public interface BusStopDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insert(BusStopEntity stop);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    List<Long> insertAll(List<BusStopEntity> stops);

    @Update
    void update(BusStopEntity stop);

    @Delete
    void delete(BusStopEntity stop);

    @Query("SELECT * FROM bus_stops")
    List<BusStopEntity> getAllStops();

    @Query("SELECT * FROM bus_stops WHERE area = :area")
    List<BusStopEntity> getStopsByArea(String area);

    @Query("SELECT * FROM bus_stops WHERE stopId = :id")
    BusStopEntity getStopById(int id);

    @Query("SELECT * FROM bus_stops WHERE stopKey = :stopKey LIMIT 1")
    BusStopEntity getStopByKey(String stopKey);

    @Query("SELECT COUNT(*) FROM bus_stops")
    int getStopCount();

    @Query("DELETE FROM bus_stops")
    void deleteAll();
}
