package com.bengkel.mitra_bengkel.constant;

import java.util.Set;

/** Status tindak lanjut feedback oleh admin. */
public final class FeedbackStatus {
    public static final String OPEN = "OPEN";
    public static final String RESOLVED = "RESOLVED";
    public static final String CLOSED = "CLOSED";

    public static final Set<String> ALL = Set.of(OPEN, RESOLVED, CLOSED);

    private FeedbackStatus() {
    }
}
