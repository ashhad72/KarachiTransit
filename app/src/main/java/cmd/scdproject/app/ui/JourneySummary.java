package cmd.scdproject.app.ui;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;

import cmd.scdproject.app.R;
import cmd.scdproject.app.estimation.JourneyTimeEstimation;
import cmd.scdproject.app.estimation.JourneyTimeEstimation.Estimate;
import cmd.scdproject.app.fare.FareCalculator;
import cmd.scdproject.app.fare.FareQuote;
import cmd.scdproject.app.routing.RouteOption;
import static cmd.scdproject.app.ui.Ui.*;

/** Shared time display for search, connections and the journey map. */
public final class JourneySummary {
    private JourneySummary() {}

    public static String duration(int minutes) {
        if (minutes < 60) return minutes + " min";
        int hours = minutes / 60, remainder = minutes % 60;
        return hours + " hr" + (remainder == 0 ? "" : " " + remainder + " min");
    }

    public static void times(LinearLayout parent, Estimate time, FareQuote fare) {
        Context c = parent.getContext();
        LinearLayout panel = add(parent, stack(c), 14);
        panel.setBackground(shape(c, R.color.surface, 16, false));
        pad(panel, 14, 13);
        text(panel, c.getString(R.string.estimated_journey_time), 13, true, R.color.muted, 0);
        LinearLayout line = row(panel, 3);
        TextView total = text(line, duration(time.totalMinutes), 22, true, R.color.ink, 0);
        weight(total);
        text(line, c.getString(R.string.journey_fare, fare.fareRupees), 16, true, R.color.ink, 0);
        divider(panel, 10);
        int walking = time.walkingToMinutes + time.walkingFromMinutes;
        boolean split = c.getResources().getConfiguration().screenWidthDp < 370
                || c.getResources().getConfiguration().fontScale > 1.05f
                || time.busTravelMinutes >= 60 || walking >= 60;
        LinearLayout metrics = row(panel, 10);
        metric(metrics, R.string.time_walking, walking);
        metric(metrics, R.string.time_riding, time.busTravelMinutes);
        if (split) metrics = row(panel, 10);
        metric(metrics, R.string.time_waiting, time.waitingMinutes);
        metric(metrics, R.string.time_transfer, time.transferMinutes);
    }

    private static void metric(LinearLayout row, int label, int minutes) {
        Context c = row.getContext();
        LinearLayout column = add(row, stack(c), 0);
        weight(column);
        text(column, c.getString(label), 12, false, R.color.muted, 0);
        text(column, duration(minutes), 14, true, R.color.ink, 2);
    }

    /** Includes each boarding and ride once, even when the trip needs two buses. */
    public static void itinerary(LinearLayout card, RouteOption trip) {
        Estimate time = JourneyTimeEstimation.estimate(trip);
        FareQuote fare = FareCalculator.estimate(trip);
        times(card, time, fare);
        note(card, "Walk to bus  ·  " + distance(trip.walkingToBusKm)
                + "  ·  " + duration(time.walkingToMinutes), 12);
        int busCount = trip.segments == null ? 0 : trip.segments.size();
        if (busCount == 0) {
            text(card, trip.boardingStop + "  →  " + trip.destinationStop, 15, true, R.color.ink, 8);
            note(card, distance(trip.busDistanceKm) + "  ·  " + duration(time.busTravelMinutes) + " on bus", 4);
        }
        for (int i = 0; i < busCount; i++) {
            RouteOption.RouteSegment leg = trip.segments.get(i);
            if (i > 0) text(card, "Change at " + leg.boardingStop, 14, true, R.color.ink, 16);
            divider(card, 12);
            text(card, leg.routeCode + "  ·  " + leg.routeName, 16, true, R.color.ink, 12);
            note(card, leg.system, 3);
            text(card, leg.boardingStop + "  →  " + leg.destinationStop, 15, true, R.color.ink, 8);
            int ride = JourneyTimeEstimation.estimateBusSegmentMinutes(leg, busCount);
            note(card, distance(leg.busDistanceKm) + "  ·  " + duration(ride) + " on bus", 4);
            if (i < fare.legs.size()) note(card, fare.getLegDescription(i), 3);
        }
        divider(card, 14);
        note(card, "Walk from bus  ·  " + distance(trip.walkingFromBusKm)
                + "  ·  " + duration(time.walkingFromMinutes), 12);
        note(card, "Total  ·  " + distance(trip.totalDistanceKm) + " across all legs", 5);
    }
}
