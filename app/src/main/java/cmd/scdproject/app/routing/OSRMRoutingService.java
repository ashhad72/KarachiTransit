package cmd.scdproject.app.routing;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class OSRMRoutingService {

    private static final String TAG = "KARACHI_TRANSIT";

    private static final String API_URL =
            "https://router.project-osrm.org/route/v1/driving/";

    public static ArrayList<RouteOption.CoordinatePoint> getRoute(
            List<RouteOption.CoordinatePoint> locations) throws Exception {

        if (locations == null || locations.size() < 2) {
            throw new Exception("At least two locations are required.");
        }

        StringBuilder coordinates = new StringBuilder();

        for (int i = 0; i < locations.size(); i++) {

            RouteOption.CoordinatePoint point = locations.get(i);

            if (i > 0) {
                coordinates.append(";");
            }

            coordinates.append(point.longitude)
                    .append(",")
                    .append(point.latitude);
        }

        String requestUrl = API_URL
                + coordinates
                + "?overview=full&geometries=geojson&steps=false";

        Log.d(TAG, "OSRM request: " + requestUrl);

        HttpURLConnection connection = null;

        try {

            URL url = new URL(requestUrl);

            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(20000);
            connection.setRequestProperty(
                    "User-Agent",
                    "KarachiTransit-StudentProject"
            );

            int responseCode = connection.getResponseCode();

            InputStream inputStream;

            if (responseCode >= 200 && responseCode < 300) {
                inputStream = connection.getInputStream();
            } else {
                inputStream = connection.getErrorStream();
            }

            if (inputStream == null) {
                throw new Exception(
                        "OSRM server returned HTTP " + responseCode
                );
            }

            StringBuilder response = new StringBuilder();

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(inputStream)
            );

            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }

            reader.close();

            if (responseCode < 200 || responseCode >= 300) {
                throw new Exception(
                        "OSRM HTTP error: " + responseCode
                                + " - " + response
                );
            }

            JSONObject json = new JSONObject(response.toString());

            String code = json.optString("code");

            if (!"Ok".equals(code)) {
                throw new Exception(
                        "OSRM routing failed: " + code
                );
            }

            JSONArray routes = json.getJSONArray("routes");

            if (routes.length() == 0) {
                throw new Exception("OSRM returned no routes.");
            }

            JSONObject firstRoute = routes.getJSONObject(0);

            JSONObject geometry = firstRoute.getJSONObject("geometry");

            JSONArray routeCoordinates =
                    geometry.getJSONArray("coordinates");

            ArrayList<RouteOption.CoordinatePoint> result =
                    new ArrayList<>();

            for (int i = 0; i < routeCoordinates.length(); i++) {

                JSONArray coordinate =
                        routeCoordinates.getJSONArray(i);

                double longitude = coordinate.getDouble(0);
                double latitude = coordinate.getDouble(1);

                result.add(
                        new RouteOption.CoordinatePoint(
                                "OSRM road point",
                                latitude,
                                longitude
                        )
                );
            }

            Log.d(TAG, "OSRM geometry points: " + result.size());

            Log.d(
                    TAG,
                    "OSRM road distance: "
                            + firstRoute.optDouble("distance") / 1000.0
                            + " km"
            );

            if (result.size() < 2) {
                throw new Exception(
                        "OSRM returned insufficient geometry points."
                );
            }

            return result;

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}