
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
import cmd.scdproject.app.fare.FareCalculator;
import cmd.scdproject.app.fare.FareQuote;
import cmd.scdproject.app.routing.RouteOption;
import cmd.scdproject.app.routing.ValhallaRoutingService;
import cmd.scdproject.app.routing.OSRMRoutingService;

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
    private ArrayList<RouteOption.CoordinatePoint> walkingFromBus;

    private ArrayList<ArrayList<RouteOption.CoordinatePoint>> busGeometries =
            new ArrayList<>();

    private ArrayList<ArrayList<RouteOption.CoordinatePoint>> busStopLists =
            new ArrayList<>();

    private ArrayList<String> busColors = new ArrayList<>();
    private ArrayList<String> busRouteLabels = new ArrayList<>();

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

            Toast.makeText(
                    this,
                    "Journey information is missing.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        tvJourneyTitle.setText("Your Journey");

        setupJourneyInformation();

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

    private void setupJourneyInformation() {

        FareQuote fareQuote = FareCalculator.estimate(routeOption);

        if (routeOption.isConnected
                && routeOption.segments != null
                && routeOption.segments.size() > 1) {

            StringBuilder routeNames = new StringBuilder();

            for (int i = 0; i < routeOption.segments.size(); i++) {

                RouteOption.RouteSegment segment =
                        routeOption.segments.get(i);

                if (i > 0) {
                    routeNames.append(" → ");
                }

                routeNames.append(segment.routeCode);
            }

            tvJourneyRoute.setText(routeNames.toString());

            tvJourneyDetails.setText(
                    "Board first bus at: " + routeOption.boardingStop
                            + "\nChange bus at: " + routeOption.transferStop
                            + "\nFinal drop-off: " + routeOption.destinationStop
                            + String.format(
                            Locale.US,
                            "\nWalk to first bus: %.2f km"
                                    + "\nTotal bus journey: %.2f km"
                                    + "\nWalk to destination: %.2f km"
                                    + "\nTotal distance: %.2f km",
                            routeOption.walkingToBusKm,
                            routeOption.busDistanceKm,
                            routeOption.walkingFromBusKm,
                            routeOption.totalDistanceKm
                    )
                            + formatFareDetails(fareQuote)
            );

        } else {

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
                            + formatFareDetails(fareQuote)
            );
        }
    }

    private String formatFareDetails(FareQuote fareQuote) {

        if (!fareQuote.isConnectingJourney()) {
            return "\nEstimated fare: Rs " + fareQuote.fareRupees
                    + " (" + fareQuote.category.getDisplayName()
                    + " - " + fareQuote.ruleDescription + ")";
        }

        StringBuilder details = new StringBuilder();
        details.append("\nEstimated total fare: Rs ")
                .append(fareQuote.fareRupees)
                .append(" (")
                .append(fareQuote.legs.size())
                .append(" buses, paid per bus)");

        for (String legDescription : fareQuote.getLegDescriptions()) {
            details.append("\n").append(legDescription);
        }

        return details.toString();
    }

    private void loadJourneyGeometry() {

        new Thread(() -> {

            walkingToBus = new ArrayList<>();
            walkingFromBus = new ArrayList<>();

            busGeometries.clear();
            busStopLists.clear();
            busColors.clear();
            busRouteLabels.clear();

            ArrayList<String> errors = new ArrayList<>();

            // PREPARE BUS SEGMENTS

            List<RouteOption.RouteSegment> segments =
                    routeOption.segments;

            if (segments != null && !segments.isEmpty()) {

                for (RouteOption.RouteSegment segment : segments) {

                    // Use only the bus boarding and drop-off coordinates for
                    // map geometry. Intermediate stops remain untouched in
                    // RouteOption and are still used by journey calculations.
                    if (!isValidCoordinate(
                            segment.boardingLatitude,
                            segment.boardingLongitude
                    ) || !isValidCoordinate(
                            segment.dropoffLatitude,
                            segment.dropoffLongitude
                    )) {

                        errors.add(
                                "Invalid boarding/drop-off coordinates for "
                                        + segment.routeCode
                        );

                        continue;
                    }

                    ArrayList<RouteOption.CoordinatePoint> busEndpoints =
                            new ArrayList<>();

                    busEndpoints.add(
                            new RouteOption.CoordinatePoint(
                                    segment.boardingStop,
                                    segment.boardingLatitude,
                                    segment.boardingLongitude
                            )
                    );

                    busEndpoints.add(
                            new RouteOption.CoordinatePoint(
                                    segment.destinationStop,
                                    segment.dropoffLatitude,
                                    segment.dropoffLongitude
                            )
                    );

                    busStopLists.add(busEndpoints);

                    busColors.add(
                            getRouteColor(
                                    segment.system,
                                    segment.routeName,
                                    segment.routeCode
                            )
                    );

                    busRouteLabels.add(
                            segment.routeCode
                    );
                }

            } else {

                // BACKWARD COMPATIBILITY FOR OLDER DIRECT ROUTES

                if (isValidCoordinate(
                        routeOption.boardingLatitude,
                        routeOption.boardingLongitude
                ) && isValidCoordinate(
                        routeOption.dropoffLatitude,
                        routeOption.dropoffLongitude
                )) {

                    ArrayList<RouteOption.CoordinatePoint> busEndpoints =
                            new ArrayList<>();

                    busEndpoints.add(
                            new RouteOption.CoordinatePoint(
                                    routeOption.boardingStop,
                                    routeOption.boardingLatitude,
                                    routeOption.boardingLongitude
                            )
                    );

                    busEndpoints.add(
                            new RouteOption.CoordinatePoint(
                                    routeOption.destinationStop,
                                    routeOption.dropoffLatitude,
                                    routeOption.dropoffLongitude
                            )
                    );

                    busStopLists.add(busEndpoints);

                    busColors.add(getRouteColor());

                    busRouteLabels.add(routeOption.routeCode);

                } else {
                    errors.add("Invalid boarding/drop-off coordinates for "
                            + routeOption.routeCode);
                }
            }

            // WALKING ROUTE TO FIRST BUS STOP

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

                if (walkingToBus == null || walkingToBus.size() < 2) {
                    throw new Exception("Invalid walking geometry.");
                }

            } catch (Exception e) {

                errors.add("Starting walking route unavailable");

                android.util.Log.e(
                        TAG,
                        "Walking route to bus failed",
                        e
                );
            }

            // BUS ROAD GEOMETRY FOR EVERY SEGMENT

            for (int i = 0; i < busStopLists.size(); i++) {

                List<RouteOption.CoordinatePoint> busStops =
                        busStopLists.get(i);

                String routeLabel = busRouteLabels.get(i);

                try {

                    android.util.Log.d(
                            TAG,
                            "========== OSRM BUS ROUTE DEBUG =========="
                    );

                    android.util.Log.d(
                            TAG,
                            "Bus route: " + routeLabel
                    );

                    android.util.Log.d(
                            TAG,
                            "Bus geometry endpoints: " + busStops.size()
                    );

                    ArrayList<RouteOption.CoordinatePoint> geometry =
                            OSRMRoutingService.getRoute(busStops);

                    if (geometry == null || geometry.size() < 2) {
                        throw new Exception(
                                "OSRM returned invalid geometry."
                        );
                    }

                    busGeometries.add(geometry);

                    android.util.Log.d(
                            TAG,
                            "OSRM geometry points: " + geometry.size()
                    );

                } catch (Exception e) {

                    android.util.Log.e(
                            TAG,
                            "OSRM failed for " + routeLabel,
                            e
                    );

                    // FALLBACK: DRAW ONLY THE ENDPOINT-TO-ENDPOINT LINE.
                    // Never fall back to the inaccurate intermediate stops.

                    busGeometries.add(
                            new ArrayList<>(busStops)
                    );

                    errors.add(
                            "Road geometry unavailable for "
                                    + routeLabel
                                    + "; showing endpoint line"
                    );
                }
            }

            // WALKING ROUTE FROM FINAL BUS STOP TO DESTINATION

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

                if (walkingFromBus == null
                        || walkingFromBus.size() < 2) {

                    throw new Exception("Invalid walking geometry.");
                }

            } catch (Exception e) {

                errors.add("Final walking route unavailable");

                android.util.Log.e(
                        TAG,
                        "Walking route from final bus failed",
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

    private void drawRoutesWhenReady() {

        if (!mapStyleReady || !routesReady || mapLibreMap == null) {
            return;
        }

        Style style = mapLibreMap.getStyle();

        if (style == null) {
            return;
        }

        try {

            // WALKING TO FIRST BUS

            addLine(
                    style,
                    "walking-to-bus",
                    walkingToBus,
                    "#2878D0",
                    true
            );

            // DRAW EVERY BUS SEGMENT SEPARATELY

            for (int i = 0; i < busGeometries.size(); i++) {

                addLine(
                        style,
                        "bus-journey-" + i,
                        busGeometries.get(i),
                        busColors.get(i),
                        false
                );
            }

            // WALKING FROM FINAL BUS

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

            android.util.Log.e(
                    TAG,
                    "Could not draw journey map",
                    e
            );

            Toast.makeText(
                    this,
                    "Could not display the journey on the map.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private boolean isValidCoordinate(double latitude, double longitude) {

        return Double.isFinite(latitude)
                && Double.isFinite(longitude)
                && latitude >= -90.0
                && latitude <= 90.0
                && longitude >= -180.0
                && longitude <= 180.0
                && !(latitude == 0.0 && longitude == 0.0);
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

        if (routeOption.segments != null
                && !routeOption.segments.isEmpty()) {

            for (int i = 0; i < routeOption.segments.size(); i++) {

                RouteOption.RouteSegment segment =
                        routeOption.segments.get(i);

                addMarkerFeature(
                        features,
                        "Board: " + segment.boardingStop,
                        segment.boardingLatitude,
                        segment.boardingLongitude
                );

                addMarkerFeature(
                        features,
                        "Get off: " + segment.destinationStop,
                        segment.dropoffLatitude,
                        segment.dropoffLongitude
                );
            }

        } else {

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
        }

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

            mapLibreMap.animateCamera(
                    CameraUpdateFactory.newLatLngBounds(
                            builder.build(),
                            100
                    )
            );

        } catch (Exception e) {

            android.util.Log.e(
                    TAG,
                    "Could not adjust map camera",
                    e
            );
        }
    }

    private String getRouteColor() {

        return getRouteColor(
                routeOption.system,
                routeOption.routeName,
                routeOption.routeCode
        );
    }

    private String getRouteColor(
            String systemName,
            String routeName,
            String routeCode) {

        String system = (
                String.valueOf(systemName) + " "
                        + String.valueOf(routeName) + " "
                        + String.valueOf(routeCode)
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
