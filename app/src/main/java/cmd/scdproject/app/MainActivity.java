
package cmd.scdproject.app;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import cmd.scdproject.app.activities.MapPickerActivity;
import cmd.scdproject.app.activities.RouteResultsActivity;
import cmd.scdproject.app.database.DatabaseInitializer;
import cmd.scdproject.app.database.RouteDataImporter;
import cmd.scdproject.app.database.TransitDatabase;
import cmd.scdproject.app.repository.RouteSearchRepository;
import cmd.scdproject.app.routing.RouteOption;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "KARACHI_TRANSIT";

    private EditText etStartingLocation;
    private EditText etDestination;

    private TransitDatabase database;
    private RouteDataImporter importer;

    private ActivityResultLauncher<Intent> mapPickerLauncher;

    private Double startLatitude;
    private Double startLongitude;

    private Double destinationLatitude;
    private Double destinationLongitude;

    private boolean selectingStartLocation = true;
    private boolean routesReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        database = DatabaseInitializer.getDatabase(this);
        importer = new RouteDataImporter();

        etStartingLocation = findViewById(R.id.etStartingLocation);
        etDestination = findViewById(R.id.etDestination);

        ImageButton btnSwapLocations =
                findViewById(R.id.btnSwapLocations);

        ImageButton btnCurrentLocation =
                findViewById(R.id.btnCurrentLocation);

        MaterialButton btnFindRoutes =
                findViewById(R.id.btnFindRoutes);

        mapPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    if (result.getResultCode() == RESULT_OK
                            && result.getData() != null) {

                        double latitude = result.getData().getDoubleExtra(
                                "SELECTED_LATITUDE",
                                0
                        );

                        double longitude = result.getData().getDoubleExtra(
                                "SELECTED_LONGITUDE",
                                0
                        );

                        String selectedText = String.format(
                                Locale.US,
                                "Selected: %.6f, %.6f",
                                latitude,
                                longitude
                        );

                        if (selectingStartLocation) {

                            startLatitude = latitude;
                            startLongitude = longitude;

                            etStartingLocation.setText(selectedText);

                        } else {

                            destinationLatitude = latitude;
                            destinationLongitude = longitude;

                            etDestination.setText(selectedText);
                        }

                        Log.d(TAG, "Selected location: " + selectedText);
                    }
                }
        );

        etStartingLocation.setOnClickListener(v ->
                openMapPicker(true)
        );

        etDestination.setOnClickListener(v ->
                openMapPicker(false)
        );

        btnSwapLocations.setOnClickListener(v -> {

            String startingPoint =
                    etStartingLocation.getText().toString();

            String destination =
                    etDestination.getText().toString();

            etStartingLocation.setText(destination);
            etDestination.setText(startingPoint);

            Double tempLat = startLatitude;
            Double tempLon = startLongitude;

            startLatitude = destinationLatitude;
            startLongitude = destinationLongitude;

            destinationLatitude = tempLat;
            destinationLongitude = tempLon;
        });

        btnCurrentLocation.setOnClickListener(v -> {

            Toast.makeText(
                    this,
                    "GPS functionality will be added next.",
                    Toast.LENGTH_SHORT
            ).show();
        });

        btnFindRoutes.setOnClickListener(v -> {

            if (startLatitude == null || startLongitude == null) {

                etStartingLocation.setError(
                        "Please select your starting location on the map"
                );

                return;
            }

            if (destinationLatitude == null
                    || destinationLongitude == null) {

                etDestination.setError(
                        "Please select your destination on the map"
                );

                return;
            }

            if (startLatitude.equals(destinationLatitude)
                    && startLongitude.equals(destinationLongitude)) {

                Toast.makeText(
                        this,
                        "Starting point and destination cannot be the same.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            if (!routesReady) {

                Toast.makeText(
                        this,
                        "Please wait. Bus route data is still loading.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            findRoutes();
        });

        importRouteData();
    }

    private void openMapPicker(boolean isStartingLocation) {

        selectingStartLocation = isStartingLocation;

        Intent intent = new Intent(
                MainActivity.this,
                MapPickerActivity.class
        );

        intent.putExtra(
                "LOCATION_TYPE",
                isStartingLocation ? "START" : "DESTINATION"
        );

        Double latitude = isStartingLocation
                ? startLatitude
                : destinationLatitude;

        Double longitude = isStartingLocation
                ? startLongitude
                : destinationLongitude;

        if (latitude != null && longitude != null) {
            intent.putExtra("INITIAL_LATITUDE", latitude);
            intent.putExtra("INITIAL_LONGITUDE", longitude);
        }

        mapPickerLauncher.launch(intent);
    }

    private void findRoutes() {

        Toast.makeText(
                this,
                "Searching for suitable bus routes...",
                Toast.LENGTH_SHORT
        ).show();

        new Thread(() -> {

            try {

                RouteSearchRepository repository =
                        new RouteSearchRepository(database);

                List<RouteOption> routes =
                        repository.findDirectRoutes(
                                startLatitude,
                                startLongitude,
                                destinationLatitude,
                                destinationLongitude,
                                5
                        );

                Log.d(TAG, "Route search completed.");
                Log.d(TAG, "Routes found: " + routes.size());

                runOnUiThread(() -> {

                    Intent intent = new Intent(
                            MainActivity.this,
                            RouteResultsActivity.class
                    );

                    intent.putExtra(
                            "ROUTE_OPTIONS",
                            new ArrayList<>(routes)
                    );

                    startActivity(intent);
                });

            } catch (Exception e) {

                Log.e(TAG, "Route search failed", e);

                runOnUiThread(() ->

                        Toast.makeText(
                                MainActivity.this,
                                "Route search failed: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
            }

        }).start();
    }

    private void importRouteData() {

        importer.importRoutes(
                this,
                (success, message, routes, stops, routeStops) -> {

                    if (success) {

                        routesReady = true;

                        Log.d(TAG, message);
                        Log.d(TAG, "Routes: " + routes);
                        Log.d(TAG, "Stops: " + stops);
                        Log.d(TAG, "Connections: " + routeStops);

                    } else {

                        routesReady = false;

                        Log.e(TAG, "Import failed: " + message);

                        Toast.makeText(
                                this,
                                "Could not load bus route data.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }
}
