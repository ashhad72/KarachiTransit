
package cmd.scdproject.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import cmd.scdproject.app.activities.MapPickerActivity;
import cmd.scdproject.app.activities.RouteResultsActivity;
import cmd.scdproject.app.database.DatabaseInitializer;
import cmd.scdproject.app.database.RouteDataImporter;
import cmd.scdproject.app.database.TransitDatabase;
import cmd.scdproject.app.location.GPSLocationProvider;
import cmd.scdproject.app.models.GeocodingResult;
import cmd.scdproject.app.repository.OfflineLocationRepository;
import cmd.scdproject.app.repository.RouteSearchRepository;
import cmd.scdproject.app.routing.RouteOption;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "KARACHI_TRANSIT";
    private static final long AUTOCOMPLETE_DELAY = 300;

    private AutoCompleteTextView etStartingLocation;
    private AutoCompleteTextView etDestination;

    private TransitDatabase database;
    private RouteDataImporter importer;

    private GPSLocationProvider gpsLocationProvider;

    private ActivityResultLauncher<Intent> mapPickerLauncher;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;

    private Double startLatitude;
    private Double startLongitude;
    private Double destinationLatitude;
    private Double destinationLongitude;

    private boolean selectingStartLocation = true;
    private boolean routesReady = false;
    private boolean updatingFields = false;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private Runnable startSearchRunnable;
    private Runnable destinationSearchRunnable;

    private int startSearchVersion = 0;
    private int destinationSearchVersion = 0;

    private final List<GeocodingResult> startSuggestions = new ArrayList<>();
    private final List<GeocodingResult> destinationSuggestions = new ArrayList<>();

    private ArrayAdapter<String> startAdapter;
    private ArrayAdapter<String> destinationAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        database = DatabaseInitializer.getDatabase(this);
        importer = new RouteDataImporter();

        gpsLocationProvider = new GPSLocationProvider(this);

        etStartingLocation = findViewById(R.id.etStartingLocation);
        etDestination = findViewById(R.id.etDestination);

        ImageButton btnSwapLocations = findViewById(R.id.btnSwapLocations);
        ImageButton btnCurrentLocation = findViewById(R.id.btnCurrentLocation);
        ImageButton btnPickStartMap = findViewById(R.id.btnPickStartMap);
        ImageButton btnPickDestinationMap = findViewById(R.id.btnPickDestinationMap);
        MaterialButton btnFindRoutes = findViewById(R.id.btnFindRoutes);

        setupLocationPermissionLauncher();
        setupMapPicker();
        setupAutocomplete();
        addLocationTextWatchers();

        btnPickStartMap.setOnClickListener(v -> openMapPicker(true));
        btnPickDestinationMap.setOnClickListener(v -> openMapPicker(false));
        btnSwapLocations.setOnClickListener(v -> swapLocations());

        btnCurrentLocation.setOnClickListener(v -> requestCurrentLocation());

        btnFindRoutes.setOnClickListener(v -> {
            if (!routesReady) {
                Toast.makeText(
                        this,
                        "Please wait. Bus route data is still loading.",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            resolveLocationsAndFindRoutes();
        });

        importRouteData();
    }

    private void setupLocationPermissionLauncher() {
        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                permissions -> {

                    boolean fineLocation = Boolean.TRUE.equals(
                            permissions.get(Manifest.permission.ACCESS_FINE_LOCATION)
                    );

                    boolean coarseLocation = Boolean.TRUE.equals(
                            permissions.get(Manifest.permission.ACCESS_COARSE_LOCATION)
                    );

                    if (fineLocation || coarseLocation) {
                        getCurrentLocation();
                    } else {
                        Toast.makeText(
                                this,
                                "Location permission is required to use GPS.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    private void requestCurrentLocation() {

        boolean fineLocation = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseLocation = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        if (fineLocation || coarseLocation) {
            getCurrentLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void getCurrentLocation() {

        Toast.makeText(
                this,
                "Getting your current location...",
                Toast.LENGTH_SHORT
        ).show();

        gpsLocationProvider.getCurrentLocation(
                new GPSLocationProvider.LocationCallback() {

                    @Override
                    public void onLocationSuccess(Location location) {

                        runOnUiThread(() -> {

                            startLatitude = location.getLatitude();
                            startLongitude = location.getLongitude();

                            String selectedText = String.format(
                                    Locale.US,
                                    "Current location: %.6f, %.6f",
                                    startLatitude,
                                    startLongitude
                            );

                            setFieldText(etStartingLocation, selectedText);

                            etStartingLocation.dismissDropDown();

                            Log.d(
                                    TAG,
                                    "GPS Location: " + startLatitude
                                            + ", " + startLongitude
                            );

                            Toast.makeText(
                                    MainActivity.this,
                                    "Current location detected!",
                                    Toast.LENGTH_SHORT
                            ).show();
                        });
                    }

                    @Override
                    public void onLocationFailure(String message) {

                        runOnUiThread(() ->
                                Toast.makeText(
                                        MainActivity.this,
                                        message,
                                        Toast.LENGTH_LONG
                                ).show()
                        );
                    }
                }
        );
    }

    private void setupAutocomplete() {
        startAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                new ArrayList<>()
        );

        destinationAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                new ArrayList<>()
        );

        etStartingLocation.setAdapter(startAdapter);
        etDestination.setAdapter(destinationAdapter);

        etStartingLocation.setThreshold(3);
        etDestination.setThreshold(3);

        etStartingLocation.setOnItemClickListener((parent, view, position, id) -> {
            String selectedName = parent.getItemAtPosition(position).toString();
            GeocodingResult selected = findSuggestionByName(startSuggestions, selectedName);

            if (selected == null) {
                return;
            }

            cancelAutocomplete(true);
            startLatitude = selected.latitude;
            startLongitude = selected.longitude;

            setFieldText(etStartingLocation, selected.displayName);
            etStartingLocation.dismissDropDown();

            Log.d(TAG, "Starting location selected: " + selected.displayName
                    + " | " + selected.latitude + ", " + selected.longitude);
        });

        etDestination.setOnItemClickListener((parent, view, position, id) -> {
            String selectedName = parent.getItemAtPosition(position).toString();
            GeocodingResult selected = findSuggestionByName(
                    destinationSuggestions,
                    selectedName
            );

            if (selected == null) {
                return;
            }

            cancelAutocomplete(false);
            destinationLatitude = selected.latitude;
            destinationLongitude = selected.longitude;

            setFieldText(etDestination, selected.displayName);
            etDestination.dismissDropDown();

            Log.d(TAG, "Destination selected: " + selected.displayName
                    + " | " + selected.latitude + ", " + selected.longitude);
        });
    }

    private GeocodingResult findSuggestionByName(
            List<GeocodingResult> suggestions,
            String name
    ) {
        for (GeocodingResult result : suggestions) {
            if (result.displayName.equals(name)) {
                return result;
            }
        }

        return null;
    }

    private void addLocationTextWatchers() {
        etStartingLocation.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                if (updatingFields) {
                    return;
                }

                startLatitude = null;
                startLongitude = null;
                scheduleAutocomplete(editable.toString(), true);
            }
        });

        etDestination.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                if (updatingFields) {
                    return;
                }

                destinationLatitude = null;
                destinationLongitude = null;
                scheduleAutocomplete(editable.toString(), false);
            }
        });
    }

    private void scheduleAutocomplete(String input, boolean isStartingLocation) {
        cancelAutocomplete(isStartingLocation);

        String query = input.trim();

        if (query.length() < 3) {
            clearSuggestions(isStartingLocation);
            return;
        }

        int version = isStartingLocation
                ? startSearchVersion
                : destinationSearchVersion;

        Runnable searchRunnable = () -> {
            List<GeocodingResult> results =
                    OfflineLocationRepository.searchLocations(query);

            if (isFinishing() || isDestroyed()) {
                return;
            }

            int currentVersion = isStartingLocation
                    ? startSearchVersion
                    : destinationSearchVersion;

            AutoCompleteTextView field = isStartingLocation
                    ? etStartingLocation
                    : etDestination;

            if (version != currentVersion
                    || !field.getText().toString().trim().equals(query)) {
                return;
            }

            updateSuggestions(results, isStartingLocation);
        };

        if (isStartingLocation) {
            startSearchRunnable = searchRunnable;
        } else {
            destinationSearchRunnable = searchRunnable;
        }

        handler.postDelayed(searchRunnable, AUTOCOMPLETE_DELAY);
    }

    private void updateSuggestions(
            List<GeocodingResult> results,
            boolean isStartingLocation
    ) {
        AutoCompleteTextView field = isStartingLocation
                ? etStartingLocation
                : etDestination;

        ArrayAdapter<String> adapter = isStartingLocation
                ? startAdapter
                : destinationAdapter;

        List<GeocodingResult> suggestions = isStartingLocation
                ? startSuggestions
                : destinationSuggestions;

        suggestions.clear();
        adapter.clear();

        if (results == null || results.isEmpty()) {
            field.dismissDropDown();
            return;
        }

        suggestions.addAll(results);

        for (GeocodingResult result : results) {
            adapter.add(result.displayName);
        }

        adapter.notifyDataSetChanged();

        if (field.hasFocus()) {
            field.showDropDown();
        }
    }

    private void clearSuggestions(boolean isStartingLocation) {
        AutoCompleteTextView field = isStartingLocation
                ? etStartingLocation
                : etDestination;

        ArrayAdapter<String> adapter = isStartingLocation
                ? startAdapter
                : destinationAdapter;

        List<GeocodingResult> suggestions = isStartingLocation
                ? startSuggestions
                : destinationSuggestions;

        suggestions.clear();

        if (adapter != null) {
            adapter.clear();
            adapter.notifyDataSetChanged();
        }

        field.dismissDropDown();
    }

    private void cancelAutocomplete(boolean isStartingLocation) {
        if (isStartingLocation) {
            startSearchVersion++;

            if (startSearchRunnable != null) {
                handler.removeCallbacks(startSearchRunnable);
                startSearchRunnable = null;
            }
        } else {
            destinationSearchVersion++;

            if (destinationSearchRunnable != null) {
                handler.removeCallbacks(destinationSearchRunnable);
                destinationSearchRunnable = null;
            }
        }
    }

    private void setFieldText(AutoCompleteTextView field, String value) {
        boolean isStartingLocation = field == etStartingLocation;

        cancelAutocomplete(isStartingLocation);

        updatingFields = true;
        field.setText(value, false);
        updatingFields = false;
    }

    private void swapLocations() {
        String startingPoint = etStartingLocation.getText().toString();
        String destination = etDestination.getText().toString();

        cancelAutocomplete(true);
        cancelAutocomplete(false);

        updatingFields = true;
        etStartingLocation.setText(destination, false);
        etDestination.setText(startingPoint, false);
        updatingFields = false;

        Double tempLat = startLatitude;
        Double tempLon = startLongitude;

        startLatitude = destinationLatitude;
        startLongitude = destinationLongitude;

        destinationLatitude = tempLat;
        destinationLongitude = tempLon;

        etStartingLocation.dismissDropDown();
        etDestination.dismissDropDown();
    }

    private void setupMapPicker() {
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
                                "Map selected: %.6f, %.6f",
                                latitude,
                                longitude
                        );

                        if (selectingStartLocation) {
                            startLatitude = latitude;
                            startLongitude = longitude;
                            setFieldText(etStartingLocation, selectedText);
                        } else {
                            destinationLatitude = latitude;
                            destinationLongitude = longitude;
                            setFieldText(etDestination, selectedText);
                        }

                        Log.d(TAG, "Selected location: " + selectedText);
                    }
                }
        );
    }

    private void openMapPicker(boolean isStartingLocation) {
        selectingStartLocation = isStartingLocation;

        Intent intent = new Intent(MainActivity.this, MapPickerActivity.class);

        intent.putExtra(
                "LOCATION_TYPE",
                isStartingLocation ? "START" : "DESTINATION"
        );

        Double latitude = isStartingLocation ? startLatitude : destinationLatitude;
        Double longitude = isStartingLocation ? startLongitude : destinationLongitude;

        if (latitude != null && longitude != null) {
            intent.putExtra("INITIAL_LATITUDE", latitude);
            intent.putExtra("INITIAL_LONGITUDE", longitude);
        }

        mapPickerLauncher.launch(intent);
    }

    private void resolveLocationsAndFindRoutes() {
        if (startLatitude == null || startLongitude == null) {
            String location = etStartingLocation.getText().toString().trim();

            if (location.isEmpty()) {
                etStartingLocation.setError("Enter a starting location");
                return;
            }

            searchAndSelectLocation(location, true, this::resolveDestination);
            return;
        }

        resolveDestination();
    }

    private void resolveDestination() {
        if (destinationLatitude == null || destinationLongitude == null) {
            String location = etDestination.getText().toString().trim();

            if (location.isEmpty()) {
                etDestination.setError("Enter a destination");
                return;
            }

            searchAndSelectLocation(location, false, this::findRoutes);
            return;
        }

        findRoutes();
    }

    private void searchAndSelectLocation(
            String location,
            boolean isStartingLocation,
            Runnable onLocationSelected
    ) {
        List<GeocodingResult> results =
                OfflineLocationRepository.searchLocations(location);

        if (results == null || results.isEmpty()) {
            AutoCompleteTextView field = isStartingLocation
                    ? etStartingLocation
                    : etDestination;

            field.setError("No matching location found.");

            Toast.makeText(
                    MainActivity.this,
                    "No matching location found in the saved Karachi stops.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        showLocationResults(results, isStartingLocation, onLocationSelected);
    }

    private void showLocationResults(
            List<GeocodingResult> results,
            boolean isStartingLocation,
            Runnable onLocationSelected
    ) {
        String[] locationNames = new String[results.size()];

        for (int i = 0; i < results.size(); i++) {
            locationNames[i] = results.get(i).displayName;
        }

        String title = isStartingLocation
                ? "Select starting location"
                : "Select destination";

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setItems(locationNames, (dialog, which) -> {
                    GeocodingResult selected = results.get(which);

                    if (isStartingLocation) {
                        startLatitude = selected.latitude;
                        startLongitude = selected.longitude;
                        setFieldText(etStartingLocation, selected.displayName);
                    } else {
                        destinationLatitude = selected.latitude;
                        destinationLongitude = selected.longitude;
                        setFieldText(etDestination, selected.displayName);
                    }

                    Log.d(TAG, "Offline location selected: " + selected.displayName
                            + " | " + selected.latitude + ", " + selected.longitude);

                    onLocationSelected.run();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void findRoutes() {
        if (startLatitude == null || startLongitude == null
                || destinationLatitude == null || destinationLongitude == null) {

            Toast.makeText(
                    this,
                    "Please select both locations first.",
                    Toast.LENGTH_SHORT
            ).show();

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

        Toast.makeText(
                this,
                "Searching for suitable bus routes...",
                Toast.LENGTH_SHORT
        ).show();

        new Thread(() -> {
            try {
                RouteSearchRepository repository = new RouteSearchRepository(database);

                List<RouteOption> routes = repository.findDirectRoutes(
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

                    intent.putExtra("ROUTE_OPTIONS", new ArrayList<>(routes));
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

    @Override
    protected void onDestroy() {
        cancelAutocomplete(true);
        cancelAutocomplete(false);
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
