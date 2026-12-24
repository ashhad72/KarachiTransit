package cmd.scdproject.app.maps;

import android.content.Context;
import android.graphics.Color;
import androidx.appcompat.content.res.AppCompatResources;
import java.util.Locale;

import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.Style;
import org.maplibre.android.maps.UiSettings;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.Property;
import org.maplibre.android.style.layers.PropertyFactory;

import cmd.scdproject.app.R;
import cmd.scdproject.app.ui.Ui;

/** One palette for both pickers, the journey preview and the online paths. */
public enum MapManager {
    LIGHT(Color.BLACK, Color.WHITE, "#F0F0F0", 0.15, 1.0),
    DARK(Color.WHITE, Color.BLACK, "#171717", 0.90, 0.045);

    final int ink, paper;
    private final String background;
    private final double low, high;

    MapManager(int ink, int paper, String background, double low, double high) {
        this.ink = ink;
        this.paper = paper;
        this.background = background;
        this.low = low;
        this.high = high;
    }

    public static MapManager current(Context context) {
        return Ui.dark(context) ? DARK : LIGHT;
    }

    /** MapLibre interpolates between these two brightness endpoints after desaturation.
     * Reversing the ramp in night mode gives dark streets and light lettering. */
    public String style() {
        return String.format(Locale.ROOT, """
                {
                  "version":8,
                  "sources":{"osm":{
                    "type":"raster",
                    "tiles":["https://tile.openstreetmap.org/{z}/{x}/{y}.png"],
                    "tileSize":256, "maxzoom":19,
                    "attribution":"© OpenStreetMap contributors"
                  }},
                  "layers":[
                    {"id":"canvas","type":"background","paint":{"background-color":"%s"}},
                    {"id":"streets","type":"raster","source":"osm","paint":{
                      "raster-saturation":-1,
                      "raster-brightness-min":%.3f, "raster-brightness-max":%.3f
                    }}
                  ]
                }
                """, background, low, high);
    }

    public void apply(Context context, MapLibreMap map, Style.OnStyleLoaded loaded) {
        UiSettings controls = map.getUiSettings();
        controls.setCompassImage(AppCompatResources.getDrawable(context, R.drawable.ic_map_compass));
        // A persistent monochrome credit names MapLibre and OSM in both layouts.
        controls.setLogoEnabled(false);
        controls.setAttributionTintColor(ink);
        controls.setAttributionMargins(Ui.dp(context, 10), 0, 0, Ui.dp(context, 10));
        map.setStyle(new Style.Builder().fromJson(style()), loaded);
    }

    /** A contrasting casing keeps the line visible over both street labels and streets. */
    public void path(Style style, String source, boolean walking) {
        float width = walking ? 3.5f : 5f;
        stroke(style, source, source + "-outline", walking, width + 3f, paper);
        stroke(style, source, source + "-route", walking, width, ink);
    }

    private void stroke(Style style, String source, String name, boolean walking, float width, int color) {
        LineLayer layer = new LineLayer(name, source);
        layer.withProperties(PropertyFactory.lineColor(color),
                PropertyFactory.lineWidth(width),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND));
        if (walking) {
            // MapLibre expresses dash lengths in stroke widths. Both strokes need the same period.
            layer.withProperties(PropertyFactory.lineDasharray(new Float[]{5f / width, 11f / width}));
        }
        style.addLayer(layer);
    }
}
