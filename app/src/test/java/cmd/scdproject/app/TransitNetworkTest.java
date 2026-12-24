package cmd.scdproject.app;

import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import cmd.scdproject.app.estimation.JourneyTimeEstimation;
import cmd.scdproject.app.fare.FareCalculator;
import cmd.scdproject.app.location.NearestStopFinder;
import cmd.scdproject.app.models.Place;
import cmd.scdproject.app.models.TransitNetwork;
import cmd.scdproject.app.models.TransitNetwork.Route;
import cmd.scdproject.app.models.TransitNetwork.Station;
import cmd.scdproject.app.models.TransitNetwork.Stop;
import cmd.scdproject.app.repository.RouteRepository;
import cmd.scdproject.app.repository.RouteRepository.Trip;
import cmd.scdproject.app.utils.DistanceUtils;
import static org.junit.Assert.*;

public class TransitNetworkTest {
    private static RouteRepository repo;
    private static TransitNetwork data;

    @BeforeClass public static void load() throws Exception {
        data = new TransitNetwork(Files.readString(Paths.get("src/main/assets/routes.json")));
        repo = new RouteRepository(data);
    }

    private Place point(String name) {
        return new Place(data.stations.get(TransitNetwork.key(name)).representative);
    }

    @Test public void countsBelongToTheSuppliedSnapshot() {
        assertEquals(53,data.routes.size());
        assertEquals(5,data.services.size());
        assertEquals(49,data.withStops);
        assertEquals(4,data.withoutStops);
        assertEquals(698,data.rawNames);
        assertEquals(517,data.stations.size());
        assertEquals(1188,data.entries);
        assertEquals(1188,data.mapped);
        assertEquals(201,data.estimated);
        assertEquals(5,data.womenOnly);
        assertEquals(16,data.routes.get(12).stops.size());
        assertEquals(17,data.routes.get(12).listed);
    }

    @Test public void searchHandlesPdfMarksPunctuationAndCountsDistinctRoutes() {
        List<Station> result = repo.locations.searchLocations("  TOweR  ",6);
        assertEquals("Tower",result.get(0).name);
        assertEquals(18,result.get(0).count);
        assertEquals("Nagan Chowrangi",repo.locations.searchLocations("naGAN cho",1).get(0).name);
        assertEquals(7,data.stations.get("nagan chowrangi").count);
        assertEquals("PAF Base Faisal", data.stations.get("paf base faisal").name);
        assertEquals("Khokhrapar",data.routes.get(2).stops.get(0).name);
        assertTrue(repo.locations.searchLocations("",6).isEmpty());
        assertTrue(repo.locations.searchLocations("not a location here",6).isEmpty());
        assertEquals(6,repo.locations.searchLocations("a",6).size());
    }

    @Test public void directoryFindsCodesServicesNamesAndStops() {
        assertEquals(25,repo.filter("","Local Bus Service").size());
        assertEquals("W-11",repo.filter("w11","").get(0).code);
        assertEquals(5,repo.filter("pink bus","").size());
        assertEquals(4,repo.filter("KCR","").size());
        assertEquals(1,repo.filter("Karimi Chowrangi","").size());
        assertEquals(1,repo.filter("Abdullah Chowk","Karachi Breeze (BRT)").size());
        assertTrue(repo.filter("W11","Peoples Bus Service").isEmpty());
        assertTrue(repo.filter("KCR-1UP","").get(0).stops.isEmpty());
    }

    @Test public void bidirectionalJourneyUsesOnlyTheSelectedSection() {
        Place a = point("Karimi Chowrangi"), b = point("Numaish");
        Trip forward = repo.direct(a,b).get(0), back = repo.direct(b,a).get(0);
        assertFalse(forward.reverse);
        assertTrue(back.reverse);
        assertEquals(20,forward.stops.size());
        assertEquals(18,back.stops.size()-2);
        for (int i=0;i<forward.stops.size();i++)
            assertSame(forward.stops.get(i),back.stops.get(19-i));
        assertEquals("Numaish",back.option().busStops.get(0).stopName);
        assertEquals(back.straightKm,forward.straightKm,0.0000001);
        assertTrue(forward.straightKm<=forward.option().busDistanceKm);
        assertTrue(FareCalculator.estimate(back.option()).fareRupees>0);
        assertTrue(JourneyTimeEstimation.estimate(back.option()).totalMinutes>0);
        assertTrue(repo.direct(a,a).isEmpty());
        assertTrue(repo.direct(a,point("Dockyard")).isEmpty());
    }

    @Test public void pinkAndGeneralServicesWithTheSameCodeRemainSeparate() {
        List<Trip> trips = repo.direct(point("Khokhrapar"),point("Dockyard"));
        assertEquals(2,trips.size());
        assertEquals("R1",trips.get(0).route.code);
        assertEquals("R1",trips.get(1).route.code);
        assertNotEquals(trips.get(0).route.id,trips.get(1).route.id);
        assertFalse(trips.get(0).route.womenOnly);
        assertTrue(trips.get(1).route.womenOnly);
    }

    @Test public void eachRouteIsRecoverableInBothDirections() {
        for (Route line : data.routes) {
            if (line.stops.size()<2) continue;
            for (boolean reverse : new boolean[]{true,false}) {
                Place a = new Place(line.stops.get(reverse ? line.stops.size()-1 : 0));
                Place b = new Place(line.stops.get(reverse ? 0 : line.stops.size()-1));
                Trip match = repo.direct(a,b).stream().filter(t -> t.route.id.equals(line.id)).findFirst().get();
                assertEquals(line.id,line.stops.size(),match.stops.size());
                assertEquals(reverse,match.reverse);
                assertEquals(a.name,match.first().name);
                assertEquals(b.name,match.last().name);
                assertNotNull(match.option());
            }
        }
    }

    @Test public void nearestUsesAnActualOccurrenceAndPreservesPinCoordinates() {
        Stop stop = data.routes.get(0).stops.get(0);
        Place nearest = NearestStopFinder.nearest(data,stop.lat+.00001,stop.lon,"GPS");
        assertEquals(stop.name,nearest.name);
        assertEquals(.001112,nearest.offsetKm,.00001);
        assertEquals(stop.lat+.00001,nearest.lat,0);
        assertEquals(nearest.offsetKm,repo.direct(nearest,point("Numaish")).get(0).option().walkingToBusKm,1e-8);
        assertNull(NearestStopFinder.nearest(data,Double.NaN,0,"GPS"));
        assertNull(NearestStopFinder.nearest(data,91,180,"GPS"));
        assertEquals(111.195,DistanceUtils.calculateDistance(0,0,0,1),.001);
    }

    @Test public void missingPointsNeverEraseNamedStopsOrCreateFakeDistances() throws Exception {
        TransitNetwork sample = new TransitNetwork("[{\"routeId\":\"x\",\"stops\":["+
                "{\"name\":\"B\",\"sequence\":2,\"latitude\":null,\"longitude\":67},"+
                "{\"name\":\"A\",\"sequence\":1,\"latitude\":24.9,\"longitude\":67},"+
                "{\"name\":\"C\",\"sequence\":3,\"latitude\":999,\"longitude\":67}]},"+
                "{\"routeId\":\"y\"}]");
        assertEquals(1,sample.mapped);
        assertEquals(3,sample.entries);
        assertEquals(1,sample.withoutStops);
        assertEquals("A",NearestStopFinder.nearest(sample,25,67,"GPS").name);
        List<Stop> stops = sample.routes.get(0).stops;
        Trip trip = new RouteRepository(sample).direct(new Place(stops.get(0)),new Place(stops.get(2))).get(0);
        assertEquals("B",trip.stops.get(1).name);
        assertTrue(Double.isNaN(trip.straightKm));
        assertNull(trip.option());
        assertNull(NearestStopFinder.nearest(new TransitNetwork("[]"),25,67,"GPS"));
    }
}
