package cmd.scdproject.app;

import org.junit.Test;
import java.util.ArrayList;

import cmd.scdproject.app.estimation.JourneyTimeEstimation;
import cmd.scdproject.app.routing.RouteOption;
import cmd.scdproject.app.ui.JourneySummary;
import static org.junit.Assert.*;

public class JourneyTimeTest {
    @Test public void durationUsesOriginalHoursAndMinutes() {
        assertEquals("0 min", JourneySummary.duration(0));
        assertEquals("59 min", JourneySummary.duration(59));
        assertEquals("1 hr", JourneySummary.duration(60));
        assertEquals("1 hr 1 min", JourneySummary.duration(61));
        assertEquals("2 hr 45 min", JourneySummary.duration(165));
    }

    @Test public void twoBoardingsGetTwoWaitsAndOneTransfer() {
        RouteOption trip = twoBuses();
        var time = JourneyTimeEstimation.estimate(trip);
        assertEquals(12, time.walkingToMinutes);
        assertEquals(6, time.walkingFromMinutes);
        assertEquals(12, time.waitingMinutes);
        assertEquals(3, time.transferMinutes);
        assertEquals(60, time.busTravelMinutes);
        assertEquals(93, time.totalMinutes);
        int sum = 0;
        for (var segment : trip.segments) {
            int minutes = JourneyTimeEstimation.estimateBusSegmentMinutes(segment, trip.segments.size());
            assertEquals(30, minutes);
            sum += minutes;
        }
        assertEquals(time.busTravelMinutes, sum);
    }

    public static RouteOption twoBuses() {
        RouteOption trip = new RouteOption("a","Local","A","First","Start","End",
                1,0.5,20,25.01,67,25.005,67.2,25,67,25,67.2,new ArrayList<>());
        trip.segments.add(new RouteOption.RouteSegment("a","Local","A","First","Start","Change",
                10,25,67,25,67.1,new ArrayList<>()));
        trip.segments.add(new RouteOption.RouteSegment("b","Local","B","Second","Change","End",
                10,25,67.1,25,67.2,new ArrayList<>()));
        trip.isConnected = true;
        trip.transferStop = "Change";
        return trip;
    }
}
