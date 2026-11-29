
package cmd.scdproject.app.routing;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class ValhallaRoutingService {

    private static final String API_URL =
            "https://valhalla1.openstreetmap.de/route";

    public static ArrayList<RouteOption.CoordinatePoint> getRoute(
            List<RouteOption.CoordinatePoint> locations,
            String costing) throws Exception {

        if (locations == null || locations.size() < 2) {
            throw new Exception("At least two locations are required.");
        }

        JSONObject requestBody = new JSONObject();
        JSONArray locationArray = new JSONArray();

        for (int i = 0; i < locations.size(); i++) {

            RouteOption.CoordinatePoint point = locations.get(i);

            JSONObject location = new JSONObject();

            location.put("lat", point.latitude);
            location.put("lon", point.longitude);

            // First and last locations are endpoints.
            // Intermediate bus stops are passed through.
            if (i == 0 || i == locations.size() - 1) {
                location.put("type", "break");
            } else {
                location.put("type", "through");
            }

            locationArray.put(location);
        }

        requestBody.put("locations", locationArray);
        android.util.Log.d("KARACHI_TRANSIT", "Valhalla costing mode: " + costing);
        requestBody.put("costing", costing);
        android.util.Log.d("KARACHI_TRANSIT",
                "Valhalla request: " + requestBody);
        requestBody.put("units", "kilometers");
        requestBody.put("format", "osrm");
        requestBody.put("shape_format", "geojson");
        requestBody.put("directions_type", "none");

        HttpURLConnection connection = null;

        try {

            URL url = new URL(API_URL);
            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(20000);
            connection.setDoOutput(true);

            connection.setRequestProperty(
                    "Content-Type",
                    "application/json"
            );

            connection.setRequestProperty(
                    "Accept",
                    "application/json"
            );

            connection.setRequestProperty(
                    "X-Client-Id",
                    "KarachiTransit-StudentProject"
            );

            byte[] body = requestBody.toString()
                    .getBytes(StandardCharsets.UTF_8);

            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
            }

            int responseCode = connection.getResponseCode();

            InputStream inputStream;

            if (responseCode >= 200 && responseCode < 300) {
                inputStream = connection.getInputStream();
            } else {
                inputStream = connection.getErrorStream();
            }

            if (inputStream == null) {
                throw new Exception(
                        "Routing server returned HTTP " + responseCode
                );
            }

            StringBuilder response = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(inputStream))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            if (responseCode < 200 || responseCode >= 300) {
                throw new Exception(
                        "Routing server error " + responseCode
                                + ": " + response
                );
            }

            JSONObject result = new JSONObject(response.toString());

            JSONArray routes = result.getJSONArray("routes");

            if (routes.length() == 0) {
                throw new Exception("No road route was returned.");
            }

            JSONObject route = routes.getJSONObject(0);
            JSONObject geometry = route.getJSONObject("geometry");

            JSONArray coordinates =
                    geometry.getJSONArray("coordinates");

            ArrayList<RouteOption.CoordinatePoint> routePoints =
                    new ArrayList<>();

            for (int i = 0; i < coordinates.length(); i++) {

                JSONArray coordinate = coordinates.getJSONArray(i);

                double longitude = coordinate.getDouble(0);
                double latitude = coordinate.getDouble(1);

                routePoints.add(
                        new RouteOption.CoordinatePoint(
                                "",
                                latitude,
                                longitude
                        )
                );
            }

            if (routePoints.size() < 2) {
                throw new Exception(
                        "The returned route has insufficient coordinates."
                );
            }

            return routePoints;

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
