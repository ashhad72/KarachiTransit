package cmd.scdproject.app.fare;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import cmd.scdproject.app.models.FareRule;

/**
 * Slab-based distance fare. The fare is looked up from distance bands; the
 * highest band also applies to every distance beyond its upper bound.
 */
public class DistanceFareStrategy implements FareStrategy {

    private final String description;
    private final List<FareRule> rules;

    public DistanceFareStrategy(String description, List<FareRule> rules) {
        if (rules == null || rules.isEmpty()) {
            throw new IllegalArgumentException("At least one fare rule is required");
        }

        List<FareRule> sortedRules = new ArrayList<>(rules);
        sortedRules.sort(Comparator.comparingDouble(rule -> rule.maxDistanceKm));

        this.rules = Collections.unmodifiableList(sortedRules);
        this.description = description == null ? "" : description;
    }

    @Override
    public int calculateFare(double distanceKm) {
        double safeDistance = normalizeDistance(distanceKm);

        for (FareRule rule : rules) {
            if (safeDistance <= rule.maxDistanceKm) {
                return rule.fareRupees;
            }
        }

        // Unreachable for finite distances because the top slab is open-ended.
        return rules.get(rules.size() - 1).fareRupees;
    }

    @Override
    public String getDescription() {
        return description;
    }

    /** Treats negative distances and NaN as zero; keeps positive infinity. */
    static double normalizeDistance(double distanceKm) {
        if (Double.isNaN(distanceKm) || distanceKm < 0) {
            return 0.0;
        }
        return distanceKm;
    }
}
