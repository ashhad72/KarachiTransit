
package cmd.scdproject.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import cmd.scdproject.app.R;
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
                    "No direct bus routes were found for these locations."
            );

            return;
        }

        tvResultSummary.setText(
                routes.size() + " direct route options found"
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

        String routeTitle = route.routeCode;

        if (routeTitle == null || routeTitle.trim().isEmpty()) {
            routeTitle = route.routeName;
        }

        addText(card, "OPTION " + number, 12, 0xFF167D55, true);

        addText(
                card,
                routeTitle == null ? "Bus Route" : routeTitle,
                21,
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

        addText(
                card,
                "Walk to bus: " +
                        formatDistance(route.walkingToBusKm),
                14,
                0xFF68756D,
                false
        );

        addText(
                card,
                "Bus journey: " +
                        formatDistance(route.busDistanceKm),
                14,
                0xFF68756D,
                false
        );

        addText(
                card,
                "Walk after bus: " +
                        formatDistance(route.walkingFromBusKm),
                14,
                0xFF68756D,
                false
        );

        addText(
                card,
                "Total estimated distance: " +
                        formatDistance(route.totalDistanceKm),
                16,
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
