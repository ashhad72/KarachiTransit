package cmd.scdproject.app.maps;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.expressions.Expression;
import org.maplibre.android.style.layers.CircleLayer;
import org.maplibre.android.style.layers.Property;
import org.maplibre.android.style.layers.PropertyFactory;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.sources.GeoJsonSource;

import java.util.ArrayList;
import java.util.List;

import cmd.scdproject.app.routing.RouteOption;
import cmd.scdproject.app.ui.Ui;

/** Generate small local labels. Raster-only maps have no remote font or glyph server. */
public final class JourneyMarkers {
    private static final String SOURCE = "journey-markers";
    private JourneyMarkers() {}

    static final class Pin {
        final String label;
        final double lat, lon;
        Pin(String label, double lat, double lon) {
            this.label = label;
            this.lat = lat;
            this.lon = lon;
        }
    }

    static List<Pin> pins(RouteOption trip) {
        List<Pin> points = new ArrayList<>();
        // Prioritize the bus stops when labels collide at a low zoom level.
        points.add(new Pin("Board · " + trip.boardingStop, trip.boardingLatitude, trip.boardingLongitude));
        if (trip.segments != null) {
            for (int i = 1; i < trip.segments.size(); i++) {
                RouteOption.RouteSegment next = trip.segments.get(i);
                points.add(new Pin("Change · " + next.boardingStop, next.boardingLatitude, next.boardingLongitude));
            }
        }
        points.add(new Pin("Get off · " + trip.destinationStop, trip.dropoffLatitude, trip.dropoffLongitude));
        if (trip.startLatitude != trip.boardingLatitude || trip.startLongitude != trip.boardingLongitude) {
            points.add(new Pin("Start", trip.startLatitude, trip.startLongitude));
        }
        if (trip.destinationLatitude != trip.dropoffLatitude || trip.destinationLongitude != trip.dropoffLongitude) {
            points.add(new Pin("Destination", trip.destinationLatitude, trip.destinationLongitude));
        }
        return points;
    }

    public static void add(Context context, Style style, RouteOption trip, MapManager theme) throws JSONException {
        JSONArray features = new JSONArray();
        for (Pin pin : pins(trip)) {
            String badge = "stop-label-" + features.length();
            style.addImage(badge, label(context, theme, pin.label));
            JSONObject geometry = new JSONObject().put("type", "Point")
                    .put("coordinates", new JSONArray().put(pin.lon).put(pin.lat));
            features.put(new JSONObject().put("type", "Feature").put("geometry", geometry)
                    .put("properties", new JSONObject().put("badge", badge)));
        }
        String json = new JSONObject().put("type", "FeatureCollection").put("features", features).toString();
        style.addSource(new GeoJsonSource(SOURCE, json));
        style.addLayer(new CircleLayer("stop-edge", SOURCE).withProperties(
                PropertyFactory.circleRadius(9f), PropertyFactory.circleColor(theme.paper)));
        style.addLayer(new CircleLayer("stop-core", SOURCE).withProperties(
                PropertyFactory.circleRadius(4f), PropertyFactory.circleColor(theme.paper),
                PropertyFactory.circleStrokeWidth(3f), PropertyFactory.circleStrokeColor(theme.ink)));
        style.addLayer(new SymbolLayer("stop-labels", SOURCE).withProperties(
                PropertyFactory.iconImage(Expression.get("badge")),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_TOP),
                PropertyFactory.iconOffset(new Float[]{0f, 12f}),
                PropertyFactory.iconPadding(3f),
                PropertyFactory.iconAllowOverlap(false)));
    }

    static Bitmap label(Context c, MapManager theme, String name) {
        TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setTextSize(Ui.dp(c, 12));
        text.setColor(theme.ink);
        String caption = TextUtils.ellipsize(name, text, Ui.dp(c, 156), TextUtils.TruncateAt.END).toString();
        int w = (int)Math.ceil(text.measureText(caption)) + Ui.dp(c, 20);
        int h = Ui.dp(c, 28);
        Bitmap image = Bitmap.createBitmap(c.getResources().getDisplayMetrics(), w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        float round = Ui.dp(c, 9), border = Ui.dp(c, 1);
        fill.setColor(theme.ink);
        canvas.drawRoundRect(0, 0, w, h, round, round, fill);
        fill.setColor(theme.paper);
        canvas.drawRoundRect(border, border, w-border, h-border, round-border, round-border, fill);
        canvas.drawText(caption, Ui.dp(c, 10), (h - text.ascent() - text.descent()) / 2f, text);
        return image;
    }
}
