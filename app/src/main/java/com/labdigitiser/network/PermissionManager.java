package com.labdigitiser.network;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class PermissionManager {

    public static final String EXPORT_TO_CSV = "export_to_csv";
    public static final String EDIT_SUBMITTED_READINGS = "edit_submitted_readings";
    public static final String DELETE_READINGS = "delete_readings";
    public static final String ACCESS_REPORTS_MODULE = "access_reports_module";
    public static final String VIEW_ALL_PLANTS = "view_all_plants";

    private static final String API_EXPORT_TO_CSV = "can_export";
    private static final String API_EDIT_SUBMITTED_READINGS = "can_edit_records";
    private static final String API_DELETE_READINGS = "can_delete_records";
    private static final String API_ACCESS_REPORTS_MODULE = "can_view_reports";
    private static final String API_VIEW_ALL_PLANTS = "can_view_all_plants";

    private PermissionManager() {
    }

    public static boolean hasPermission(JsonObject permissions, String key) {
        if (permissions == null || key == null) {
            return false;
        }

        if (hasDirectPermission(permissions, key)) {
            return true;
        }

        String apiAlias = getApiAlias(key);
        if (apiAlias != null && hasDirectPermission(permissions, apiAlias)) {
            return true;
        }

        return false;
    }

    private static String getApiAlias(String key) {
        switch (key) {
            case EXPORT_TO_CSV:
                return API_EXPORT_TO_CSV;
            case EDIT_SUBMITTED_READINGS:
                return API_EDIT_SUBMITTED_READINGS;
            case DELETE_READINGS:
                return API_DELETE_READINGS;
            case ACCESS_REPORTS_MODULE:
                return API_ACCESS_REPORTS_MODULE;
            case VIEW_ALL_PLANTS:
                return API_VIEW_ALL_PLANTS;
            default:
                return null;
        }
    }

    private static boolean hasDirectPermission(JsonObject permissions, String key) {
        if (!permissions.has(key)) {
            return false;
        }

        JsonElement element = permissions.get(key);
        if (element == null || element.isJsonNull()) {
            return false;
        }

        if (element.isJsonPrimitive()) {
            try {
                if (element.getAsJsonPrimitive().isBoolean()) {
                    return element.getAsBoolean();
                }
                if (element.getAsJsonPrimitive().isNumber()) {
                    return element.getAsInt() == 1;
                }
                if (element.getAsJsonPrimitive().isString()) {
                    String value = element.getAsString().trim();
                    return "1".equals(value)
                            || "true".equalsIgnoreCase(value)
                            || "yes".equalsIgnoreCase(value);
                }
            } catch (Exception ignored) {
                return false;
            }
        }

        return false;
    }
}
