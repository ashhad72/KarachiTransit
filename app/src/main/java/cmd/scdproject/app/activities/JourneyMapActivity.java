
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
import org.maplibre.android.style.layers.CircleLayer;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.PropertyFactory;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.sources.GeoJsonSource;

import cmd.scdproject.app.R;
import cmd.scdproject.app.routing.RouteOption;
import cmd.scdproject.app.routing.ValhallaRoutingService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class JourneyMapActivity extends AppCompatActivity {

    private static final String TAG = "KARACHI_TRANSIT";

    private static final String OSM_STYLE_JSON =
            "{"
                    + "\"version\":8,"
                    + "\"sources\":{"
                    + "\"osm\":{"
                    + "\"type\":\"raster\","
                    + "\"tiles\":[\"https://tile.openstreetmap.org/{z}/{x}/{y}.png\"],"
                    + "\"tileSize\":256,"
                    + "\"attribution\":\"© OpenStreetMap contributors\""
                    + "}"
                    + "},"
                    + "\"layers\":["
                    + "{"
                    + "\"id\":\"osm-layer\","
                    + "\"type\":\"raster\","
                    + "\"source\":\"osm\""
                    + "}"
                    + "]"
                    + "}";

    private MapView mapView;
    private MapLibreMap mapLibreMap;

    private TextView tvJourneyTitle;
    private TextView tvJourneyRoute;
    private TextView tvJourneyDetails;
    private TextView tvMapStatus;

    private RouteOption routeOption;

    private ArrayList<RouteOption.CoordinatePoint> walkingToBus;
    private ArrayList<RouteOption.CoordinatePoint> busGeometry;
    private ArrayList<RouteOption.CoordinatePoint> walkingFromBus;

    private boolean mapStyleReady = false;
    private boolean routesReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        MapLibre.getInstance(this);

        setContentView(R.layout.activity_journey_map);

        mapView = findViewById(R.id.journeyMapView);

        tvJourneyTitle = findViewById(R.id.tvJourneyTitle);
        tvJourneyRoute = findViewById(R.id.tvJourneyRoute);
        tvJourneyDetails = findViewById(R.id.tvJourneyDetails);
        tvMapStatus = findViewById(R.id.tvMapStatus);

        routeOption = (RouteOption) getIntent()
                .getSerializableExtra("ROUTE_OPTION");

        if (routeOption == null) {
            Toast.makeText(this,
                    "Journey information is missing.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        tvJourneyTitle.setText("Your Journey");

        tvJourneyRoute.setText(
                routeOption.routeName + " (" + routeOption.routeCode + ")"
        );

        tvJourneyDetails.setText(
                "Board at: " + routeOption.boardingStop
                        + "\nGet off at: " + routeOption.destinationStop
                        + String.format(
                        Locale.US,
                        "\nWalk to bus: %.2f km"
                                + "\nBus journey: %.2f km"
                                + "\nWalk to destination: %.2f km",
                        routeOption.walkingToBusKm,
                        routeOption.busDistanceKm,
                        routeOption.walkingFromBusKm
                )
        );

        mapView.onCreate(savedInstanceState);

        mapView.getMapAsync(map -> {
            mapLibreMap = map;

            map.setStyle(
                    new Style.Builder().fromJson(OSM_STYLE_JSON),
                    style -> {
                        mapStyleReady = true;
                        tvMapStatus.setText("Preparing journey routes...");
                        drawRoutesWhenReady();
                    }
            );
        });

        loadJourneyGeometry();
    }

    private void loadJourneyGeometry() {

        new Thread(() -> {

            walkingToBus = new ArrayList<>();
            busGeometry = new ArrayList<>();
            walkingFromBus = new ArrayList<>();

            ArrayList<String> errors = new ArrayList<>();

            try {

                RouteOption.CoordinatePoint start =
                        new RouteOption.CoordinatePoint(
                                "Starting location",
                                routeOption.startLatitude,
                                routeOption.startLongitude
                        );

                RouteOption.CoordinatePoint boarding =
                        new RouteOption.CoordinatePoint(
                                routeOption.boardingStop,
                                routeOption.boardingLatitude,
                                routeOption.boardingLongitude
                        );

                walkingToBus = ValhallaRoutingService.getRoute(
                        Arrays.asList(start, boarding),
                        "pedestrian"
                );

            } catch (Exception e) {

                errors.add("Starting walking route unavailable");

                android.util.Log.e(
                        TAG,
                        "Walking route to bus failed",
                        e
                );
            }


            try {

                List<RouteOption.CoordinatePoint> busStops =
                        routeOption.busStops;

                if (busStops == null || busStops.size() < 2) {
                    throw new Exception("Bus stop coordinates are missing.");
                }

                android.util.Log.d(TAG,
                        "========== BUS ROUTE DEBUG ==========");

                android.util.Log.d(TAG,
                        "Route: " + routeOption.routeName
                                + " (" + routeOption.routeCode + ")");

                android.util.Log.d(TAG,
                        "Total stops: " + busStops.size());

                android.util.Log.d(TAG,
                        "Boarding stop: " + routeOption.boardingStop);

                android.util.Log.d(TAG,
                        "Drop-off stop: " + routeOption.destinationStop);

                double totalStraightDistance = 0;

                for (int i = 0; i < busStops.size(); i++) {

                    RouteOption.CoordinatePoint point = busStops.get(i);

                    android.util.Log.d(TAG,
                            "Stop " + (i + 1)
                                    + " | " + point.stopName
                                    + " | Latitude: " + point.latitude
                                    + " | Longitude: " + point.longitude);

                    if (i > 0) {

                        RouteOption.CoordinatePoint previous =
                                busStops.get(i - 1);

                        totalStraightDistance += calculateDistance(
                                previous.latitude,
                                previous.longitude,
                                point.latitude,
                                point.longitude
                        );
                    }
                }

                android.util.Log.d(TAG,
                        "========== SINGLE BUS ROUTE REQUEST ==========");

                android.util.Log.d(TAG,
                        "Sending all " + busStops.size()
                                + " stops in one Valhalla request.");

                // Request the entire bus route at once.
                busGeometry = ValhallaRoutingService.getRoute(
                        busStops,
                        "auto"
                );

                if (busGeometry == null || busGeometry.size() < 2) {
                    throw new Exception(
                            "Valhalla did not return valid bus route geometry."
                    );
                }

                double totalRoadDistance = 0;

                for (int i = 1; i < busGeometry.size(); i++) {

                    RouteOption.CoordinatePoint previous =
                            busGeometry.get(i - 1);

                    RouteOption.CoordinatePoint current =
                            busGeometry.get(i);

                    totalRoadDistance += calculateDistance(
                            previous.latitude,
                            previous.longitude,
                            current.latitude,
                            current.longitude
                    );
                }

                double detourRatio =
                        totalStraightDistance > 0
                                ? totalRoadDistance / totalStraightDistance
                                : 0;

                android.util.Log.d(TAG,
                        String.format(
                                Locale.US,
                                "Total straight distance: %.3f km",
                                totalStraightDistance
                        ));

                android.util.Log.d(TAG,
                        String.format(
                                Locale.US,
                                "Total road distance: %.3f km",
                                totalRoadDistance
                        ));

                android.util.Log.d(TAG,
                        String.format(
                                Locale.US,
                                "Overall detour ratio: %.2f",
                                detourRatio
                        ));

                android.util.Log.d(TAG,
                        "Total geometry coordinates: " + busGeometry.size());

                if (detourRatio > 2.0) {

                    android.util.Log.w(TAG,
                            "HIGH DETOUR DETECTED for route: "
                                    + routeOption.routeName);
                }

                android.util.Log.d(TAG,
                        "========== END BUS ROUTE DEBUG ==========");

            } catch (Exception e) {

                errors.add("Bus road route unavailable");

                android.util.Log.e(
                        TAG,
                        "Bus route failed",
                        e
                );
            }

            try {

                RouteOption.CoordinatePoint dropoff =
                        new RouteOption.CoordinatePoint(
                                routeOption.destinationStop,
                                routeOption.dropoffLatitude,
                                routeOption.dropoffLongitude
                        );

                RouteOption.CoordinatePoint destination =
                        new RouteOption.CoordinatePoint(
                                "Destination",
                                routeOption.destinationLatitude,
                                routeOption.destinationLongitude
                        );

                walkingFromBus = ValhallaRoutingService.getRoute(
                        Arrays.asList(dropoff, destination),
                        "pedestrian"
                );

            } catch (Exception e) {

                errors.add("Final walking route unavailable");

                android.util.Log.e(
                        TAG,
                        "Walking route from bus failed",
                        e
                );
            }

            routesReady = true;

            runOnUiThread(() -> {

                if (errors.isEmpty()) {

                    tvMapStatus.setText("Journey map ready.");

                } else {

                    tvMapStatus.setText(
                            "Some route sections could not be loaded: "
                                    + String.join(", ", errors)
                    );

                    Toast.makeText(
                            this,
                            "Some map routes could not be loaded. Check your internet connection.",
                            Toast.LENGTH_LONG
                    ).show();
                }

                drawRoutesWhenReady();
            });

        }).start();
    }

    private double calculateDistance(
            double lat1,
            double lon1,
            double lat2,
            double lon2) {

        final int EARTH_RADIUS_KM = 6371;

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a =
                Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                        + Math.cos(Math.toRadians(lat1))
                        * Math.cos(Math.toRadians(lat2))
                        * Math.sin(lonDistance / 2)
                        * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }

    private void drawRoutesWhenReady() {

        if (!mapStyleReady || !routesReady || mapLibreMap == null) {
            return;
        }

        Style style = mapLibreMap.getStyle();

        if (style == null) {
            return;
        }

        try {

            addLine(
                    style,
                    "walking-to-bus",
                    walkingToBus,
                    "#2878D0",
                    true
            );

            addLine(
                    style,
                    "bus-journey",
                    busGeometry,
                    getRouteColor(),
                    false
            );

            addLine(
                    style,
                    "walking-from-bus",
                    walkingFromBus,
                    "#2878D0",
                    true
            );

            addMarkers(style);

            zoomToJourney();

        } catch (Exception e) {

            android.util.Log.e(TAG,
                    "Could not draw journey map", e);

            Toast.makeText(
                    this,
                    "Could not display the journey on the map.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void addLine(
            Style style,
            String sourceId,
            List<RouteOption.CoordinatePoint> points,
            String color,
            boolean dotted) throws Exception {

        if (points == null || points.size() < 2) {
            return;
        }

        String json = createLineGeoJson(points);

        GeoJsonSource source = new GeoJsonSource(sourceId, json);
        style.addSource(source);

        LineLayer layer = new LineLayer(
                sourceId + "-layer",
                sourceId
        );

        if (dotted) {

            layer.withProperties(
                    PropertyFactory.lineColor(color),
                    PropertyFactory.lineWidth(5f),
                    PropertyFactory.lineDasharray(new Float[]{2f, 2f}),
                    PropertyFactory.lineCap("round"),
                    PropertyFactory.lineJoin("round")
            );

        } else {

            layer.withProperties(
                    PropertyFactory.lineColor(color),
                    PropertyFactory.lineWidth(6f),
                    PropertyFactory.lineCap("round"),
                    PropertyFactory.lineJoin("round")
            );
        }

        style.addLayer(layer);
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

    private void addMarkers(Style style) throws Exception {

        JSONArray features = new JSONArray();

        addMarkerFeature(
                features,
                "Starting location",
                routeOption.startLatitude,
                routeOption.startLongitude
        );

        addMarkerFeature(
                features,
                "Boarding: " + routeOption.boardingStop,
                routeOption.boardingLatitude,
                routeOption.boardingLongitude
        );

        addMarkerFeature(
                features,
                "Drop-off: " + routeOption.destinationStop,
                routeOption.dropoffLatitude,
                routeOption.dropoffLongitude
        );

        addMarkerFeature(
                features,
                "Destination",
                routeOption.destinationLatitude,
                routeOption.destinationLongitude
        );

        JSONObject collection = new JSONObject();
        collection.put("type", "FeatureCollection");
        collection.put("features", features);

        style.addSource(
                new GeoJsonSource(
                        "journey-markers",
                        collection.toString()
                )
        );

        CircleLayer circles = new CircleLayer(
                "journey-marker-circles",
                "journey-markers"
        );

        circles.withProperties(
                PropertyFactory.circleRadius(7f),
                PropertyFactory.circleColor("#FFFFFF"),
                PropertyFactory.circleStrokeColor("#202124"),
                PropertyFactory.circleStrokeWidth(2f)
        );

        style.addLayer(circles);

        SymbolLayer labels = new SymbolLayer(
                "journey-marker-labels",
                "journey-markers"
        );

        labels.withProperties(
                PropertyFactory.textField("{name}"),
                PropertyFactory.textSize(11f),
                PropertyFactory.textColor("#202124"),
                PropertyFactory.textHaloColor("#FFFFFF"),
                PropertyFactory.textHaloWidth(2f),
                PropertyFactory.textOffset(new Float[]{0f, 1.5f})
        );

        style.addLayer(labels);
    }

    private void addMarkerFeature(
            JSONArray features,
            String name,
            double latitude,
            double longitude) throws Exception {

        JSONArray coordinates = new JSONArray();
        coordinates.put(longitude);
        coordinates.put(latitude);

        JSONObject geometry = new JSONObject();
        geometry.put("type", "Point");
        geometry.put("coordinates", coordinates);

        JSONObject properties = new JSONObject();
        properties.put("name", name);

        JSONObject feature = new JSONObject();
        feature.put("type", "Feature");
        feature.put("geometry", geometry);
        feature.put("properties", properties);

        features.put(feature);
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

            builder.include(new LatLng(
                    routeOption.boardingLatitude,
                    routeOption.boardingLongitude
            ));

            builder.include(new LatLng(
                    routeOption.dropoffLatitude,
                    routeOption.dropoffLongitude
            ));

            mapLibreMap.animateCamera(
                    CameraUpdateFactory.newLatLngBounds(
                            builder.build(),
                            100
                    )
            );

        } catch (Exception e) {

            android.util.Log.e(TAG,
                    "Could not adjust map camera", e);
        }
    }

    private String getRouteColor() {

        String system = (
                routeOption.system + " "
                        + routeOption.routeName + " "
                        + routeOption.routeCode
        ).toUpperCase(Locale.ROOT);

        if (system.contains("GREEN")) {
            return "#168A45";
        }

        if (system.contains("ORANGE")) {
            return "#F28C28";
        }

        if (system.contains("PINK")) {
            return "#E65AA7";
        }

        if (system.contains("EV")) {
            return "#168C9A";
        }

        if (system.contains("DOUBLE")) {
            return "#8054B8";
        }

        if (system.contains("PEOPLES")
                || system.contains("RED BUS")
                || system.contains("PBS")) {
            return "#D93636";
        }

        return "#2878D0";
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
