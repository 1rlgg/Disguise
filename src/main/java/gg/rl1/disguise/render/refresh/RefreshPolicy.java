package gg.rl1.disguise.render.refresh;

public final class RefreshPolicy {
    private RefreshPolicy() {
    }


    public static int batchSize(int configuredLimit, boolean worldRefreshEnabled) {
        if (configuredLimit < 1) {
            throw new IllegalArgumentException("Refresh limit must be positive");
        }
        return worldRefreshEnabled ? Math.min(configuredLimit, 8) : configuredLimit;
    }

    public static boolean manualRestorationAllowed(boolean appliedByPlugin, boolean currentDisguise, boolean self) {
        return appliedByPlugin && !currentDisguise && !self;
    }

}
