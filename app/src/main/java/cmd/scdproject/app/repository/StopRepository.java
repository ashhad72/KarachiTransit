
package cmd.scdproject.app.repository;

import android.content.Context;

import cmd.scdproject.app.database.DatabaseInitializer;
import cmd.scdproject.app.database.TransitDatabase;
import cmd.scdproject.app.database.entities.BusStopEntity;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StopRepository {

    private final TransitDatabase database;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    public StopRepository(Context context) {
        database = DatabaseInitializer.getDatabase(context);
    }

    public void insertStop(BusStopEntity stop) {
        executorService.execute(() -> database.busStopDao().insert(stop));
    }

    public void getAllStops(Callback<List<BusStopEntity>> callback) {
        executorService.execute(() -> {
            List<BusStopEntity> stops = database.busStopDao().getAllStops();
            callback.onComplete(stops);
        });
    }

    public interface Callback<T> {
        void onComplete(T result);
    }
}
