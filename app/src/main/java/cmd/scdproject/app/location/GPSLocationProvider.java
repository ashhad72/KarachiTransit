package cmd.scdproject.app.location;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;

import androidx.core.location.LocationManagerCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

public final class GPSLocationProvider {
    private final FusedLocationProviderClient client;
    private final LocationManager manager;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private CancellationTokenSource request;

    public interface LocationCallback {
        void onLocationSuccess(Location location);
        void onLocationFailure(String message);
    }

    public GPSLocationProvider(Context context) {
        client = LocationServices.getFusedLocationProviderClient(context.getApplicationContext());
        manager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
    }

    public void cancel() {
        CancellationTokenSource previous = request;
        request = null;
        timer.removeCallbacksAndMessages(null);
        if (previous != null) previous.cancel();
    }

    @SuppressLint("MissingPermission") // Runtime permission checked by SearchFragment.
    public void getCurrentLocation(LocationCallback callback) {
        cancel();
        try {
            if (manager == null || !LocationManagerCompat.isLocationEnabled(manager)) {
                callback.onLocationFailure("Location is off. Turn it on in Settings or choose a stop.");
                return;
            }
            CancellationTokenSource active = request = new CancellationTokenSource();
            timer.postDelayed(() -> {
                if (request != active) return;
                cancel();
                callback.onLocationFailure("Location timed out. Try again outdoors or select a stop.");
            }, 18000);
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, active.getToken())
                    .addOnCompleteListener(task -> {
                        if (request != active) return;
                        request = null;
                        timer.removeCallbacksAndMessages(null);
                        Location fix = task.isSuccessful() ? task.getResult() : null;
                        if (fix != null) callback.onLocationSuccess(fix);
                        else callback.onLocationFailure("No location fix. Check location services or choose a stop.");
                    });
        } catch (RuntimeException e) {
            cancel();
            callback.onLocationFailure("Check location permission and Google Play services, or choose a stop.");
        }
    }
}
