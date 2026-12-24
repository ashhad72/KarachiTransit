package cmd.scdproject.app.ui;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;

import cmd.scdproject.app.R;
import cmd.scdproject.app.estimation.JourneyTimeEstimation;
import cmd.scdproject.app.fare.FareCalculator;
import cmd.scdproject.app.repository.RouteRepository.Trip;
import cmd.scdproject.app.routing.RouteOption;

import static cmd.scdproject.app.ui.Ui.*;

public final class TripCards {
    private TripCards() {}

    public interface Actions {
        void expand(String id);
        void fullRoute(String id);
        void viewMap(RouteOption journey);
    }

    public static void show(LinearLayout container, Trip trip, boolean open, Actions actions) {
        LinearLayout card = card(container,14,false);
        RouteViews.heading(card,trip.route);
        divider(card,14);
        RouteOption option = trip.option();
        JourneyTimeEstimation.Estimate time = option == null ? null : JourneyTimeEstimation.estimate(option);
        walk(card, "Walk to board", trip.walkingToBusKm, time == null ? 0 : time.walkingToMinutes);
        stop(card,"Board at",trip.first().name,R.drawable.ic_start);
        stop(card,"Get off at",trip.last().name,R.drawable.ic_pin);
        walk(card, "Walk to " + trip.to.label(), trip.walkingFromBusKm,
                time == null ? 0 : time.walkingFromMinutes);
        divider(card,14);
        int middle = trip.stops.size()-2;
        text(card,count(trip.stops.size(),"stop")+" total  ·  "+middle+" intermediate",
                14,true,R.color.ink,16);
        note(card,(trip.reverse ? "Reverse" : "Forward")+" direction",3);
        if (Double.isFinite(trip.straightKm)) {
            note(card,"Board to drop-off, straight line  ·  "+distance(trip.straightKm),4);
        } else note(card,"Bus distance unavailable. A stop has no coordinates.",4);
        if (middle > 0 && !open) {
            StringBuilder preview = new StringBuilder("Via ");
            for (int i=1;i<=Math.min(middle,3);i++) {
                if (i>1) preview.append("  →  ");
                preview.append(trip.stops.get(i).name);
            }
            if (middle>3) preview.append("  +").append(middle-3).append(" more");
            note(card,preview.toString(),10);
        }
        if (time != null) JourneySummary.times(card, time, FareCalculator.estimate(option));
        RouteViews.disclosure(card,open ? "Hide timeline" : "Journey timeline",open,
                v -> actions.expand(open ? "" : trip.route.id));
        if (open) RouteViews.timeline(card,trip.stops,true);
        LinearLayout buttons = row(card,8);
        TextView full = button(buttons,"Full Route",false,0,v -> actions.fullRoute(trip.route.id));
        weight(full);
        if (option != null) {
            TextView map = button(buttons,"View map",true,0,v -> actions.viewMap(option));
            weight(map);
            ((LinearLayout.LayoutParams)map.getLayoutParams()).leftMargin = dp(card.getContext(),8);
        } else note(card,"Map, fare and time unavailable for incomplete coordinates.",10);
    }

    private static void walk(LinearLayout parent, String label, double km, int minutes) {
        LinearLayout line = row(parent, 12);
        line.setBackground(shape(parent.getContext(), R.color.surface, 12, false));
        pad(line, 10, 10);
        icon(line, R.drawable.ic_walk, 19, R.color.muted);
        TextView caption = text(line, label, 14, false, R.color.ink, 0);
        weight(caption);
        pad(caption, 8, 0);
        LinearLayout value = add(line, stack(parent.getContext()), 0);
        value.setGravity(android.view.Gravity.END);
        text(value, distance(km), 14, true, R.color.ink, 0);
        if (minutes > 0) note(value, "≈ " + JourneySummary.duration(minutes), 1).setTextSize(12);
    }

    private static void stop(LinearLayout parent,String label,String name,int icon) {
        Context c = parent.getContext();
        LinearLayout line = row(parent,12);
        icon(line,icon,22,R.color.ink);
        LinearLayout text = add(line,stack(c),0);
        weight(text);
        text.setPadding(dp(c,12),0,0,0);
        note(text,label,0).setTextSize(12);
        text(text,name,16,true,R.color.ink,0);
    }
}
