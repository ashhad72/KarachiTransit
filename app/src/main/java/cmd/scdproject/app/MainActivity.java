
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
import cmd.scdproject.app.database.DatabaseInitializer;
import cmd.scdproject.app.database.RouteDataImporter;
import cmd.scdproject.app.database.TransitDatabase;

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

        // Receive selected coordinates from MapPickerActivity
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

        // Open map when starting location is selected
        etStartingLocation.setOnClickListener(v -> {
            openMapPicker(true);
        });

        // Open map when destination is selected
        etDestination.setOnClickListener(v -> {
            openMapPicker(false);
        });

        // Swap starting point and destination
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

        // Current GPS location will be implemented separately
        btnCurrentLocation.setOnClickListener(v -> {

            Toast.makeText(
                    this,
                    "GPS functionality will be added next.",
                    Toast.LENGTH_SHORT
            ).show();
        });

        // Validate both selected locations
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

            showSelectedLocations();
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

        // Pass the previously selected location when reopening the map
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

    private void showSelectedLocations() {

        Log.d(TAG, "========== SELECTED JOURNEY ==========");

        Log.d(
                TAG,
                "START LATITUDE: " + startLatitude
        );

        Log.d(
                TAG,
                "START LONGITUDE: " + startLongitude
        );

        Log.d(
                TAG,
                "DESTINATION LATITUDE: " + destinationLatitude
        );

        Log.d(
                TAG,
                "DESTINATION LONGITUDE: " + destinationLongitude
        );

        Toast.makeText(
                this,
                "Both locations selected successfully!",
                Toast.LENGTH_LONG
        ).show();

        // These coordinates will be passed to the journey planner next.
    }

    private void importRouteData() {

        importer.importRoutes(
                this,
                (success, message, routes, stops, routeStops) -> {

                    if (success) {

                        Log.d(TAG, message);
                        Log.d(TAG, "Routes: " + routes);
                        Log.d(TAG, "Stops: " + stops);
                        Log.d(TAG, "Connections: " + routeStops);

                    } else {

                        Log.e(TAG, "Import failed: " + message);
                    }
                }
        );
    }
}
