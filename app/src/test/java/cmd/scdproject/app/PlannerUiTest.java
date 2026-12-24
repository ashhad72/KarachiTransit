package cmd.scdproject.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ListPopupWindow;
import org.robolectric.shadows.ShadowListPopupWindow;
import cmd.scdproject.app.routing.RouteOption;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.widget.ViewPager2;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowActivity;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import cmd.scdproject.app.activities.MapPickerActivity;
import cmd.scdproject.app.viewmodel.HomeViewModel;
import cmd.scdproject.app.viewmodel.RouteSearchViewModel;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=37, qualifiers="w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PlannerUiTest {
    private ActivityController<MainActivity> controller;
    private MainActivity activity;
    private HomeViewModel home;
    private RouteSearchViewModel planner;

    private void idle() {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(450));
    }

    private void waitFor(BooleanSupplier ready) throws Exception {
        long end = System.nanoTime()+TimeUnit.SECONDS.toNanos(20);
        while (!ready.getAsBoolean() && System.nanoTime()<end) {
            Thread.sleep(25);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
        assertTrue("Timed out waiting for local data", ready.getAsBoolean());
        idle();
    }

    @Before public void launch() throws Exception {
        controller = Robolectric.buildActivity(MainActivity.class).setup();
        activity = controller.get();
        home = new ViewModelProvider(activity).get(HomeViewModel.class);
        planner = new ViewModelProvider(activity).get(RouteSearchViewModel.class);
        waitFor(() -> home.repository.getValue()!=null);
        assertNull(home.loadError.getValue());
        View nav = activity.findViewById(R.id.pill);
        assertTrue(nav.getHeight() > 0 && nav.getHeight() < activity.findViewById(R.id.windowRoot).getHeight()/3);
    }

    @After public void close() { if (controller != null) controller.pause().stop().destroy(); }

    private View find(View node, String label) {
        if (label.contentEquals(String.valueOf(node.getContentDescription())) ||
                (node instanceof TextView && label.contentEquals(((TextView)node).getText()))) return node;
        if (node instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)node;
            for (int i=0;i<group.getChildCount();i++) {
                View match = find(group.getChildAt(i),label);
                if (match != null) return match;
            }
        }
        return null;
    }

    private View named(String name) {
        View match = find(activity.findViewById(R.id.windowRoot),name);
        assertNotNull(name,match);
        return match;
    }

    private void click(View v) {
        while (!v.isClickable() && v.getParent() instanceof View) v = (View)v.getParent();
        assertTrue(v.performClick());
        idle();
    }

    private void set(int id, String value) {
        EditText v = activity.findViewById(id);
        v.requestFocus();
        v.setText(value);
        idle();
    }

    private void chooseDropdown(String name) {
        ListPopupWindow menu = ShadowListPopupWindow.getLatestListPopupWindow();
        assertNotNull(menu);
        assertTrue(menu.isShowing());
        var adapter = menu.getListView().getAdapter();
        for (int i=0; i<adapter.getCount(); i++) {
            if (name.equals(adapter.getItem(i))) {
                assertTrue(menu.performItemClick(i));
                idle();
                return;
            }
        }
        fail("Missing menu item " + name);
    }

    @Test public void connectionScreenShowsConsistentLegsAndTotal() {
        java.util.ArrayList<RouteOption> journeys = new java.util.ArrayList<>();
        journeys.add(JourneyTimeTest.twoBuses());
        android.content.Intent intent = new android.content.Intent(activity,
                cmd.scdproject.app.activities.RouteResultsActivity.class).putExtra("ROUTE_OPTIONS",journeys);
        var connection = Robolectric.buildActivity(
                cmd.scdproject.app.activities.RouteResultsActivity.class,intent).setup();
        try {
            View content = connection.get().findViewById(R.id.routesContainer);
            assertNotNull(find(content,"1 hr 33 min"));
            assertNotNull(find(content,"1 hr"));
            assertNotNull(find(content,"18 min"));
            assertNotNull(find(content,"12 min"));
            assertNotNull(find(content,"3 min"));
            assertNotNull(find(content,"10.00 km  ·  30 min on bus"));
            assertNull(find(content,"10.00 km  ·  27 min on bus"));
        } finally { connection.pause().stop().destroy(); }
    }

    @Test public void fixedDropdownPlansNipaWalkAndPassesItToMap() throws Exception {
        click(named("Search"));
        set(R.id.etStartingLocation,"malir h");
        chooseDropdown("Malir Halt");
        set(R.id.etDestination,"urdu c");
        chooseDropdown("Urdu College");
        click(named("Find Routes"));
        named("2 direct routes");
        named("D-7");
        named("W-18");
        named("NIPA Chorangi");
        named("NIPA");
        named("Walk to board");
        named("0 m");
        named("Walk to Urdu College");
        named("793 m");
        named("≈ 10 min");
        named("Estimated journey time");
        named("51 min");
        named("Walking");
        named("10 min");
        named("Bus ride");
        named("35 min");
        named("Waiting");
        named("6 min");
        named("Transfer");
        named("0 min");
        click(named("View map"));
        Intent map = Shadows.shadowOf(activity).getNextStartedActivity();
        RouteOption option = (RouteOption)map.getSerializableExtra("ROUTE_OPTION");
        assertEquals(24.913081,option.destinationLatitude,0);
        assertEquals(.792602334,option.walkingFromBusKm,1e-8);
        click(activity.findViewById(R.id.btnSwapLocations));
        named("Walk to Malir Halt");
        click(named("View map"));
        Intent reverse = Shadows.shadowOf(activity).getNextStartedActivity();
        RouteOption back = (RouteOption)reverse.getSerializableExtra("ROUTE_OPTION");
        assertEquals(.792602334,back.walkingToBusKm,1e-8);
        assertEquals(0,back.walkingFromBusKm,0);
        waitFor(() -> Boolean.TRUE.equals(home.roomReady.getValue()));
        click(named("Nearby routes & connections"));
        waitFor(() -> planner.events.getValue()!=null);
        assertNull(planner.events.getValue().error);
        var journeys = planner.events.getValue().journeys;
        assertTrue(journeys.stream().anyMatch(t -> !t.isConnected && t.routeCode.equals("D-7")));
        assertTrue(journeys.stream().anyMatch(t -> !t.isConnected && t.routeCode.equals("W-18")));
        for (RouteOption o : journeys) {
            assertTrue(o.walkingFromBusKm <= 2 && o.walkingToBusKm <= 2);
        }
    }

    @Test public void directoryIsOptInAndSavedCoordinatesAreIndependent() {
        click(named("Search"));
        set(R.id.etStartingLocation,"sir syed");
        chooseDropdown("Sir Syed University");
        assertEquals(24.9157,planner.place(true).lat,0);
        set(R.id.etDestination,"aladeen");
        chooseDropdown("No saved match · Search all stops");
        chooseDropdown("Aladeen Park");
        assertEquals("Aladeen Park",planner.place(false).name);
    }

    @Test public void planReverseTripAndOpenFullRoute() throws Exception {
        assertTrue(activity.findViewById(R.id.dots).getWidth()>0);
        ViewPager2 pager = activity.findViewById(R.id.carousel);
        assertEquals(4,pager.getAdapter().getItemCount());
        pager.setCurrentItem(2,false);
        idle();
        named("Follow every stop");
        click(named("Find Your Route"));
        set(R.id.etStartingLocation,"numai");
        chooseDropdown("Numaish");
        named("10 routes");
        set(R.id.etDestination,"Karimi Chowrangi");
        click(named("Find Routes"));
        named("1 direct route");
        named("Reverse direction");
        named("20 stops total  ·  18 intermediate");
        click(named("Journey timeline"));
        named("Patel Para (Guru Mandir)");
        click(named("Full Route"));
        assertEquals("route_01",planner.value("openRoute"));
        named("Abdullah Chowk (Surjani Town)");
        activity.getOnBackPressedDispatcher().onBackPressed();
        idle();
        named("Hide timeline");
        click(activity.findViewById(R.id.btnSwapLocations));
        named("Forward direction");
        click(activity.findViewById(R.id.clearDestination));
        assertNull(planner.place(false));
        set(R.id.etDestination,"Dockyard");
        click(named("Find Routes"));
        named("No direct route");
    }

    @Test public void directoryFiltersAndAppearance() throws Exception {
        click(named("Explore Bus Routes"));
        named("Showing 53 of 53 routes");
        set(R.id.filter,"KCR-1UP");
        named("Showing 1 of 53 routes");
        click(find(activity.findViewById(R.id.directory),"KCR-1UP"));
        named("The dataset has no stops for this route. It cannot be used for journey matching.");
        click(activity.findViewById(R.id.clearFilter));
        click(named("Local Bus Service  25"));
        named("Showing 25 of 53 routes");
        click(named("About"));
        named("Unique stop names");
        named("517");
        click(named("Light"));
        assertEquals(1,TransitApplication.appearance(activity));
        click(named("System"));
        assertEquals(0,TransitApplication.appearance(activity));
        click(named("Search"));
        waitFor(() -> home.roomReady.getValue()!=null);
        assertEquals(Boolean.TRUE,home.roomReady.getValue());
    }

    @Test public void bothMapPickersSendRolesAndReceivePins() {
        click(named("Search"));
        for (boolean start : new boolean[]{true,false}) {
            click(activity.findViewById(start ? R.id.btnPickStartMap : R.id.btnPickDestinationMap));
            ShadowActivity.IntentForResult launched = Shadows.shadowOf(activity).getNextStartedActivityForResult();
            assertNotNull(launched);
            assertEquals(MapPickerActivity.class.getName(),launched.intent.getComponent().getClassName());
            assertEquals(start ? "START" : "DESTINATION",launched.intent.getStringExtra("LOCATION_TYPE"));
            var stop = home.repository.getValue().data.routes.get(0).stops.get(start ? 0 : 2);
            Intent pin = new Intent().putExtra("SELECTED_LATITUDE",stop.lat).putExtra("SELECTED_LONGITUDE",stop.lon);
            Shadows.shadowOf(activity).receiveResult(launched.intent,Activity.RESULT_OK,pin);
            idle();
            assertEquals(stop.name,planner.place(start).name);
            assertEquals(0,planner.place(start).offsetKm,0.000001);
        }
    }

    @Test public void roomIndexAlsoFindsConnectingJourneys() throws Exception {
        waitFor(() -> home.roomReady.getValue()!=null);
        assertEquals(Boolean.TRUE,home.roomReady.getValue());
        click(named("Search"));
        set(R.id.etStartingLocation,"Karimi Chowrangi");
        set(R.id.etDestination,"Nasir Jump");
        click(named("Find Routes"));
        click(named("Nearby routes & connections"));
        waitFor(() -> planner.events.getValue()!=null);
        assertNull(planner.events.getValue().error);
        assertNotNull(planner.events.getValue().journeys);
        assertTrue(planner.events.getValue().journeys.stream().anyMatch(t -> t.isConnected));
        Intent i = Shadows.shadowOf(activity).getNextStartedActivity();
        assertNotNull(i);
        assertTrue(i.hasExtra("ROUTE_OPTIONS"));
    }

    @Test @Config(qualifiers="w360dp-h780dp-night-xhdpi")
    public void darkModeUsesInvertedPalette() throws Exception {
        assertTrue(cmd.scdproject.app.ui.Ui.dark(activity));
        assertEquals(0xff101113,activity.getColor(R.color.paper));
        click(named("Search"));
        set(R.id.etStartingLocation,"Khokhrapar");
        set(R.id.etDestination,"Dockyard");
        click(named("Find Routes"));
        named("Women only");
    }

    @Test public void locationDenialLeavesManualPlanningAvailable() {
        click(named("Search"));
        click(named("Use my location"));
        ShadowActivity.PermissionsRequest request = Shadows.shadowOf(activity).getLastRequestedPermission();
        assertNotNull(request);
        assertArrayEquals(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION,
                android.Manifest.permission.ACCESS_FINE_LOCATION}, request.requestedPermissions);
        int denied = android.content.pm.PackageManager.PERMISSION_DENIED;
        activity.onRequestPermissionsResult(request.requestCode,request.requestedPermissions,new int[]{denied,denied});
        idle();
        android.app.Dialog explanation = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertNotNull(explanation);
        assertTrue(explanation.isShowing());
        explanation.dismiss();
        set(R.id.etStartingLocation,"Tower");
        set(R.id.etDestination,"Dockyard");
        click(named("Find Routes"));
        assertTrue(planner.enabled("submitted"));
    }

    @Test @Config(qualifiers="sw720dp-w800dp-h1080dp-mdpi")
    public void tabletKeepsJourneyOnRecreation() throws Exception {
        click(named("Search"));
        set(R.id.etStartingLocation,"Numaish");
        set(R.id.etDestination,"Karimi Chowrangi");
        click(named("Find Routes"));
        click(named("Journey timeline"));
        controller.recreate();
        activity = controller.get();
        idle();
        named("Reverse direction");
        named("Hide timeline");
        assertEquals("Numaish",((EditText)activity.findViewById(R.id.etStartingLocation)).getText().toString());
    }

    @Test public void headerToggleSavesDarkModeAndLongPressRestoresSystem() {
        View button = activity.findViewById(R.id.theme);
        assertTrue(button.performClick());
        assertEquals(2,TransitApplication.appearance(activity));
        assertTrue(button.performLongClick());
        assertEquals(0,TransitApplication.appearance(activity));
        idle();
    }
}
