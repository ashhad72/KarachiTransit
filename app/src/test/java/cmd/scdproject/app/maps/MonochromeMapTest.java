package cmd.scdproject.app.maps;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import cmd.scdproject.app.JourneyTimeTest;
import cmd.scdproject.app.R;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=37)
public class MonochromeMapTest {
    private void check(MapManager mode) throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        assertSame(mode, MapManager.current(c));
        assertEquals(mode.ink, c.getColor(R.color.map_ink));
        assertEquals(mode.paper, c.getColor(R.color.map_paper));
        JSONObject style = new JSONObject(mode.style());
        assertEquals(8, style.getInt("version"));
        var source = style.getJSONObject("sources").getJSONObject("osm");
        assertEquals("raster",source.getString("type"));
        assertEquals("https://tile.openstreetmap.org/{z}/{x}/{y}.png", source.getJSONArray("tiles").getString(0));
        assertTrue(source.getString("attribution").contains("OpenStreetMap"));
        var layers = style.getJSONArray("layers");
        assertEquals("background", layers.getJSONObject(0).getString("type"));
        var streets = layers.getJSONObject(1);
        assertEquals("osm", streets.getString("source"));
        var paint = streets.getJSONObject("paint");
        assertEquals(-1, paint.getInt("raster-saturation"));
        double low = paint.getDouble("raster-brightness-min");
        double high = paint.getDouble("raster-brightness-max");
        assertTrue(low >= 0 && low <= 1 && high >= 0 && high <= 1);
        assertTrue(Math.abs(high-low) > 0.80);
        assertEquals(mode == MapManager.DARK, low > high);
        Bitmap label = JourneyMarkers.label(c, mode, "Board · Malir Halt");
        int ink = 0, paper = 0;
        for (int y = 0; y < label.getHeight(); y++) {
            for (int x = 0; x < label.getWidth(); x++) {
                int pixel = label.getPixel(x,y);
                if (pixel == mode.ink) ink++;
                if (pixel == mode.paper) paper++;
                assertEquals(Color.red(pixel), Color.green(pixel));
                assertEquals(Color.red(pixel), Color.blue(pixel));
            }
        }
        assertTrue(ink > 0 && paper > 0);
    }

    @Test @Config(qualifiers="notnight-xhdpi")
    public void lightUsesGrayscaleWithBlackRoutes() throws Exception { check(MapManager.LIGHT); }

    @Test @Config(qualifiers="night-xhdpi")
    public void darkUsesInvertedGrayscaleWithWhiteRoutes() throws Exception { check(MapManager.DARK); }

    @Test public void sharedPinsHaveOneLabelAndSeparateWalksRetainTheirEnds() {
        var trip = JourneyTimeTest.twoBuses();
        var pins = JourneyMarkers.pins(trip);
        assertEquals(5, pins.size());
        assertEquals("Change · Change", pins.get(1).label);
        assertEquals(trip.destinationLatitude, pins.get(4).lat, 0);
        trip.startLatitude = trip.boardingLatitude;
        trip.destinationLatitude = trip.dropoffLatitude;
        assertEquals(3, JourneyMarkers.pins(trip).size());
    }
}
