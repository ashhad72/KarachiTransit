
package cmd.scdproject.app.activities;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;
import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.sources.GeoJsonSource;

import cmd.scdproject.app.R;
import cmd.scdproject.app.maps.MapManager;
import cmd.scdproject.app.maps.JourneyMarkers;
import cmd.scdproject.app.ui.JourneySummary;
import cmd.scdproject.app.ui.Ui;
import cmd.scdproject.app.routing.RouteOption;
import cmd.scdproject.app.routing.ValhallaRoutingService;
import cmd.scdproject.app.routing.OSRMRoutingService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import cmd.scdproject.app.routing.RouteOption.CoordinatePoint;
import cmd.scdproject.app.routing.RouteOption.RouteSegment;
import java.util.List;

public class JourneyMapActivity extends AppCompatActivity {

    private static final String TAG = "KARACHI_TRANSIT";

    private MapView mapView;
    private MapLibreMap mapLibreMap;

    private TextView tvJourneyTitle;
    private TextView tvJourneyRoute;
    private MapManager theme;
    private TextView tvMapStatus;

    private RouteOption routeOption;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ArrayList<ArrayList<CoordinatePoint>> busGeometries = new ArrayList<>();
    private ArrayList<CoordinatePoint> walkingToBus, walkingFromBus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        MapLibre.getInstance(this);

        setContentView(R.layout.activity_journey_map);

        Ui.insets(this,findViewById(R.id.journeyRoot),null);
        findViewById(R.id.closeJourney).setOnClickListener(v -> finish());
        mapView = findViewById(R.id.journeyMapView);

        tvJourneyTitle = findViewById(R.id.tvJourneyTitle);
        tvJourneyRoute = findViewById(R.id.tvJourneyRoute);
        theme = MapManager.current(this);
        tvMapStatus = findViewById(R.id.tvMapStatus);

        mapView.onCreate(savedInstanceState);
        routeOption = (RouteOption) getIntent()
                .getSerializableExtra("ROUTE_OPTION");

        if (routeOption == null) {

            Toast.makeText(
                    this,
                    "Journey information is missing.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        tvJourneyTitle.setText("Journey map");

        RouteOption r = routeOption;
        tvJourneyRoute.setText(r.isConnected ? r.boardingStop + "  →  " + r.destinationStop
                : r.routeCode + "  ·  " + r.routeName);
        JourneySummary.itinerary(findViewById(R.id.journeySummary), r);

        mapView.getMapAsync(map -> {
            if (isFinishing() || isDestroyed()) return;
            mapLibreMap = map;
            mapLibreMap.setCameraPosition(new org.maplibre.android.camera.CameraPosition.Builder()
                    .target(new LatLng(routeOption.boardingLatitude, routeOption.boardingLongitude))
                    .zoom(12).build());
            theme.apply(this, map, this::preview);
        });
    }

    private ArrayList<CoordinatePoint> walk(double lat, double lon, double endLat, double endLon) {
        ArrayList<CoordinatePoint> pair = new ArrayList<>();
        if (lat != endLat || lon != endLon) {
            pair.add(new CoordinatePoint("Start",lat,lon));
            pair.add(new CoordinatePoint("End",endLat,endLon));
        }
        return pair;
    }

    /** Show an immediate schematic. Road lookups are optional and never gate map display. */
    private void preview(Style style) {
        if (isFinishing() || isDestroyed()) return;
        RouteOption r = routeOption;
        walkingToBus = walk(r.startLatitude,r.startLongitude,r.boardingLatitude,r.boardingLongitude);
        walkingFromBus = walk(r.dropoffLatitude,r.dropoffLongitude,r.destinationLatitude,r.destinationLongitude);
        if (r.segments == null) r.segments = new ArrayList<>();
        if (r.segments.isEmpty()) {
            r.segments.add(new RouteSegment(r.routeId,r.system,r.routeCode,r.routeName,
                    r.boardingStop,r.destinationStop,r.busDistanceKm,r.boardingLatitude,
                    r.boardingLongitude,r.dropoffLatitude,r.dropoffLongitude,r.busStops));
        }
        try {
            for (int i=0;i<r.segments.size();i++) {
                RouteSegment s = r.segments.get(i);
                // Estimated intermediate coordinates are unreliable as road waypoints.
                ArrayList<CoordinatePoint> pair = new ArrayList<>(Arrays.asList(
                        new CoordinatePoint(s.boardingStop,s.boardingLatitude,s.boardingLongitude),
                        new CoordinatePoint(s.destinationStop,s.dropoffLatitude,s.dropoffLongitude)));
                busGeometries.add(pair);
                addLine(style,"bus-"+i,pair,false);
            }
            addLine(style,"walk-in",walkingToBus,true);
            addLine(style,"walk-out",walkingFromBus,true);
            JourneyMarkers.add(this, style, r, theme);
            zoomToJourney();
            tvMapStatus.setText("Straight-line preview. Loading suggested paths…");
            worker.execute(() -> loadPaths(style));
        } catch (Exception e) {
            tvMapStatus.setText("Map preview unavailable. Your boarding and drop-off details are below.");
        }
    }

    private void loadPaths(Style style) {
        int missing = 0;
        for (int i=0; i<busGeometries.size(); i++) {
            if (Thread.currentThread().isInterrupted()) return;
            try {
                updatePath(style,"bus-"+i,OSRMRoutingService.getRoute(busGeometries.get(i)));
            } catch (Exception e) { missing++; }
        }
        for (int i=0; i<2; i++) {
            if (Thread.currentThread().isInterrupted()) return;
            ArrayList<CoordinatePoint> points = i==0 ? walkingToBus : walkingFromBus;
            if (points.isEmpty()) continue;
            try {
                updatePath(style,i==0 ? "walk-in" : "walk-out",
                        ValhallaRoutingService.getRoute(points,"pedestrian"));
            } catch (Exception e) { missing++; }
        }
        int failures = missing;
        runOnUiThread(() -> {
            if (isDestroyed() || isFinishing()) return;
            tvMapStatus.setText(failures == 0 ? "Suggested paths between boarding and drop-off points."
                    : "Some online paths are unavailable. Straight lines connect those points.");
        });
    }

    private void updatePath(Style style, String name, ArrayList<CoordinatePoint> points) throws Exception {
        String json = createLineGeoJson(points);
        runOnUiThread(() -> {
            if (isDestroyed() || isFinishing() || mapLibreMap.getStyle() != style) return;
            GeoJsonSource source = style.getSourceAs(name);
            if (source != null) source.setGeoJson(json);
        });
    }

    private void addLine(
            Style style,
            String sourceId,
            List<RouteOption.CoordinatePoint> points,
            boolean dotted) throws Exception {

        if (points == null || points.size() < 2) {
            return;
        }

        String json = createLineGeoJson(points);

        GeoJsonSource source = new GeoJsonSource(sourceId, json);

        style.addSource(source);

        theme.path(style, sourceId, dotted);
    }

    private String createLineGeoJson(
            List<RouteOption.CoordinatePoint> points) throws Exception {

        JSONArray coordinates = new JSONArray();

        for (RouteOption.CoordinatePoint point : points) {

            JSONArray coordinate = new JSONArray();

            coordinate.put(point.longitude);
            coordinate.put(point.latitude);

            coordinates.put(coordinate);
        }

        JSONObject geometry = new JSONObject();
        geometry.put("type", "LineString");
        geometry.put("coordinates", coordinates);

        JSONObject feature = new JSONObject();
        feature.put("type", "Feature");
        feature.put("geometry", geometry);
        feature.put("properties", new JSONObject());

        JSONObject collection = new JSONObject();
        collection.put("type", "FeatureCollection");

        JSONArray features = new JSONArray();
        features.put(feature);

        collection.put("features", features);

        return collection.toString();
    }

    private void zoomToJourney() {

        try {

            LatLngBounds.Builder builder = new LatLngBounds.Builder();

            builder.include(new LatLng(
                    routeOption.startLatitude,
                    routeOption.startLongitude
            ));

            builder.include(new LatLng(
                    routeOption.destinationLatitude,
                    routeOption.destinationLongitude
            ));

            // INCLUDE EVERY BUS GEOMETRY POINT

            for (List<RouteOption.CoordinatePoint> geometry : busGeometries) {

                for (RouteOption.CoordinatePoint point : geometry) {

                    builder.include(
                            new LatLng(
                                    point.latitude,
                                    point.longitude
                            )
                    );
                }
            }

            // INCLUDE WALKING GEOMETRY

            if (walkingToBus != null) {

                for (RouteOption.CoordinatePoint point : walkingToBus) {

                    builder.include(
                            new LatLng(
                                    point.latitude,
                                    point.longitude
                            )
                    );
                }
            }

            if (walkingFromBus != null) {

                for (RouteOption.CoordinatePoint point : walkingFromBus) {

                    builder.include(
                            new LatLng(
                                    point.latitude,
                                    point.longitude
                            )
                    );
                }
            }

            // Leave room for the marker badges, legend and attribution at the edges.
            int side = Math.min(Ui.dp(this, 92), mapView.getWidth() / 4);
            int top = Math.min(Ui.dp(this, 64), mapView.getHeight() / 4);
            int bottom = Math.min(Ui.dp(this, 82), mapView.getHeight() / 4);
            mapLibreMap.animateCamera(CameraUpdateFactory.newLatLngBounds(
                    builder.build(), side, top, side, bottom));

        } catch (Exception e) {

            android.util.Log.e(
                    TAG,
                    "Could not adjust map camera",
                    e
            );
        }
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (mapView != null) {
            mapView.onStart();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    protected void onPause() {

        if (mapView != null) {
            mapView.onPause();
        }

        super.onPause();
    }

    @Override
    protected void onStop() {

        if (mapView != null) {
            mapView.onStop();
        }

        super.onStop();
    }

    @Override
    protected void onDestroy() {

        worker.shutdownNow();
        if (mapView != null) {
            mapView.onDestroy();
        }

        super.onDestroy();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();

        if (mapView != null) {
            mapView.onLowMemory();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        if (mapView != null) {
            mapView.onSaveInstanceState(outState);
        }
    }
}
