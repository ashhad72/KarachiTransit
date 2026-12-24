package cmd.scdproject.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import cmd.scdproject.app.R;
import cmd.scdproject.app.ui.JourneySummary;
import cmd.scdproject.app.routing.RouteOption;
import static cmd.scdproject.app.ui.Ui.*;

/** Compare the direct and one-transfer options from the local Room index. */
public final class RouteResultsActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.activity_route_results);
        insets(this,findViewById(R.id.nearbyRoot),null);
        findViewById(R.id.closeResults).setOnClickListener(v -> finish());
        LinearLayout box = findViewById(R.id.routesContainer);
        TextView summary = findViewById(R.id.tvResultSummary);
        @SuppressWarnings("unchecked")
        ArrayList<RouteOption> options = (ArrayList<RouteOption>)getIntent().getSerializableExtra("ROUTE_OPTIONS");
        if (options == null || options.isEmpty()) {
            summary.setText("No nearby direct or one-transfer journeys found within 2 km of both points.");
            button(box,"Change stops",true,20,v -> finish());
            return;
        }
        int changes = 0;
        for (RouteOption trip : options) if (trip.isConnected) changes++;
        summary.setText((options.size()-changes)+" direct  ·  "+changes+" with one transfer\n"+
                "Distances are straight-line estimates between points. Fares and travel times may vary.");
        for (RouteOption trip : options) {
            LinearLayout card = card(box,16,false);
            text(card,trip.isConnected ? "One transfer" : "Direct",14,true,R.color.muted,0);
            JourneySummary.itinerary(card, trip);
            button(card,"View journey map",true,16,v -> startActivity(
                    new Intent(this,JourneyMapActivity.class).putExtra("ROUTE_OPTION",trip)));
        }
    }
}
