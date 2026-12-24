package cmd.scdproject.app.viewmodel;

import android.app.Application;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import cmd.scdproject.app.database.DatabaseInitializer;
import cmd.scdproject.app.location.GPSLocationProvider;
import cmd.scdproject.app.models.GeocodingResult;
import cmd.scdproject.app.models.Place;
import cmd.scdproject.app.repository.GeocodingRepository;
import cmd.scdproject.app.repository.RouteSearchRepository;
import cmd.scdproject.app.routing.RouteOption;

/** Survives theme, orientation and tab changes. Only user edits, never the network, are saved. */
public final class RouteSearchViewModel extends AndroidViewModel {
    public final SavedStateHandle state;
    private final ExecutorService worker = Executors.newFixedThreadPool(2);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final GeocodingRepository geocoder;
    private GPSLocationProvider gps;
    private int generation;
    private final MutableLiveData<String> progress = new MutableLiveData<>("");
    private final MutableLiveData<Event> completed = new MutableLiveData<>();
    public final LiveData<String> status = progress;
    public final LiveData<Event> events = completed;

    public static final class Event {
        public boolean origin, consumed;
        public Location location;
        public List<GeocodingResult> places;
        public List<RouteOption> journeys;
        public String error;
    }

    public RouteSearchViewModel(Application app, SavedStateHandle state) {
        super(app);
        this.state = state;
        geocoder = new GeocodingRepository(app);
    }

    public Place place(boolean origin) { return state.get(origin ? "origin" : "destination"); }
    public String text(boolean origin) { return value(origin ? "startText" : "endText"); }
    public String value(String key) { String v = state.get(key); return v == null ? "" : v; }
    public boolean enabled(String key) { return Boolean.TRUE.equals(state.get(key)); }

    public void edit(boolean origin, String text, Place selected) {
        cancel();
        state.set(origin ? "origin" : "destination", selected);
        state.set(origin ? "startText" : "endText", text);
        state.set("submitted", false);
        state.set("openTrip", "");
    }

    public void swap() {
        Place old = place(true);
        String before = text(true);
        edit(true, text(false), place(false));
        edit(false, before, old);
    }

    public void cancel() {
        generation++;
        if (gps != null) gps.cancel();
        progress.setValue("");
        completed.setValue(null);
    }

    private void finish(int ticket, Event event) {
        main.post(() -> {
            if (generation != ticket) return;
            progress.setValue("");
            completed.setValue(event);
        });
    }

    public void locate() {
        cancel();
        int ticket = generation;
        progress.setValue("Finding the closest stop…");
        Event event = new Event();
        event.origin = true;
        try {
            if (gps == null) gps = new GPSLocationProvider(getApplication());
            gps.getCurrentLocation(new GPSLocationProvider.LocationCallback() {
                @Override public void onLocationSuccess(Location fix) {
                    event.location = fix;
                    finish(ticket, event);
                }
                @Override public void onLocationFailure(String message) {
                    event.error = message;
                    finish(ticket, event);
                }
            });
        } catch (RuntimeException e) {
            event.error = "Location services are unavailable. Choose a stop or use the map.";
            finish(ticket, event);
        }
    }

    public void geocode(boolean origin) {
        cancel();
        int ticket = generation;
        String query = text(origin);
        progress.setValue("Looking up places in Karachi…");
        worker.execute(() -> {
            Event event = new Event();
            event.origin = origin;
            try {
                event.places = geocoder.searchLocation(query);
                if (event.places.isEmpty()) event.error = "No place found. Try a bus stop or select on the map.";
            } catch (Exception e) {
                event.error = "Online lookup failed. Search local stops or check your connection.";
            }
            finish(ticket, event);
        });
    }

    public void nearby() {
        Place a = place(true), b = place(false);
        if (a == null || b == null || !a.hasPoint() || !b.hasPoint()) return;
        cancel();
        int ticket = generation;
        progress.setValue("Checking nearby stops and transfers…");
        worker.execute(() -> {
            Event event = new Event();
            try {
                event.journeys = new RouteSearchRepository(DatabaseInitializer.getDatabase(getApplication()))
                        .findRoutes(a, b, 5);
            } catch (Exception e) {
                event.error = "Could not check nearby connections. Try again.";
            }
            finish(ticket, event);
        });
    }

    @Override protected void onCleared() {
        generation++;
        if (gps != null) gps.cancel();
        worker.shutdownNow();
        main.removeCallbacksAndMessages(null);
    }
}
