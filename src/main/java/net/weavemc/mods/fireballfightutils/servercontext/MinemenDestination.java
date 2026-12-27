package net.weavemc.mods.fireballfightutils.servercontext;

public final class MinemenDestination {
    private static final String MINEMEN_ROOT = "minemen.club";
    private static final String MINEMEN_SUFFIX = "." + MINEMEN_ROOT;
    private static final String MMC_PARTY_ROOT = "mmc.party";
    private static final String MMC_PARTY_SUFFIX = "." + MMC_PARTY_ROOT;

    private MinemenDestination() {
    }

    public static boolean isAllowedAddress(String rawAddress) {
        ServerAddress address = ServerAddress.parse(rawAddress);
        return address != null && isAllowedNormalizedHost(address.host());
    }

    public static boolean isAllowedHost(String host) {
        ServerAddress address = ServerAddress.parse(host);
        return address != null && isAllowedNormalizedHost(address.host());
    }

    private static boolean isAllowedNormalizedHost(String normalizedHost) {
        return normalizedHost != null && (MINEMEN_ROOT.equals(normalizedHost)
                || normalizedHost.endsWith(MINEMEN_SUFFIX)
                || MMC_PARTY_ROOT.equals(normalizedHost)
                || normalizedHost.endsWith(MMC_PARTY_SUFFIX));
    }
}
