package com.eyatrooz.watch_store.common.util;

// Small text helpers shared by every feature
public final class TextUtils {

    private TextUtils() {
    }

    // Optional fields: blank is stored as null, never as an empty string
    public static String trimToNull(String value){
        if (value == null || value.isBlank())
            return null;

        return value.trim();
    }
}
