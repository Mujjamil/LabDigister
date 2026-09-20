package com.labdigitiser.network.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;

public class ApiLoginData {

    private String token;
    private String access_token;
    private String jwt;
    private String bearer_token;
    private String token_type;
    private int expires_in;
    private ApiUser user;
    private JsonElement permissions;
    private List<ApiPlant> plants;

    public String getToken() {
        if (hasValue(token)) {
            return token.trim();
        }
        if (hasValue(access_token)) {
            return access_token.trim();
        }
        if (hasValue(jwt)) {
            return jwt.trim();
        }
        if (hasValue(bearer_token)) {
            return bearer_token.trim();
        }
        return null;
    }

    public String getTokenType() {
        return token_type;
    }

    public int getExpiresIn() {
        return expires_in;
    }

    public ApiUser getUser() {
        return user;
    }

    public JsonElement getPermissions() {
        return permissions;
    }

    public JsonObject getPermissionsObject() {
        return permissions != null && permissions.isJsonObject() ? permissions.getAsJsonObject() : null;
    }

    public List<ApiPlant> getPlants() {
        return plants;
    }

    private boolean hasValue(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
