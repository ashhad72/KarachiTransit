package cmd.scdproject.app.fare;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Fare estimate for a journey.
 *
 * <p>A direct journey has a single {@link FareLeg}; a connecting journey has
 * one leg per boarded bus. Every boarded bus is priced with its own service
 * category and distance, and {@link #fareRupees} is the sum of the leg fares.
 * Walking between buses or to/from stops is free.</p>
 */
public final class FareQuote {

    /** Total fare in PKR (sum of all legs for a connecting journey). */
    public final int fareRupees;

    /** Category of the first (or only) leg; use {@link #legs} for mixed journeys. */
    public final ServiceCategory category;

    /** Pricing rule of the first leg, or "sum of N bus fares" for a connection. */
    public final String ruleDescription;

    /** Per-bus fares in travel order. Empty only for the legacy flat constructor. */
    public final List<FareLeg> legs;

    /** Flat quote without leg details, kept for compatibility with older callers. */
    public FareQuote(int fareRupees, ServiceCategory category, String ruleDescription) {
        this.fareRupees = fareRupees;
        this.category = category;
        this.ruleDescription = ruleDescription == null ? "" : ruleDescription;
        this.legs = Collections.emptyList();
    }

    /** Creates a journey quote from one leg (direct) or several legs (connecting). */
    public FareQuote(List<FareLeg> legs) {
        if (legs == null || legs.isEmpty()) {
            throw new IllegalArgumentException("At least one fare leg is required");
        }

        List<FareLeg> copy = new ArrayList<>(legs.size());
        int totalFare = 0;

        for (FareLeg leg : legs) {
            if (leg == null) {
                throw new IllegalArgumentException("Fare legs cannot contain null");
            }
            copy.add(leg);
            totalFare += leg.fareRupees;
        }

        this.legs = Collections.unmodifiableList(copy);
        this.fareRupees = totalFare;

        FareLeg firstLeg = copy.get(0);
        this.category = firstLeg.category;
        this.ruleDescription = copy.size() == 1
                ? firstLeg.ruleDescription
                : "sum of " + copy.size() + " bus fares";
    }

    /** True when the journey needs more than one bus. */
    public boolean isConnectingJourney() {
        return legs.size() > 1;
    }

    /**
     * Human-readable text for one leg, e.g.
     * {@code "Bus 1 (GREEN): Rs 70 (BRT - distance slabs)"}.
     */
    public String getLegDescription(int index) {
        FareLeg leg = legs.get(index);
        StringBuilder text = new StringBuilder();
        text.append("Bus ").append(index + 1);

        if (!leg.routeCode.isEmpty()) {
            text.append(" (").append(leg.routeCode).append(")");
        }

        text.append(": Rs ").append(leg.fareRupees)
                .append(" (").append(leg.category.getDisplayName())
                .append(" - ").append(leg.ruleDescription).append(")");
        return text.toString();
    }

    /** One summary line per leg, in travel order. */
    public List<String> getLegDescriptions() {
        List<String> descriptions = new ArrayList<>(legs.size());
        for (int i = 0; i < legs.size(); i++) {
            descriptions.add(getLegDescription(i));
        }
        return Collections.unmodifiableList(descriptions);
    }
}
