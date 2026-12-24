package cmd.scdproject.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.RasterLayer;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import cmd.scdproject.app.activities.JourneyMapActivity;
import cmd.scdproject.app.activities.MapPickerActivity;
import cmd.scdproject.app.database.RouteDataImporter;
import cmd.scdproject.app.repository.RouteRepository;
import cmd.scdproject.app.ui.Ui;

import static org.junit.Assert.*;

/** Run on Android with the desired appearance selected. The test never changes user preferences. */
@RunWith(AndroidJUnit4.class)
public class MapAppearanceTest {
    private final Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @Test public void bothPickerRolesUseMonochromeStreets() throws Exception {
        for (String role : new String[]{"START","DESTINATION"}) {
            Intent intent = new Intent(app, MapPickerActivity.class).putExtra("LOCATION_TYPE", role);
            verify(intent, R.id.mapView, false);
        }
    }

    @Test public void journeyUsesContrastingBusAndWalkingLayers() throws Exception {
        var repo = new RouteRepository(new RouteDataImporter(app).network);
        var trip = repo.direct(repo.locations.resolve("Malir Halt"), repo.locations.resolve("Urdu College")).get(0);
        Intent intent = new Intent(app, JourneyMapActivity.class).putExtra("ROUTE_OPTION", trip.option());
        verify(intent, R.id.journeyMapView, true);
    }

    private static void verify(Intent intent, int mapId, boolean journey) throws Exception {
        CountDownLatch ready = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try (ActivityScenario<Activity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                MapView view = activity.findViewById(mapId);
                view.getMapAsync(map -> map.getStyle(style -> view.post(() -> {
                    try {
                        checkStyle(style, Ui.dark(activity), journey);
                    } catch (Throwable problem) {
                        error.set(problem);
                    } finally {
                        ready.countDown();
                    }
                })));
            });
            assertTrue("Map style did not load", ready.await(25, TimeUnit.SECONDS));
            if (error.get() != null) throw new AssertionError(error.get());
        }
    }

    private static void checkStyle(Style style, boolean dark, boolean journey) {
        RasterLayer streets = style.getLayerAs("streets");
        assertNotNull(streets);
        assertEquals(-1f, streets.getRasterSaturation().getValue(), 0.001f);
        assertEquals(dark, streets.getRasterBrightnessMin().getValue()
                > streets.getRasterBrightnessMax().getValue());
        if (!journey) return;
        LineLayer bus = style.getLayerAs("bus-0-route");
        LineLayer walk = style.getLayerAs("walk-out-route");
        assertNotNull(bus);
        assertNotNull(walk);
        assertEquals(dark ? Color.WHITE : Color.BLACK, bus.getLineColorAsInt());
        assertEquals(bus.getLineColorAsInt(), walk.getLineColorAsInt());
        assertNotNull(walk.getLineDasharray().getValue());
        assertNotNull(style.getLayer("stop-labels"));
        assertNotNull(style.getLayer("bus-0-outline"));
    }
}
