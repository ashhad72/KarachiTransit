package cmd.scdproject.app.fragments;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

import cmd.scdproject.app.R;
import cmd.scdproject.app.activities.JourneyMapActivity;
import cmd.scdproject.app.activities.MapPickerActivity;
import cmd.scdproject.app.activities.RouteResultsActivity;
import cmd.scdproject.app.location.NearestStopFinder;
import cmd.scdproject.app.models.GeocodingResult;
import cmd.scdproject.app.models.Place;
import cmd.scdproject.app.repository.RouteRepository.Trip;
import cmd.scdproject.app.routing.RouteOption;
import cmd.scdproject.app.repository.DirectMatcher;
import cmd.scdproject.app.ui.LocationDropdown;
import cmd.scdproject.app.ui.TripCards;
import cmd.scdproject.app.viewmodel.RouteSearchViewModel;
import static cmd.scdproject.app.ui.Ui.*;

public final class SearchFragment extends TransitPage implements TripCards.Actions {
    private EditText start, end;
    private LinearLayout results;
    private LocationDropdown startMenu, endMenu;
    private TextView startDetail, endDetail, status;
    private View clearStart, clearEnd, nearby;
    private ScrollView scroll;
    private boolean setting;
    private AlertDialog dialog;

    public SearchFragment() { super(R.layout.fragment_search); }

    private final ActivityResultLauncher<Intent> picker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                if (result.getResultCode() != android.app.Activity.RESULT_OK || data == null) return;
                planner.state.set("mapLat",data.getDoubleExtra("SELECTED_LATITUDE",Double.NaN));
                planner.state.set("mapLon",data.getDoubleExtra("SELECTED_LONGITUDE",Double.NaN));
                if (start != null) readPin();
            });

    private final ActivityResultLauncher<String[]> permission = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), grants -> {
                if (allowed()) planner.locate();
                else {
                    planner.state.set("denied",true);
                    if (start != null) denied();
                }
            });

    @Override protected void bind(View v) {
        scroll = v.findViewById(R.id.searchScroll);
        start = v.findViewById(R.id.etStartingLocation);
        end = v.findViewById(R.id.etDestination);
        startDetail = v.findViewById(R.id.detailStart);
        endDetail = v.findViewById(R.id.detailDestination);
        clearStart = v.findViewById(R.id.clearStart);
        clearEnd = v.findViewById(R.id.clearDestination);
        results = v.findViewById(R.id.results);
        status = v.findViewById(R.id.status);
        startMenu = bindInput(true);
        endMenu = bindInput(false);
        clearStart.setOnClickListener(x -> clear(true));
        clearEnd.setOnClickListener(x -> clear(false));
        v.findViewById(R.id.btnSwapLocations).setOnClickListener(x -> {
            boolean resubmit = planner.enabled("submitted");
            planner.swap();
            updateFields();
            dismissRows();
            if (resubmit) submit();
        });
        v.findViewById(R.id.btnPickStartMap).setOnClickListener(x -> pick(true));
        v.findViewById(R.id.btnPickDestinationMap).setOnClickListener(x -> pick(false));
        v.findViewById(R.id.btnCurrentLocation).setOnClickListener(x -> {
            dismissRows();
            if (allowed()) planner.locate();
            else permission.launch(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION});
        });
        v.findViewById(R.id.btnFindRoutes).setOnClickListener(x -> submit());
        LinearLayout tips = card(v.findViewById(R.id.tips),22,true);
        text(tips,"Good to know",17,true,R.color.ink,0);
        note(tips,"Type three characters for saved places. Choose Search all stops for the full directory. Both lists work offline.",8);
        note(tips,"Find Routes checks up to 2 km on foot at each end. GPS and map searches start at your selected point. Actual paths can be longer than the straight-line estimates.",8);
        note(tips,"A pink badge marks a women-only bus. Confirm the direction and service with the operator.",8);
        updateFields();
        if (planner.enabled("submitted")) renderResults();
        home.roomReady.observe(getViewLifecycleOwner(), ready -> updateNearby());
        planner.status.observe(getViewLifecycleOwner(),this::message);
        planner.events.observe(getViewLifecycleOwner(),this::event);
        readPin();
        if (planner.enabled("denied")) denied();
        Integer y = planner.state.get("plannerY");
        if (y != null && y > 0) scroll.post(() -> { if (scroll != null) scroll.scrollTo(0,y); });
    }

    private EditText field(boolean origin) { return origin ? start : end; }
    private LocationDropdown bindInput(boolean origin) {
        EditText input = field(origin);
        LocationDropdown menu = new LocationDropdown(input, routes.locations,
                point -> choose(origin, point), () -> {
                    dismissRows();
                    planner.geocode(origin);
                });
        watch(input, text -> {
            if (setting) return;
            planner.edit(origin,text,null);
            results.removeAllViews();
            nearby = null;
            syncDetail(origin);
            menu.update();
        });
        input.setOnFocusChangeListener((v,active) -> {
            if (active && planner.place(origin) == null) menu.update();
            else menu.close();
        });
        input.setOnClickListener(v -> { if (planner.place(origin) == null) menu.update(); });
        input.setOnEditorActionListener((v,id,event) -> {
            if (origin && resolve(true)) end.requestFocus();
            else if (!origin) submit();
            return true;
        });
        return menu;
    }

    private void syncDetail(boolean origin) {
        Place p = planner.place(origin);
        TextView detail = origin ? startDetail : endDetail;
        (origin ? clearStart : clearEnd).setVisibility(planner.text(origin).isEmpty() ? View.GONE : View.VISIBLE);
        if (p == null) { detail.setVisibility(View.GONE); return; }
        int serving = routes.locations.routeCount(p);
        String text = serving > 0 ? count(serving,"route") : "Saved place";
        if (p.anchored()) {
            text = p.source+"  ·  "+distance(p.offsetKm)+" straight-line to nearest stop"+
                    (!DirectMatcher.withinReach(p.offsetKm) ? "\nNo stop within 2 km. Check your selected point." : "");
        }
        if (!p.hasPoint()) text += "  ·  No coordinates";
        else if ("ESTIMATED".equals(p.status)) text += "  ·  Estimated location";
        detail.setVisibility(View.VISIBLE);
        detail.setText(text);
    }

    private void updateFields() {
        setting = true;
        start.setError(null);
        end.setError(null);
        start.setText(planner.text(true));
        end.setText(planner.text(false));
        setting = false;
        syncDetail(true);
        syncDetail(false);
        results.removeAllViews();
        nearby = null;
    }

    private void clear(boolean origin) {
        field(origin).setText("");
        field(origin).requestFocus();
    }

    private void dismissRows() {
        startMenu.close();
        endMenu.close();
        hideKeyboard(start);
        hideKeyboard(end);
    }

    private void choose(boolean origin, Place point) {
        planner.edit(origin,point.name,point);
        updateFields();
        dismissRows();
    }

    private boolean resolve(boolean origin) {
        if (planner.place(origin) != null) return true;
        String query = planner.text(origin).trim();
        Place exact = routes.locations.resolve(query);
        if (exact != null) {
            choose(origin, exact);
            return true;
        }
        EditText input = field(origin);
        input.requestFocus();
        if (query.length() < 3) input.setError("Type at least 3 characters or use the map");
        else (origin ? startMenu : endMenu).update();
        return false;
    }

    private void submit() {
        planner.cancel();
        if (!resolve(true) || !resolve(false)) return;
        dismissRows();
        if (planner.place(true).samePoint(planner.place(false))) {
            message("These points are in the same location. Choose a different destination.");
            return;
        }
        planner.state.set("submitted",true);
        renderResults();
        scroll.post(() -> { if (scroll != null) scroll.smoothScrollTo(0,results.getTop()); });
    }

    private void renderResults() {
        results.removeAllViews();
        Place a = planner.place(true), b = planner.place(false);
        if (a == null || b == null) return;
        List<Trip> trips = routes.direct(a,b);
        title(results,trips.isEmpty() ? "No direct route" : trips.size() == 1 ?
                "1 direct route" : trips.size()+" direct routes",22);
        note(results,a.label() + "  →  " + b.label(),5);
        if (trips.isEmpty()) {
            note(results, a.hasPoint() && b.hasPoint()
                    ? "No single bus found within 2 km of both points. Try a connection or change a location."
                    : "No matching stop pair. Select points with coordinates to check nearby buses.",12);
        } else {
            note(results,"Each walk is limited to 2 km in a straight line. Street distances may be longer.",8);
        }
        for (Trip trip : trips) TripCards.show(results,trip,
                planner.value("openTrip").equals(trip.route.id),this);
        nearby = null;
        if (a.hasPoint() && b.hasPoint()) {
            nearby = button(results,"Nearby routes & connections",false,18,v -> planner.nearby());
            updateNearby();
            note(results,"Compare these buses with journeys that include one transfer.",8);
        } else note(results,"Nearby search requires coordinates for both stops.",12);
    }

    private void updateNearby() {
        if (nearby == null) return;
        Boolean ready = home.roomReady.getValue();
        nearby.setEnabled(Boolean.TRUE.equals(ready));
        ((TextView)nearby).setText(ready == null ? "Preparing nearby routes…" :
                ready ? "Nearby routes & connections" : "Nearby index unavailable");
    }

    @Override public void expand(String id) {
        planner.state.set("openTrip",id);
        renderResults();
    }

    @Override public void fullRoute(String id) { host().openRoute(id); }
    @Override public void viewMap(RouteOption option) {
        startActivity(new Intent(requireContext(),JourneyMapActivity.class).putExtra("ROUTE_OPTION",option));
    }

    private void message(String text) {
        status.setText(text);
        status.setVisibility(text == null || text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private boolean allowed() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void denied() {
        planner.state.set("denied",false);
        dialog = new AlertDialog.Builder(requireContext()).setTitle("Location permission is off")
                .setMessage("Enter a stop manually, choose a map point or allow location in app settings.")
                .setNegativeButton("Choose manually",null)
                .setPositiveButton("App settings",(d,which) -> startActivity(new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+requireContext().getPackageName()))))
                .show();
    }

    private void pick(boolean origin) {
        dismissRows();
        planner.cancel();
        planner.state.set("pickingStart",origin);
        Intent intent = new Intent(requireContext(),MapPickerActivity.class)
                .putExtra("LOCATION_TYPE",origin ? "START" : "DESTINATION");
        Place p = planner.place(origin);
        if (p != null && p.hasPoint()) intent.putExtra("INITIAL_LATITUDE",p.lat)
                .putExtra("INITIAL_LONGITUDE",p.lon);
        picker.launch(intent);
    }

    private void readPin() {
        Double lat = planner.state.remove("mapLat");
        Double lon = planner.state.remove("mapLon");
        if (lat != null && lon != null) locate(planner.enabled("pickingStart"),lat,lon,"Map pin");
    }

    private void locate(boolean origin,double lat,double lon,String label) {
        Place place = NearestStopFinder.nearest(routes.data,lat,lon,label);
        if (place == null) message("No usable coordinates. Select a stop by name.");
        else choose(origin,place);
    }

    private void event(RouteSearchViewModel.Event event) {
        if (event == null || event.consumed) return;
        event.consumed = true;
        if (event.error != null) {
            message(event.error);
            scroll.post(() -> {
                if (scroll != null) scroll.smoothScrollTo(0,status.getTop()-dp(requireContext(),80));
            });
        } else if (event.location != null) {
            locate(true,event.location.getLatitude(),event.location.getLongitude(),"GPS");
        } else if (event.places != null) {
            String[] labels = new String[event.places.size()];
            for (int i=0;i<labels.length;i++) labels[i] = event.places.get(i).displayName;
            dialog = new AlertDialog.Builder(requireContext()).setTitle("Places · OpenStreetMap")
                    .setItems(labels,(d,index) -> {
                        GeocodingResult p = event.places.get(index);
                        locate(event.origin,p.latitude,p.longitude,p.displayName.split(",")[0]);
                    }).setNegativeButton("Cancel",null).show();
        } else if (event.journeys != null) {
            Intent intent = new Intent(requireContext(),RouteResultsActivity.class);
            intent.putExtra("ROUTE_OPTIONS",new ArrayList<>(event.journeys));
            startActivity(intent);
        }
    }

    @Override public void onPause() {
        if (startMenu != null) startMenu.close();
        if (endMenu != null) endMenu.close();
        super.onPause();
    }

    @Override public void onDestroyView() {
        if (dialog != null) dialog.dismiss();
        if (scroll != null) planner.state.set("plannerY",scroll.getScrollY());
        dialog = null;
        scroll = null;
        results = null;
        startMenu = endMenu = null;
        start = end = null;
        startDetail = endDetail = status = null;
        clearStart = clearEnd = nearby = null;
        super.onDestroyView();
    }
}
