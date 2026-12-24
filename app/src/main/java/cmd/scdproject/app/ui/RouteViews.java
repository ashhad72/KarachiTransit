package cmd.scdproject.app.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;
import java.util.Locale;

import cmd.scdproject.app.R;
import cmd.scdproject.app.models.TransitNetwork.Route;
import cmd.scdproject.app.models.TransitNetwork.Stop;
import static cmd.scdproject.app.ui.Ui.*;

public final class RouteViews {
    private RouteViews() {}

    public static void heading(LinearLayout box, Route line) {
        Context c = box.getContext();
        LinearLayout head = row(box,0);
        TextView code = text(head,line.code,15,true,R.color.paper,0);
        code.setBackground(shape(c,R.color.ink,10,false));
        pad(code,11,6);
        code.setMaxWidth(dp(c,155));
        if (line.womenOnly) {
            TextView badge = text(head,"Women only",12,true,R.color.pink,0);
            pad(badge,10,7);
            badge.setBackground(shape(c,R.color.pinkBg,10,false));
            ((LinearLayout.LayoutParams)badge.getLayoutParams()).leftMargin = dp(c,8);
        }
        text(box,line.name,18,true,R.color.ink,12);
        note(box,line.service,4);
    }

    public static void timeline(LinearLayout box, List<Stop> stops, boolean trip) {
        Context c = box.getContext();
        for (int i = 0; i < stops.size(); i++) {
            boolean first = i == 0, last = i == stops.size()-1;
            Stop stop = stops.get(i);
            LinearLayout section = row(box,0);
            section.setMinimumHeight(dp(c,46));
            FrameLayout rail = new FrameLayout(c);
            section.addView(rail,dp(c,28),MATCH);
            if (stops.size() > 1) {
                View track = new View(c);
                track.setBackgroundColor(c.getColor(R.color.line));
                FrameLayout.LayoutParams trackLp = new FrameLayout.LayoutParams(dp(c,2),MATCH,Gravity.CENTER);
                if (first) trackLp.topMargin = dp(c,22);
                if (last) trackLp.bottomMargin = dp(c,22);
                rail.addView(track,trackLp);
            }
            View point = new View(c);
            int size = dp(c,first || last ? 13 : 10);
            point.setBackground(shape(c,first || last ? R.color.ink : R.color.paper,
                    last ? 3 : 14,!first && !last));
            rail.addView(point,new FrameLayout.LayoutParams(size,size,Gravity.CENTER));
            TextView number = text(section,String.format(Locale.US,"%02d",i+1),12,false,R.color.muted,0);
            number.setMinWidth(dp(c,30));
            LinearLayout copy = add(section,stack(c),0);
            weight(copy);
            pad(copy,0,8);
            if (trip && (first || last)) {
                text(copy,first ? "BOARD" : "GET OFF",11,true,R.color.muted,0);
            }
            text(copy,stop.name,15,first || last,R.color.ink,0);
            if (!stop.mapped) note(copy,"Coordinates unavailable",2).setTextSize(12);
            else if ("ESTIMATED".equals(stop.status)) note(copy,"Estimated location",2).setTextSize(12);
        }
    }

    public static void disclosure(LinearLayout box,String text, boolean expanded, View.OnClickListener click) {
        LinearLayout line = row(box,4);
        line.setMinimumHeight(dp(box.getContext(),48));
        weight(text(line,text,14,true,R.color.ink,0));
        icon(line,expanded ? R.drawable.ic_up : R.drawable.ic_down,19,R.color.ink);
        line.setContentDescription(text + (expanded ? ", expanded" : ", collapsed"));
        action(line,click);
    }
}
