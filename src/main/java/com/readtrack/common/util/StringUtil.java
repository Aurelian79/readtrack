package com.readtrack.common.util;

public final class StringUtil {

    private StringUtil() {
    }

    public static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
