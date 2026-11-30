
package cmd.scdproject.app.database;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.room.Room;

import cmd.scdproject.app.database.entities.BusStopEntity;
import cmd.scdproject.app.database.entities.BusRouteEntity;
import cmd.scdproject.app.database.entities.RouteStopEntity;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RouteDataImporter {

    private static final String TAG = "ROUTE_IMPORT";

    private static final String PREFS_NAME = "transit_import";
    private static final String IMPORT_VERSION_KEY = "routes_import_version";

    // Increase this number whenever routes.json is modified.
    private static final int DATA_VERSION = 3;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    public interface ImportCallback {
        void onComplete(
                boolean success,
                String message,
                int routes,
                int stops,
                int routeStops
        );
    }

    public void importRoutes(Context context, ImportCallback callback) {

        Context appContext = context.getApplicationContext();

        executor.execute(() -> {

            try {

                SharedPreferences preferences =
                        appContext.getSharedPreferences(
                                PREFS_NAME,
                                Context.MODE_PRIVATE
                        );

                TransitDatabase database =
                        DatabaseInitializer.getDatabase(appContext);

                int importedVersion =
                        preferences.getInt(IMPORT_VERSION_KEY, 0);

                if (importedVersion == DATA_VERSION) {

                    int routes = database.busRouteDao().getRouteCount();
                    int stops = database.busStopDao().getStopCount();
                    int routeStops = database.routeStopDao().getRouteStopCount();

                    Log.d(TAG, "Dataset already up to date.");

                    mainHandler.post(() -> callback.onComplete(
                            true,
                            "Route data is already up to date.",
                            routes,
                            stops,
                            routeStops
                    ));

                    return;
                }

                Log.d(TAG, "Starting dataset import. Version: " + DATA_VERSION);

                StringBuilder jsonBuilder = new StringBuilder();

                try (
                        InputStream inputStream =
                                appContext.getAssets().open("routes.json");

                        BufferedReader reader =
                                new BufferedReader(
                                        new InputStreamReader(inputStream)
                                )
                ) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        jsonBuilder.append(line);
                    }
                }

                JSONArray routesArray =
                        new JSONArray(jsonBuilder.toString());

                database.runInTransaction(() -> {

                    try {

                        // Delete old records in foreign-key-safe order.
                        database.routeStopDao().deleteAll();
                        database.busRouteDao().deleteAll();
                        database.busStopDao().deleteAll();

                        for (int i = 0; i < routesArray.length(); i++) {

                            JSONObject routeObject =
                                    routesArray.getJSONObject(i);

                            String routeId =
                                    routeObject.optString("routeId", "").trim();

                            if (routeId.isEmpty()) {
                                continue;
                            }

                            BusRouteEntity route = new BusRouteEntity(
                                    routeId,
                                    routeObject.optString("system", ""),
                                    routeObject.optString("routeCode", ""),
                                    routeObject.optString("routeName", ""),
                                    routeObject.optString("mode", ""),
                                    routeObject.optBoolean("womenOnly", false),
                                    routeObject.optString("repositoryStatus", ""),
                                    routeObject.optString("stopConfidence", ""),
                                    routeObject.optInt("listedStopCount", 0)
                            );

                            database.busRouteDao().insert(route);

                            JSONArray stopsArray =
                                    routeObject.optJSONArray("stops");

                            if (stopsArray == null) {
                                continue;
                            }

                            for (int j = 0; j < stopsArray.length(); j++) {

                                JSONObject stopObject =
                                        stopsArray.getJSONObject(j);

                                String stopName =
                                        stopObject.optString("name", "").trim();

                                if (stopName.isEmpty()
                                        || stopObject.isNull("latitude")
                                        || stopObject.isNull("longitude")) {
                                    continue;
                                }

                                double latitude =
                                        stopObject.optDouble("latitude", Double.NaN);

                                double longitude =
                                        stopObject.optDouble("longitude", Double.NaN);

                                if (!Double.isFinite(latitude)
                                        || !Double.isFinite(longitude)
                                        || latitude < -90
                                        || latitude > 90
                                        || longitude < -180
                                        || longitude > 180) {
                                    continue;
                                }

                                String stopKey = createStopKey(
                                        stopName,
                                        latitude,
                                        longitude
                                );

                                BusStopEntity existingStop =
                                        database.busStopDao().getStopByKey(stopKey);

                                int stopId;

                                if (existingStop == null) {

                                    BusStopEntity newStop =
                                            new BusStopEntity(
                                                    stopKey,
                                                    stopName,
                                                    "",
                                                    latitude,
                                                    longitude
                                            );

                                    long insertedId =
                                            database.busStopDao().insert(newStop);

                                    if (insertedId == -1) {

                                        existingStop =
                                                database.busStopDao()
                                                        .getStopByKey(stopKey);

                                        if (existingStop == null) {
                                            throw new IllegalStateException(
                                                    "Could not insert stop: " + stopName
                                            );
                                        }

                                        stopId = existingStop.stopId;

                                    } else {

                                        stopId = (int) insertedId;
                                    }

                                } else {

                                    stopId = existingStop.stopId;
                                }

                                int sequence =
                                        stopObject.optInt("sequence", j + 1);

                                RouteStopEntity routeStop =
                                        new RouteStopEntity(
                                                routeId,
                                                stopId,
                                                sequence
                                        );

                                database.routeStopDao().insert(routeStop);
                            }
                        }

                    } catch (JSONException e) {

                        throw new RuntimeException(
                                "Invalid routes.json data",
                                e
                        );
                    }
                });

                // Save the version only after the transaction succeeds.
                preferences.edit()
                        .putInt(IMPORT_VERSION_KEY, DATA_VERSION)
                        .remove("routes_imported")
                        .apply();

                int routeCount =
                        database.busRouteDao().getRouteCount();

                int stopCount =
                        database.busStopDao().getStopCount();

                int routeStopCount =
                        database.routeStopDao().getRouteStopCount();

                Log.d(TAG, "Import completed successfully.");
                Log.d(TAG, "Routes: " + routeCount);
                Log.d(TAG, "Stops: " + stopCount);
                Log.d(TAG, "Connections: " + routeStopCount);

                mainHandler.post(() -> callback.onComplete(
                        true,
                        "Updated route data imported successfully!",
                        routeCount,
                        stopCount,
                        routeStopCount
                ));

            } catch (Exception e) {

                Log.e(TAG, "Route import failed", e);

                mainHandler.post(() -> callback.onComplete(
                        false,
                        e.getMessage(),
                        0,
                        0,
                        0
                ));
            }
        });
    }

    private String createStopKey(
            String stopName,
            double latitude,
            double longitude
    ) {

        String normalizedName = stopName
                .toLowerCase(Locale.ROOT)
                .trim()
                .replaceAll("[^a-z0-9]+", "_");

        return String.format(
                Locale.US,
                "%s_%.6f_%.6f",
                normalizedName,
                latitude,
                longitude
        );
    }
}
