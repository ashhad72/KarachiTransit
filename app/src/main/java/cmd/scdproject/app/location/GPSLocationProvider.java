
package cmd.scdproject.app.location;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

public class GPSLocationProvider {

    private final FusedLocationProviderClient fusedLocationClient;

    public interface LocationCallback {
        void onLocationSuccess(Location location);
        void onLocationFailure(String message);
    }

    public GPSLocationProvider(Context context) {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(context);
    }

    @SuppressLint("MissingPermission")
    public void getCurrentLocation(LocationCallback callback) {

        CancellationTokenSource cancellationTokenSource =
                new CancellationTokenSource();

        fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                cancellationTokenSource.getToken()
        ).addOnSuccessListener(location -> {

            if (location != null) {
                callback.onLocationSuccess(location);
            } else {
                callback.onLocationFailure(
                        "Unable to get your location. Please try again."
                );
            }

        }).addOnFailureListener(exception -> {

            callback.onLocationFailure(
                    "Location error: " + exception.getMessage()
            );

        });
    }
}
