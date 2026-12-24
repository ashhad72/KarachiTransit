package cmd.scdproject.app.database;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.zip.CRC32;

import cmd.scdproject.app.database.entities.BusRouteEntity;
import cmd.scdproject.app.database.entities.BusStopEntity;
import cmd.scdproject.app.database.entities.RouteStopEntity;
import cmd.scdproject.app.models.TransitNetwork;
import cmd.scdproject.app.models.TransitNetwork.Route;
import cmd.scdproject.app.models.TransitNetwork.Stop;

/** Worker-thread import. The full catalog stays available even when Room cannot index it. */
public final class RouteDataImporter {
    private final Context app;
    private final long revision;
    public final TransitNetwork network;

    public RouteDataImporter(Context context) throws Exception {
        app = context.getApplicationContext();
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (InputStream input = app.getAssets().open("routes.json")) {
            byte[] bytes = new byte[8192];
            int length;
            while ((length = input.read(bytes)) != -1) buffer.write(bytes, 0, length);
        }
        byte[] source = buffer.toByteArray();
        CRC32 checksum = new CRC32();
        checksum.update(source);
        revision = checksum.getValue();
        network = new TransitNetwork(new String(source, StandardCharsets.UTF_8));
    }

    public void syncRoom() {
        synchronized (RouteDataImporter.class) {
            TransitDatabase db = DatabaseInitializer.getDatabase(app);
            SharedPreferences prefs = app.getSharedPreferences("transit_import", Context.MODE_PRIVATE);
            String key = "clean_names_v1_crc";
            if (prefs.getLong(key, -1) == revision
                    && db.busRouteDao().getRouteCount() == network.routes.size()
                    && db.routeStopDao().getRouteStopCount() == network.mapped
                    && (network.mapped == 0 || db.busStopDao().getStopCount() > 0)) return;
            db.runInTransaction(() -> {
                db.routeStopDao().deleteAll();
                db.busRouteDao().deleteAll();
                db.busStopDao().deleteAll();
                Map<String,Integer> ids = new HashMap<>();
                for (Route r : network.routes) {
                    db.busRouteDao().insert(new BusRouteEntity(r.id, r.service, r.code, r.name, r.mode,
                            r.womenOnly, r.status, r.confidence, r.listed));
                    for (Stop s : r.stops) {
                        // Room's spatial planner requires real coordinates. The directory does not.
                        if (!s.mapped) continue;
                        String id = String.format(Locale.US, "%s_%.6f_%.6f", s.key, s.lat, s.lon);
                        if (!ids.containsKey(id)) {
                            long inserted = db.busStopDao().insert(new BusStopEntity(id, s.name, "", s.lat, s.lon));
                            if (inserted < 0) throw new IllegalStateException("Stop insert failed");
                            ids.put(id, (int) inserted);
                        }
                        db.routeStopDao().insert(new RouteStopEntity(r.id, ids.get(id), s.sequence));
                    }
                }
                if (db.routeStopDao().getRouteStopCount() != network.mapped) {
                    throw new IllegalStateException("Check for duplicate sequence numbers.");
                }
            });
            prefs.edit().putLong(key, revision).apply();
        }
    }
}
