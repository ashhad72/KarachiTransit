
package cmd.scdproject.app.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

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

    private static final String TAG = "KARACHI_TRANSIT";

    private final SharedPreferences preferences;

    private static long lastRequestTime = 0;

    public GeocodingRepository(Context context) {
        preferences = context.getApplicationContext()
                .getSharedPreferences("geocoding_cache", Context.MODE_PRIVATE);
    }

    public List<GeocodingResult> searchLocation(String location)
            throws Exception {

        if (location == null || location.trim().isEmpty()) {
            return new ArrayList<>();
        }

        String query = location.trim() + ", Karachi, Pakistan";

        // Versioned key prevents old Photon-format cache entries being read.
        String cacheKey = "nominatim_v2_" + query.toLowerCase(Locale.ROOT);

        String cachedResult = preferences.getString(cacheKey, null);

        if (cachedResult != null) {
            try {
                return parseResults(new JSONArray(cachedResult));
            } catch (Exception e) {
                preferences.edit().remove(cacheKey).apply();
            }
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

        JSONArray response = makeRequest(urlString);

        List<GeocodingResult> results = parseResults(response);

        if (!results.isEmpty()) {
            preferences.edit()
                    .putString(cacheKey, response.toString())
                    .apply();
        }

        return results;
    }

    private static synchronized JSONArray makeRequest(String urlString)
            throws Exception {

        HttpURLConnection connection = null;

        try {
            // Nominatim usage policy: maximum one request per second.
            long currentTime = System.currentTimeMillis();
            long elapsed = currentTime - lastRequestTime;

            if (elapsed < 1000) {
                Thread.sleep(1000 - elapsed);
            }

            lastRequestTime = System.currentTimeMillis();

            URL url = new URL(urlString);

            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(7000);
            connection.setReadTimeout(9000);

            connection.setRequestProperty(
                    "User-Agent",
                    "KarachiTransit/1.0 (Android student project)"
            );

            connection.setRequestProperty(
                    "Accept",
                    "application/json"
            );

            connection.setRequestProperty(
                    "Accept-Language",
                    "en"
            );

            int responseCode = connection.getResponseCode();

            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw new Exception(
                        "Location search failed. HTTP: " + responseCode
                );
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

            return new JSONArray(response.toString());

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private List<GeocodingResult> parseResults(JSONArray response)
            throws Exception {

        List<GeocodingResult> locations = new ArrayList<>();

        for (int i = 0; i < response.length(); i++) {

            JSONObject result = response.getJSONObject(i);

            String displayName = result.optString("display_name", "");

            String latitudeValue = result.optString("lat", "");
            String longitudeValue = result.optString("lon", "");

            if (displayName.isEmpty()
                    || latitudeValue.isEmpty()
                    || longitudeValue.isEmpty()) {
                continue;
            }

            double latitude = Double.parseDouble(latitudeValue);
            double longitude = Double.parseDouble(longitudeValue);

            locations.add(
                    new GeocodingResult(
                            displayName,
                            latitude,
                            longitude
                    )
            );
        }

        return locations;
    }
}