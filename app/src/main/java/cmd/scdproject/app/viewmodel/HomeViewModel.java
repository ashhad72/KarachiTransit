package cmd.scdproject.app.viewmodel;

import android.app.Application;
import android.util.Log;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import cmd.scdproject.app.database.RouteDataImporter;
import cmd.scdproject.app.repository.RouteRepository;

/** A single activity-scoped catalog for all tabs. Room is a secondary, spatial index. */
public final class HomeViewModel extends AndroidViewModel {
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final MutableLiveData<RouteRepository> catalog = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<Boolean> indexed = new MutableLiveData<>();
    public final LiveData<RouteRepository> repository = catalog;
    public final LiveData<String> loadError = error;
    public final LiveData<Boolean> roomReady = indexed;

    public HomeViewModel(Application app) {
        super(app);
        load();
    }

    public void load() {
        error.setValue(null);
        io.execute(() -> {
            RouteDataImporter importer;
            try {
                importer = new RouteDataImporter(getApplication());
                catalog.postValue(new RouteRepository(importer.network));
            } catch (Exception e) {
                Log.e("Transit", "Asset import failed", e);
                error.postValue("Could not read the local route list. Try again.");
                return;
            }
            try {
                importer.syncRoom();
                indexed.postValue(true);
            } catch (Exception e) {
                Log.e("Transit", "Room import failed", e);
                indexed.postValue(false);
            }
        });
    }

    @Override protected void onCleared() { io.shutdownNow(); }
}
