package cmd.scdproject.app;

import org.junit.BeforeClass;
import org.junit.Test;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import cmd.scdproject.app.estimation.JourneyTimeEstimation;
import cmd.scdproject.app.location.NearestStopFinder;
import cmd.scdproject.app.models.Place;
import cmd.scdproject.app.models.TransitNetwork;
import cmd.scdproject.app.repository.DirectMatcher;
import cmd.scdproject.app.repository.RouteRepository;
import cmd.scdproject.app.repository.RouteRepository.Trip;
import cmd.scdproject.app.routing.RouteOption;
import static org.junit.Assert.*;

public class WalkingRoutesTest {
    private static RouteRepository repo;
    private static Place malir, college;

    @BeforeClass public static void load() throws Exception {
        repo = new RouteRepository(new TransitNetwork(Files.readString(Paths.get("src/main/assets/routes.json"))));
        malir = repo.locations.resolve("Malir Halt");
        college = repo.locations.resolve("Urdu College");
    }

    @Test public void savedPlacesSurviveAnEmptyCatalogAndKeepOriginalCoordinates() throws Exception {
        RouteRepository empty = new RouteRepository(new TransitNetwork("[]"));
        assertEquals("Malir Halt",empty.locations.savedPlaces("malir h").get(0).name);
        assertEquals("Urdu College",empty.locations.savedPlaces("urdu c").get(0).name);
        assertEquals(24.917822,empty.locations.resolve("nipa").lat,0);
        assertEquals(24.9157,empty.locations.resolve("Sir Syed University").lat,0);
        assertEquals(0,empty.locations.routeCount(malir));
        assertEquals(5,repo.locations.routeCount(college));
        assertTrue(repo.locations.savedPlaces("aladeen").isEmpty());
        assertNotNull(repo.locations.resolve("Aladeen Park"));
        assertEquals(10,repo.locations.savedPlaces("a").size());
        assertSame(malir,repo.locations.savedPlaces("malir h").get(0));
        assertEquals(24.913081, college.lat,0);
    }

    @Test public void malirHaltToUrduCollegeFindsBothNipaBusesWithoutTransfers() {
        List<Trip> trips = repo.direct(malir,college);
        assertEquals(2,trips.size());
        for (String code : new String[]{"D-7","W-18"}) {
            Trip t = trips.stream().filter(x -> x.route.code.equals(code)).findFirst().get();
            assertEquals("Malir Halt",t.first().name);
            assertEquals(code.equals("D-7") ? "NIPA Chorangi" : "NIPA", t.last().name);
            assertEquals(code.equals("W-18"), t.reverse);
            assertEquals(0,t.walkingToBusKm,0);
            assertEquals(.792602334,t.walkingFromBusKm,1e-8);
            RouteOption option = t.option();
            assertFalse(option.isConnected);
            assertEquals(t.walkingFromBusKm,option.walkingFromBusKm,0);
            assertEquals(10,JourneyTimeEstimation.estimate(option).walkingFromMinutes);
            assertEquals(college.lat,option.destinationLatitude,0);
            assertEquals(college.lon,option.destinationLongitude,0);
            assertEquals(t.last().lat,option.dropoffLatitude,0);
            assertEquals(t.last().lon,option.dropoffLongitude,0);
            assertEquals(option.busDistanceKm+t.walkingFromBusKm,option.totalDistanceKm,1e-9);
        }
    }

    @Test public void swappingEndpointsReversesBothWalksAndTheActualStopOrder() {
        List<Trip> back = repo.direct(college,malir);
        assertEquals(2,back.size());
        for (Trip t : repo.direct(malir,college)) {
            Trip r = back.stream().filter(x -> x.route.id.equals(t.route.id)).findFirst().get();
            assertNotEquals(t.reverse,r.reverse);
            assertEquals(t.walkingFromBusKm,r.walkingToBusKm,1e-9);
            assertEquals(0,r.walkingFromBusKm,0);
            assertEquals(r.stops.size(),t.stops.size());
            for (int j=0;j<t.stops.size();j++) assertSame(t.stops.get(j),r.stops.get(r.stops.size()-1-j));
        }
    }

    private static RouteRepository line() throws Exception {
        return new RouteRepository(new TransitNetwork("""
                [{"routeId":"line","stops":[
                   {"name":"A","latitude":25,"longitude":67},
                   {"name":"B","latitude":25,"longitude":67.1}]}]
                """));
    }

    private static Place offset(String name, double pointLongitude, double km) {
        return new Place(name,25+Math.toDegrees(km/6371),pointLongitude);
    }

    @Test public void twoKilometresIsInclusiveAtEachEndIndependently() throws Exception {
        RouteRepository local = line();
        Place a = offset("A",67,2), b = offset("B",67.1,2);
        Trip trip = local.direct(a,b).get(0);
        assertEquals(2,trip.walkingToBusKm,1e-9);
        assertEquals(2,trip.walkingFromBusKm,1e-9);
        assertEquals(4,trip.walkingToBusKm+trip.walkingFromBusKm,1e-9);
        assertTrue(local.direct(offset("A",67,2.001),b).isEmpty());
        assertTrue(local.direct(a,offset("B",67.1,2.001)).isEmpty());
        assertFalse(DirectMatcher.withinReach(Double.NaN));
        assertFalse(DirectMatcher.withinReach(Double.POSITIVE_INFINITY));
        assertFalse(DirectMatcher.withinReach(-0.001));
    }

    @Test public void gpsAndMapUseRealPinsEvenWhenNamesMatchTheRoute() throws Exception {
        RouteRepository local = line();
        Place gps = NearestStopFinder.nearest(local.data,25.01,67,"GPS");
        Place pin = NearestStopFinder.nearest(local.data,25.013,67.1,"Map pin");
        Trip t = local.direct(gps,pin).get(0);
        assertEquals(gps.offsetKm,t.walkingToBusKm,1e-9);
        assertEquals(pin.offsetKm,t.walkingFromBusKm,1e-9);
        assertEquals(gps.lat,t.option().startLatitude,0);
        assertEquals(pin.lat,t.option().destinationLatitude,0);
        assertTrue(local.direct(NearestStopFinder.nearest(local.data,25.03,67,"GPS"),pin).isEmpty());
        assertTrue(local.direct(gps,NearestStopFinder.nearest(local.data,25.03,67.1,"Map pin")).isEmpty());
    }

    @Test public void missingGeometryDoesNotCreateFakeWalksOrPaths() throws Exception {
        RouteRepository local = new RouteRepository(new TransitNetwork("""
                [{"routeId":"line","stops":[
                   {"name":"A","latitude":25,"longitude":67},
                   {"name":"Gap"},
                   {"name":"B","latitude":25,"longitude":67.1}]}]
                """));
        Trip trip = local.direct(offset("House",67,1),offset("School",67.1,0.5)).get(0);
        assertEquals(1,trip.walkingToBusKm,1e-8);
        assertEquals(.5,trip.walkingFromBusKm,1e-8);
        assertEquals("Gap",trip.stops.get(1).name);
        assertNull(trip.option());
        assertTrue(local.direct(offset("House",67,1),new Place("Gap",Double.NaN,Double.NaN)).isEmpty());
    }
}
