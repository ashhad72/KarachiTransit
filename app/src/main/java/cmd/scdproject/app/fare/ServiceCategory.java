package cmd.scdproject.app.fare;

/** Service groups that share the same fare policy. */
public enum ServiceCategory {

    BRT("BRT"),
    CITY_BUS("City bus"),
    LOCAL_BUS("Local bus"),
    RAIL("Rail");

    private final String displayName;

    ServiceCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
