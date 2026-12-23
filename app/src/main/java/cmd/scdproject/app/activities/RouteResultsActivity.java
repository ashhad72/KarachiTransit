
package cmd.scdproject.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import cmd.scdproject.app.R;
import cmd.scdproject.app.fare.FareCalculator;
import cmd.scdproject.app.fare.FareLeg;
import cmd.scdproject.app.fare.FareQuote;
import cmd.scdproject.app.estimation.JourneyTimeEstimation;
import cmd.scdproject.app.routing.RouteOption;

import java.util.ArrayList;
import java.util.Locale;

public class RouteResultsActivity extends AppCompatActivity {

    private LinearLayout routesContainer;
    private TextView tvResultSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_route_results);

        routesContainer = findViewById(R.id.routesContainer);
        tvResultSummary = findViewById(R.id.tvResultSummary);

        @SuppressWarnings("unchecked")
        ArrayList<RouteOption> routes =
                (ArrayList<RouteOption>) getIntent()
                        .getSerializableExtra("ROUTE_OPTIONS");

        if (routes == null || routes.isEmpty()) {
            tvResultSummary.setText(
                    "No direct or connecting bus routes were found for these locations."
            );
            return;
        }

        int directCount = 0;
        int connectedCount = 0;

        for (RouteOption route : routes) {
            if (route.isConnected) {
                connectedCount++;
            } else {
                directCount++;
            }
        }

        tvResultSummary.setText(
                routes.size() + " journey options found\n"
                        + directCount + " direct journeys · "
                        + connectedCount + " connecting journeys"
        );

        for (int i = 0; i < routes.size(); i++) {
            addRouteCard(routes.get(i), i + 1);
        }
    }

    private void addRouteCard(RouteOption route, int number) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(20, 18, 20, 18);
        card.setBackgroundColor(0xFFFFFFFF);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.bottomMargin = 18;
        card.setLayoutParams(cardParams);

        addText(card, "OPTION " + number, 12, 0xFF167D55, true);

        addText(
                card,
                route.isConnected
                        ? "Connecting journey · 2 buses"
                        : "Direct journey · 1 bus",
                15,
                route.isConnected ? 0xFFB36B00 : 0xFF167D55,
                true
        );

        addText(
                card,
                "Journey details",
                18,
                0xFF202B25,
                true
        );

        FareQuote fareQuote = FareCalculator.estimate(route);
        JourneyTimeEstimation.Estimate timeEstimate =
                JourneyTimeEstimation.estimate(route);

        if (route.segments != null && !route.segments.isEmpty()) {

            for (int i = 0; i < route.segments.size(); i++) {

                RouteOption.RouteSegment segment = route.segments.get(i);

                addText(
                        card,
                        "BUS " + (i + 1),
                        13,
                        0xFF167D55,
                        true
                );

                String routeTitle = segment.routeCode;

                if (routeTitle == null || routeTitle.trim().isEmpty()) {
                    routeTitle = segment.routeName;
                }

                addText(
                        card,
                        routeTitle == null ? "Bus Route" : routeTitle,
                        20,
                        0xFF202B25,
                        true
                );

                addText(
                        card,
                        segment.system == null ? "" : segment.system,
                        13,
                        0xFF68756D,
                        false
                );

                addText(
                        card,
                        "BOARD AT\n" + segment.boardingStop,
                        15,
                        0xFF202B25,
                        true
                );

                addText(
                        card,
                        "GET OFF AT\n" + segment.destinationStop,
                        15,
                        0xFF202B25,
                        true
                );

                addText(
                        card,
                        "Bus distance: "
                                + formatDistance(segment.busDistanceKm),
                        14,
                        0xFF68756D,
                        false
                );

                addText(
                        card,
                        "Estimated bus travel time: "
                                + formatMinutes(
                                JourneyTimeEstimation
                                        .estimateBusSegmentMinutes(segment)
                        ),
                        14,
                        0xFF68756D,
                        false
                );

                if (route.segments.size() > 1) {

                    FareLeg legFare = FareCalculator.calculateLeg(
                            segment.system,
                            segment.routeCode,
                            segment.busDistanceKm
                    );

                    addText(
                            card,
                            "Bus fare: Rs "
                                    + legFare.fareRupees
                                    + " ("
                                    + legFare.category.getDisplayName()
                                    + " - "
                                    + legFare.ruleDescription
                                    + ")",
                            14,
                            0xFF167D55,
                            true
                    );
                }

                if (i < route.segments.size() - 1) {

                    addText(
                            card,
                            "↓ CHANGE BUS HERE ↓\n"
                                    + route.transferStop,
                            15,
                            0xFFB36B00,
                            true
                    );
                }
            }

        } else {

            String routeTitle = route.routeCode;

            if (routeTitle == null || routeTitle.trim().isEmpty()) {
                routeTitle = route.routeName;
            }

            addText(
                    card,
                    routeTitle == null ? "Bus Route" : routeTitle,
                    20,
                    0xFF202B25,
                    true
            );

            addText(
                    card,
                    route.system == null ? "" : route.system,
                    13,
                    0xFF68756D,
                    false
            );

            addText(
                    card,
                    "BOARD AT\n" + route.boardingStop,
                    15,
                    0xFF202B25,
                    true
            );

            addText(
                    card,
                    "GET OFF AT\n" + route.destinationStop,
                    15,
                    0xFF202B25,
                    true
            );
        }

        addText(
                card,
                "Walk to first bus: "
                        + formatDistance(route.walkingToBusKm),
                14,
                0xFF68756D,
                false
        );

        addText(
                card,
                "Walk after final bus: "
                        + formatDistance(route.walkingFromBusKm),
                14,
                0xFF68756D,
                false
        );

        addText(
                card,
                "Total bus distance: "
                        + formatDistance(route.busDistanceKm),
                14,
                0xFF68756D,
                false
        );

        addText(
                card,
                "ESTIMATED JOURNEY TIME",
                13,
                0xFF167D55,
                true
        );

        addText(
                card,
                "Total time: " + formatMinutes(timeEstimate.totalMinutes),
                20,
                0xFF202B25,
                true
        );

        addText(
                card,
                "Walking: "
                        + formatMinutes(
                        timeEstimate.walkingToMinutes
                                + timeEstimate.walkingFromMinutes
                )
                        + " · Bus travel: "
                        + formatMinutes(timeEstimate.busTravelMinutes),
                14,
                0xFF68756D,
                false
        );

        addText(
                card,
                "Waiting: "
                        + formatMinutes(timeEstimate.waitingMinutes)
                        + " · Transfers: "
                        + formatMinutes(timeEstimate.transferMinutes),
                14,
                0xFF68756D,
                false
        );

        addText(
                card,
                "Approximate estimate; actual time depends on traffic and bus frequency.",
                12,
                0xFF87928B,
                false
        );

        addText(
                card,
                fareQuote.isConnectingJourney()
                        ? "Estimated total fare: Rs "
                        + fareQuote.fareRupees
                        + " ("
                        + fareQuote.legs.size()
                        + " buses, paid per bus)"
                        : "Estimated fare: Rs "
                        + fareQuote.fareRupees
                        + " ("
                        + fareQuote.category.getDisplayName()
                        + " - "
                        + fareQuote.ruleDescription
                        + ")",
                14,
                0xFF167D55,
                true
        );

        addText(
                card,
                "Total estimated distance: "
                        + formatDistance(route.totalDistanceKm),
                17,
                0xFF167D55,
                true
        );

        MaterialButton btnViewRoute = new MaterialButton(this);

        btnViewRoute.setText("View Route");
        btnViewRoute.setTextColor(0xFFFFFFFF);
        btnViewRoute.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF167D55)
        );

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        buttonParams.topMargin = 12;
        btnViewRoute.setLayoutParams(buttonParams);

        btnViewRoute.setOnClickListener(v -> {

            Intent intent = new Intent(
                    RouteResultsActivity.this,
                    JourneyMapActivity.class
            );

            intent.putExtra("ROUTE_OPTION", route);

            startActivity(intent);
        });

        card.addView(btnViewRoute);
        routesContainer.addView(card);
    }

    private void addText(
            LinearLayout parent,
            String value,
            int size,
            int color,
            boolean bold) {

        TextView textView = new TextView(this);

        textView.setText(value);
        textView.setTextSize(size);
        textView.setTextColor(color);

        if (bold) {
            textView.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
            );
        }

        textView.setPadding(0, 5, 0, 8);

        parent.addView(textView);
    }

    private String formatMinutes(int minutes) {

        if (minutes < 60) {
            return minutes + " min";
        }

        int hours = minutes / 60;
        int remainingMinutes = minutes % 60;

        if (remainingMinutes == 0) {
            return hours + " hr";
        }

        return hours + " hr " + remainingMinutes + " min";
    }

    private String formatDistance(double distance) {

        if (distance < 1) {
            return String.format(
                    Locale.US,
                    "%.0f metres",
                    distance * 1000
            );
        }

        return String.format(
                Locale.US,
                "%.2f km",
                distance
        );
    }
}
