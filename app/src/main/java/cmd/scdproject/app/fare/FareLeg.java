package cmd.scdproject.app.fare;

/** Fare estimate for one boarded bus (one route segment). */
public final class FareLeg {

    public final int fareRupees;
    public final ServiceCategory category;
    public final String ruleDescription;
    public final String system;
    public final String routeCode;
    public final double busDistanceKm;

    public FareLeg(
            int fareRupees,
            ServiceCategory category,
            String ruleDescription,
            String system,
            String routeCode,
            double busDistanceKm) {

        this.fareRupees = fareRupees;
        this.category = category;
        this.ruleDescription = ruleDescription == null ? "" : ruleDescription;
        this.system = system == null ? "" : system;
        this.routeCode = routeCode == null ? "" : routeCode;
        this.busDistanceKm = busDistanceKm;
    }
}
