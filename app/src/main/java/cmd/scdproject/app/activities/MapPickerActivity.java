
package cmd.scdproject.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;

import cmd.scdproject.app.R;

import java.util.Locale;

public class MapPickerActivity extends AppCompatActivity {

    private static final String OSM_STYLE_JSON =
            "{"
                    + "\"version\":8,"
                    + "\"sources\":{"
                    +   "\"osm\":{"
                    +       "\"type\":\"raster\","
                    +       "\"tiles\":[\"https://tile.openstreetmap.org/{z}/{x}/{y}.png\"],"
                    +       "\"tileSize\":256,"
                    +       "\"attribution\":\"© OpenStreetMap contributors\""
                    +   "}"
                    + "},"
                    + "\"layers\":["
                    +   "{"
                    +       "\"id\":\"osm-layer\","
                    +       "\"type\":\"raster\","
                    +       "\"source\":\"osm\""
                    +   "}"
                    + "]"
                    + "}";

    private MapView mapView;
    private MapLibreMap mapLibreMap;
    private TextView tvCoordinates;

    private double selectedLatitude;
    private double selectedLongitude;

    private boolean mapReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        MapLibre.getInstance(this);

        setContentView(R.layout.activity_map_picker);

        mapView = findViewById(R.id.mapView);
        tvCoordinates = findViewById(R.id.tvCoordinates);

        MaterialButton btnConfirm =
                findViewById(R.id.btnConfirmLocation);

        selectedLatitude = getIntent().getDoubleExtra(
                "INITIAL_LATITUDE",
                24.8738
        );

        selectedLongitude = getIntent().getDoubleExtra(
                "INITIAL_LONGITUDE",
                67.0334
        );

        mapView.onCreate(savedInstanceState);

        mapView.getMapAsync(map -> {

            mapLibreMap = map;

            Style.Builder styleBuilder =
                    new Style.Builder().fromJson(OSM_STYLE_JSON);

            map.setStyle(styleBuilder, style -> {

                CameraPosition cameraPosition =
                        new CameraPosition.Builder()
                                .target(new LatLng(
                                        selectedLatitude,
                                        selectedLongitude
                                ))
                                .zoom(14)
                                .build();

                mapLibreMap.setCameraPosition(cameraPosition);

                mapReady = true;

                updateCoordinates(
                        mapLibreMap.getCameraPosition().target
                );

                mapLibreMap.addOnCameraIdleListener(() -> {

                    LatLng center =
                            mapLibreMap.getCameraPosition().target;

                    updateCoordinates(center);
                });
            });
        });

        btnConfirm.setOnClickListener(v -> {

            if (!mapReady || mapLibreMap == null) {
                Toast.makeText(
                        this,
                        "Map is still loading. Please wait.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            LatLng center =
                    mapLibreMap.getCameraPosition().target;

            if (center == null) {
                Toast.makeText(
                        this,
                        "Unable to get selected location.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            updateCoordinates(center);

            Intent resultIntent = new Intent();

            resultIntent.putExtra(
                    "SELECTED_LATITUDE",
                    selectedLatitude
            );

            resultIntent.putExtra(
                    "SELECTED_LONGITUDE",
                    selectedLongitude
            );

            setResult(RESULT_OK, resultIntent);
            finish();
        });
    }

    private void updateCoordinates(LatLng position) {

        selectedLatitude = position.getLatitude();
        selectedLongitude = position.getLongitude();

        tvCoordinates.setText(
                String.format(
                        Locale.US,
                        "Latitude: %.6f | Longitude: %.6f",
                        selectedLatitude,
                        selectedLongitude
                )
        );
    }

    @Override
    public void onStart() {
        super.onStart();
        mapView.onStart();
    }

    @Override
    public void onResume() {
        super.onResume();
        mapView.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        mapView.onPause();
    }

    @Override
    public void onStop() {
        super.onStop();
        mapView.onStop();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        mapView.onLowMemory();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mapView.onDestroy();
    }
}
