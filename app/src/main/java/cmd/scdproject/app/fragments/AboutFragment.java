package cmd.scdproject.app.fragments;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

import cmd.scdproject.app.R;
import cmd.scdproject.app.TransitApplication;
import cmd.scdproject.app.models.TransitNetwork;
import static cmd.scdproject.app.ui.Ui.*;

public final class AboutFragment extends TransitPage {
    private LinearLayout choices;
    public AboutFragment() { super(R.layout.fragment_about); }

    @Override protected void bind(View view) {
        LinearLayout body = view.findViewById(R.id.aboutBody);
        TransitNetwork stats = routes.data;
        title(body,"Appearance",22);
        choices = row(body,10);
        choices.setBackground(shape(requireContext(),R.color.surface,30,false));
        pad(choices,4,4);
        refreshAppearance();
        note(body,"Tap the header icon for light or dark. Hold it to follow your device.",9);

        LinearLayout mission = card(body,20,true);
        iconTitle(mission,R.drawable.ic_gps,"Our mission");
        note(mission,"Make a bus trip easier to plan, even when you only know the names of two stops.",8);
        LinearLayout vision = card(body,12,true);
        iconTitle(vision,R.drawable.ic_eye,"Our vision");
        note(vision,"A Karachi where every passenger can understand the network before leaving home.",8);
        title(body,"What you can do",24);
        note(body,"Browse services, find nearby stops, compare direct routes and connections, and check fares, maps and ordered stop lists.",8);
        title(body,"Why choose KarachiTransit?",24);
        note(body,"No account is needed. Local search works in both directions and women-only routes are labelled separately, even when services share a code.",8);
        LinearLayout table = card(body,22,false);
        title(table,"Project details",0);
        item(table,"City","Karachi, Pakistan");
        item(table,"Data source","routes.json");
        item(table,"Transport services",stats.services.size());
        item(table,"Total routes",stats.routes.size());
        item(table,"With stop lists",stats.withStops);
        item(table,"Without stop lists",stats.withoutStops);
        item(table,"Women-only routes",stats.womenOnly);
        item(table,"Unique stop names",stats.stations.size());
        item(table,"Raw name variants",stats.rawNames);
        item(table,"Total stop entries",stats.entries);
        item(table,"Without coordinates",stats.entries-stats.mapped);
        item(table,"Estimated coordinates",stats.estimated);
        title(body,"About the data",24);
        note(body,"We remove repeated spaces and trailing PDF symbols when grouping stop names. A stop entry counts each appearance on a route. Different locations can share a name.",8);
        note(body,"Stops without coordinates stay in the list. GPS skips them. Distances use the Haversine formula and are straight-line estimates. Each walk can be up to 2 km in a straight line. Footpaths can be longer. Estimated coordinates can affect the result.",12);
        note(body,"The directory is a local snapshot. Route directions, fares and travel times are estimates. Confirm service and boarding points before you travel.",12);
        title(body,"What needs internet?",24);
        note(body,"The dropdown uses a fixed list of saved places. Search all stops uses the local route directory. Both work offline, as do bus matching and timelines. MapLibre loads OpenStreetMap tiles online. Online place search sends your query to Nominatim and caches matches locally. Journey maps send coordinates to OSRM and Valhalla for suggested paths.",8);
        note(body,"Location is optional. A GPS fix can take longer offline. Your theme is saved on this device.",12);
        note(body,"Map data © OpenStreetMap contributors",18);
    }

    private void iconTitle(LinearLayout box,int image,String title) {
        LinearLayout line = row(box,0);
        icon(line,image,22,R.color.ink);
        text(line,"  "+title,18,true,R.color.ink,0);
    }

    private void item(LinearLayout table,String name,Object value) {
        divider(table,12);
        LinearLayout line = row(table,12);
        weight(note(line,name,0));
        text(line,value instanceof Integer ? String.format(Locale.US,"%,d",value) :
                value.toString(),14,true,R.color.ink,0);
    }

    public void refreshAppearance() {
        if (choices == null) return;
        choices.removeAllViews();
        String[] modes = getResources().getStringArray(R.array.appearance);
        for (int i=0; i<modes.length; i++) {
            int mode = i;
            boolean active = TransitApplication.appearance(requireContext()) == mode;
            TextView v = text(choices,modes[i],14,true,active ? R.color.paper : R.color.muted,0);
            weight(v);
            v.setGravity(Gravity.CENTER);
            v.setMinHeight(dp(requireContext(),48));
            v.setSelected(active);
            if (active) v.setBackground(shape(requireContext(),R.color.ink,32,false));
            action(v,t -> host().setAppearance(mode));
        }
    }

    @Override public void onDestroyView() { choices = null; super.onDestroyView(); }
}
