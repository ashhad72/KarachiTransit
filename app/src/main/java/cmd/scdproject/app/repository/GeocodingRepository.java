
package cmd.scdproject.app.repository;

import android.content.Context;
import android.content.SharedPreferences;

import cmd.scdproject.app.models.GeocodingResult;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GeocodingRepository {

    private final SharedPreferences preferences;

    public GeocodingRepository(Context context) {
        preferences = context.getApplicationContext()
                .getSharedPreferences("geocoding_cache", Context.MODE_PRIVATE);
    }

    public List<GeocodingResult> searchLocation(String location) throws Exception {

        String query = location.trim() + ", Karachi, Pakistan";

        String cacheKey = query.toLowerCase(Locale.ROOT);

        String cachedResult = preferences.getString(cacheKey, null);

        if (cachedResult != null) {
            return parseResults(new JSONArray(cachedResult));
        }

        String encodedQuery = URLEncoder.encode(
                query,
                StandardCharsets.UTF_8.name()
        );

        String urlString =
                "https://nominatim.openstreetmap.org/search"
                        + "?q=" + encodedQuery
                        + "&format=jsonv2"
                        + "&limit=5"
                        + "&countrycodes=pk"
                        + "&addressdetails=1"
                        + "&viewbox=66.6,25.7,67.5,24.6"
                        + "&bounded=1";

        HttpURLConnection connection = null;

        try {

            URL url = new URL(urlString);

            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);

            connection.setRequestProperty(
                    "User-Agent",
                    "KarachiTransit/1.0 (Android public transport student project)"
            );

            connection.setRequestProperty(
                    "Accept-Language",
                    "en"
            );

            int responseCode = connection.getResponseCode();

            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw new Exception("Location search failed. HTTP: " + responseCode);
            }

            StringBuilder response = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            connection.getInputStream(),
                            StandardCharsets.UTF_8
                    ))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            JSONArray results = new JSONArray(response.toString());

            preferences.edit()
                    .putString(cacheKey, results.toString())
                    .apply();

            return parseResults(results);

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private List<GeocodingResult> parseResults(JSONArray results)
            throws Exception {

        List<GeocodingResult> locations = new ArrayList<>();

        for (int i = 0; i < results.length(); i++) {

            JSONObject object = results.getJSONObject(i);

            String name = object.optString("display_name");

            double latitude = object.getDouble("lat");
            double longitude = object.getDouble("lon");

            locations.add(
                    new GeocodingResult(name, latitude, longitude)
            );
        }

        return locations;
    }
}
