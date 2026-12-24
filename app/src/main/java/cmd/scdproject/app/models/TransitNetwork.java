package cmd.scdproject.app.models;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** An immutable view of the source file. A stop occurrence belongs to one particular route. */
public final class TransitNetwork {
    private static final Pattern MARKS = Pattern.compile("[■—\\s]+$");
    private static final Pattern SPACE = Pattern.compile("\\s+");
    private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\p{N}]+");

    public final List<Route> routes;
    public final Map<String,Integer> services;
    public final Map<String,Station> stations;
    public final int withStops, withoutStops, entries, rawNames, mapped, estimated, womenOnly;

    private static String read(JSONObject object, String field) {
        return object.isNull(field) ? "" : object.optString(field, "").trim();
    }

    public static String clean(String text) {
        return SPACE.matcher(MARKS.matcher(text.trim()).replaceFirst("")).replaceAll(" ").trim();
    }

    public static String key(String name) {
        return clean(name).toLowerCase(Locale.ROOT);
    }

    /** Forgiving punctuation in search must never merge two different stop identities. */
    public static String searchKey(String name) {
        return SEPARATORS.matcher(key(name)).replaceAll("");
    }

    public static boolean valid(double lat, double lon) {
        return Double.isFinite(lat) && Double.isFinite(lon) && Math.abs(lat) <= 90
                && Math.abs(lon) <= 180 && !(lat == 0 && lon == 0);
    }

    public static final class Stop {
        public final String rawName, name, key, status;
        public final double lat, lon;
        public final int sequence;
        public final boolean mapped;

        private Stop(JSONObject json, int index) {
            rawName = read(json, "name");
            name = clean(rawName);
            key = key(name);
            status = read(json, "coordinateStatus");
            lat = json.optDouble("latitude", Double.NaN);
            lon = json.optDouble("longitude", Double.NaN);
            mapped = valid(lat, lon);
            sequence = json.optInt("sequence", index + 1);
        }
    }

    public static final class Station {
        public final String name, key, searchable;
        public final int count;
        public final Stop representative;

        private Station(Stop stop, int count) {
            name = stop.name;
            key = stop.key;
            searchable = searchKey(name);
            representative = stop;
            this.count = count;
        }
    }

    public static final class Route {
        public final String id, service, code, name, mode, status, confidence;
        public final int listed;
        public final boolean womenOnly;
        public final List<Stop> stops;
        private final String keywords;

        private Route(JSONObject json) throws JSONException {
            id = read(json, "routeId");
            service = read(json, "system");
            code = read(json, "routeCode");
            name = read(json, "routeName");
            mode = read(json, "mode");
            status = read(json, "repositoryStatus");
            confidence = read(json, "stopConfidence");
            womenOnly = json.optBoolean("womenOnly", false);
            List<Stop> values = new ArrayList<>();
            JSONArray data = json.optJSONArray("stops");
            if (data != null) {
                for (int i = 0; i < data.length(); i++) {
                    JSONObject entry = data.optJSONObject(i);
                    if (entry == null) continue;
                    Stop stop = new Stop(entry, i);
                    if (!stop.name.isEmpty()) values.add(stop);
                }
            }
            values.sort(Comparator.comparingInt(s -> s.sequence));
            stops = Collections.unmodifiableList(values);
            listed = json.optInt("listedStopCount", values.size());
            StringBuilder index = new StringBuilder(searchKey(code)).append('|')
                    .append(searchKey(name)).append('|').append(searchKey(service));
            for (Stop stop : stops) index.append('|').append(searchKey(stop.name));
            keywords = index.toString();
        }

        public boolean contains(String normalizedQuery) {
            return keywords.contains(normalizedQuery);
        }
    }

    public TransitNetwork(String source) throws JSONException {
        JSONArray array = new JSONArray(source);
        List<Route> lines = new ArrayList<>();
        Map<String,Integer> counts = new LinkedHashMap<>();
        Map<String,Set<String>> serving = new LinkedHashMap<>();
        Map<String,Stop> points = new LinkedHashMap<>();
        Set<String> raw = new HashSet<>(), ids = new HashSet<>();
        int listed = 0, total = 0, valid = 0, approximate = 0, pink = 0;
        for (int i = 0; i < array.length(); i++) {
            Route line = new Route(array.getJSONObject(i));
            if (line.id.isEmpty() || !ids.add(line.id)) {
                throw new JSONException("Missing or duplicate route ID at index " + i);
            }
            lines.add(line);
            if (line.womenOnly) pink++;
            if (!line.stops.isEmpty()) listed++;
            counts.put(line.service, counts.getOrDefault(line.service, 0) + 1);
            for (Stop stop : line.stops) {
                total++;
                raw.add(stop.rawName);
                if (stop.mapped) valid++;
                if ("ESTIMATED".equalsIgnoreCase(stop.status)) approximate++;
                serving.computeIfAbsent(stop.key, k -> new HashSet<>()).add(line.id);
                Stop previous = points.get(stop.key);
                if (previous == null || (stop.mapped && (!previous.mapped ||
                        ("ESTIMATED".equals(previous.status) && "AVAILABLE".equals(stop.status))))) {
                    points.put(stop.key, stop);
                }
            }
        }
        Map<String,Station> names = new TreeMap<>();
        for (Stop point : points.values()) {
            names.put(point.key, new Station(point, serving.get(point.key).size()));
        }
        routes = Collections.unmodifiableList(lines);
        services = Collections.unmodifiableMap(counts);
        stations = Collections.unmodifiableMap(names);
        withStops = listed;
        withoutStops = lines.size() - listed;
        entries = total;
        rawNames = raw.size();
        mapped = valid;
        estimated = approximate;
        womenOnly = pink;
    }
}
