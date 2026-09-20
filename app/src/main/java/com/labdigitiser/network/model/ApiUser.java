package com.labdigitiser.network.model;

import com.google.gson.JsonElement;

import java.util.Locale;

public class ApiUser {

    private int id;
    private String name;
    private String email;
    private String role;
    private JsonElement is_active;
    private JsonElement active;
    private String status;

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public boolean isActive() {
        Boolean activeValue = parseActiveValue(is_active);
        if (activeValue != null) {
            return activeValue;
        }

        activeValue = parseActiveValue(active);
        if (activeValue != null) {
            return activeValue;
        }

        if (status != null && !status.trim().isEmpty()) {
            String normalisedStatus = status.trim().toLowerCase(Locale.US);
            return !("inactive".equals(normalisedStatus)
                    || "disabled".equals(normalisedStatus)
                    || "blocked".equals(normalisedStatus)
                    || "0".equals(normalisedStatus));
        }

        return true;
    }

    private Boolean parseActiveValue(JsonElement value) {
        if (value == null || value.isJsonNull()) {
            return null;
        }

        try {
            if (value.isJsonPrimitive()) {
                if (value.getAsJsonPrimitive().isBoolean()) {
                    return value.getAsBoolean();
                }
                if (value.getAsJsonPrimitive().isNumber()) {
                    return value.getAsInt() == 1;
                }
                if (value.getAsJsonPrimitive().isString()) {
                    String text = value.getAsString().trim().toLowerCase(Locale.US);
                    if (text.isEmpty()) {
                        return null;
                    }
                    return "1".equals(text)
                            || "true".equals(text)
                            || "active".equals(text)
                            || "enabled".equals(text)
                            || "yes".equals(text);
                }
            }
        } catch (Exception ignored) {
            return null;
        }

        return null;
    }
}
