package com.borya.client;

import com.borya.networking.BoryaSyncPayload;
import org.jetbrains.annotations.Nullable;

public final class BoryaClientCache {

    @Nullable
    private static BoryaSyncPayload lastSync;

    private BoryaClientCache() {
    }

    public static void update(BoryaSyncPayload payload) {
        lastSync = payload;
    }

    @Nullable
    public static BoryaSyncPayload getLastSync() {
        return lastSync;
    }
}
