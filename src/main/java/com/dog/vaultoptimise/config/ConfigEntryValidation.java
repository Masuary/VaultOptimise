package com.dog.vaultoptimise.config;

import java.util.UUID;
import java.util.regex.Pattern;

public final class ConfigEntryValidation {

    public static final String TAG_PREFIX = "#";
    private static final Pattern RESOURCE_LOCATION = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Pattern DASHED_UUID = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private ConfigEntryValidation() {
    }

    public static boolean isEntityTypeOrTag(Object entry) {
        if (!(entry instanceof String text)) {
            return false;
        }
        String resourceLocation = text.startsWith(TAG_PREFIX) ? text.substring(TAG_PREFIX.length()) : text;
        return RESOURCE_LOCATION.matcher(resourceLocation).matches();
    }

    public static boolean isDashedUuid(Object entry) {
        return entry instanceof String text && DASHED_UUID.matcher(text).matches();
    }

    public static UUID parseDashedUuid(String text) {
        if (!isDashedUuid(text)) {
            throw new IllegalArgumentException("Invalid UUID '" + text + "': expected the dashed form, e.g. 069a79f4-44e9-4726-a5be-fca90e38aaf5");
        }
        return UUID.fromString(text);
    }
}
