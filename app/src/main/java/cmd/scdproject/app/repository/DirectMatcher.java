package cmd.scdproject.app.repository;

import java.util.ArrayList;
import java.util.List;

import cmd.scdproject.app.models.Place;
import cmd.scdproject.app.models.TransitNetwork;
import cmd.scdproject.app.utils.DistanceUtils;

/** One set of walking, direction and ranking rules for the catalog and Room. */
public final class DirectMatcher {
    public static final double MAX_WALK_KM = 2.0;

    public static boolean withinReach(double km) {
        // Accommodate floating point roundoff at exactly 2 km, without rounding for display.
        return Double.isFinite(km) && km >= 0 && km <= MAX_WALK_KM + 1e-9;
    }

    private final Place from, to;
    private final String originKey, destinationKey;
    private final List<Point> points = new ArrayList<>();

    DirectMatcher(Place from, Place to) {
        this.from = from;
        this.to = to;
        originKey = TransitNetwork.key(from.name);
        destinationKey = TransitNetwork.key(to.name);
    }

    private static final class Point {
        final double lat, lon, in, out;
        final boolean namedStart, namedEnd;
        Point(double lat, double lon, double in, double out, boolean namedStart, boolean namedEnd) {
            this.lat = lat;
            this.lon = lon;
            this.in = in;
            this.out = out;
            this.namedStart = namedStart;
            this.namedEnd = namedEnd;
        }
    }

    void add(String key, double lat, double lon) {
        boolean mapped = TransitNetwork.valid(lat, lon);
        points.add(new Point(lat, lon, walk(from, lat, lon, mapped), walk(to, lat, lon, mapped),
                !from.anchored() && key.equals(originKey), !to.anchored() && key.equals(destinationKey)));
    }

    private static double walk(Place place, double lat, double lon, boolean mapped) {
        return mapped && place.hasPoint()
                ? DistanceUtils.calculateDistance(place.lat, place.lon, lat, lon) : Double.NaN;
    }

    static final class Match implements Comparable<Match> {
        final int board, exit;
        final double in, out, ride;
        private final int named;

        Match(int board, int exit, Point start, Point end, double ride) {
            this.board = board;
            this.exit = exit;
            this.in = start.in;
            this.out = end.out;
            this.ride = ride;
            named = (start.namedStart ? 1 : 0) + (end.namedEnd ? 1 : 0);
        }

        @Override public int compareTo(Match other) {
            // Preserve the original walk-to, walk-from, ride priority. Prefer the
            // requested name when multiple stops share coordinates on the same line.
            int order = Double.compare(in, other.in);
            if (order == 0) order = Double.compare(out, other.out);
            if (order == 0) order = Integer.compare(other.named, named);
            if (order == 0) order = Double.compare(ride, other.ride);
            if (order == 0) order = Integer.compare(Math.abs(exit-board), Math.abs(other.exit-other.board));
            return order;
        }
    }

    Match best() {
        if (from.samePoint(to)) return null;
        Match best = null;
        // Grow a contiguous section in both directions. Missing geometry is never
        // joined across a gap. Exact names can still provide a timetable-free timeline.
        for (int i = 0; i < points.size(); i++) {
            Point start = points.get(i);
            if (!withinReach(start.in) && !(Double.isNaN(start.in) && start.namedStart)) continue;
            for (int direction = -1; direction <= 1; direction += 2) {
                double ride = 0;
                for (int j = i + direction; j >= 0 && j < points.size(); j += direction) {
                    Point previous = points.get(j - direction), end = points.get(j);
                    if (TransitNetwork.valid(previous.lat, previous.lon) && TransitNetwork.valid(end.lat,end.lon)) {
                        ride += DistanceUtils.calculateDistance(previous.lat, previous.lon, end.lat, end.lon);
                    } else ride = Double.NaN;
                    if (!withinReach(end.out) && !(Double.isNaN(end.out) && end.namedEnd)) continue;
                    if ((!Double.isFinite(start.in) || !Double.isFinite(end.out))
                            && !(start.namedStart && end.namedEnd)) continue;
                    if (start.lat == end.lat && start.lon == end.lon && TransitNetwork.valid(start.lat,start.lon)) continue;
                    Match current = new Match(i, j, start, end, ride);
                    if (best == null || current.compareTo(best) < 0) best = current;
                }
            }
        }
        return best;
    }
}
