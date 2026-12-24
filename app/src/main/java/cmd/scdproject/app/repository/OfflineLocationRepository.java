package cmd.scdproject.app.repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import cmd.scdproject.app.models.Place;
import cmd.scdproject.app.models.TransitNetwork;
import cmd.scdproject.app.models.TransitNetwork.Station;

/** Local autocomplete. Each row counts distinct route IDs, including women-only services. */
public final class OfflineLocationRepository {
    private final TransitNetwork network;

    public OfflineLocationRepository(TransitNetwork network) {
        this.network = network;
    }

    /** Default dropdown. Match the original prefix-first, alphabetical ordering. */
    public List<Place> savedPlaces(String text) {
        String query = TransitNetwork.searchKey(text);
        List<Place> matches = new ArrayList<>();
        if (query.isEmpty()) return matches;
        for (Place place : SavedLocations.BY_NAME.values()) {
            if (TransitNetwork.searchKey(place.name).contains(query)) matches.add(place);
        }
        matches.sort(Comparator.comparingInt((Place p) ->
                TransitNetwork.searchKey(p.name).startsWith(query) ? 0 : 1)
                .thenComparing(p -> p.name, String.CASE_INSENSITIVE_ORDER));
        return new ArrayList<>(matches.subList(0, Math.min(10, matches.size())));
    }

    /** Typed names and tapped suggestions use the same point. Permit exact directory names too. */
    public Place resolve(String text) {
        String key = TransitNetwork.key(text);
        Place saved = SavedLocations.BY_NAME.get(key);
        if (saved != null) return saved;
        Station station = network.stations.get(key);
        return station == null ? null : new Place(station.representative);
    }

    public int routeCount(Place place) {
        Station station = network.stations.get(TransitNetwork.key(place.name));
        return station == null ? 0 : station.count;
    }

    /** Additional directory lookup is requested explicitly, separate from saved places. */
    public List<Station> searchLocations(String text, int limit) {
        String query = TransitNetwork.searchKey(text);
        List<Station> result = new ArrayList<>();
        if (query.isEmpty() || limit <= 0) return result;
        for (Station station : network.stations.values()) {
            if (station.searchable.contains(query)) result.add(station);
        }
        result.sort(Comparator.comparingInt((Station s) -> s.searchable.equals(query) ? 0 :
                        s.searchable.startsWith(query) ? 1 : 2)
                .thenComparingInt(s -> -s.count).thenComparing(s -> s.key));
        return new ArrayList<>(result.subList(0, Math.min(limit, result.size())));
    }
}
