package com.bengkel.mitra_bengkel.constant;

import java.util.Set;

public final class ChannelBooking {
    public static final String ONLINE = "ONLINE";
    public static final String WALK_IN = "WALK_IN";
    public static final String FRONTDESK = "FRONTDESK";

    public static final Set<String> ALL = Set.of(ONLINE, WALK_IN, FRONTDESK);

    private ChannelBooking() {
    }
}
